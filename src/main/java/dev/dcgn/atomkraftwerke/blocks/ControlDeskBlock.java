package dev.dcgn.atomkraftwerke.blocks;

import com.mojang.serialization.MapCodec;
import dev.dcgn.atomkraftwerke.alarms.AlarmInstance;
import dev.dcgn.atomkraftwerke.alarms.AlarmState;
import dev.dcgn.atomkraftwerke.blockentity.ControlDeskBlockEntity;
import dev.dcgn.atomkraftwerke.controls.ConsoleAction;
import dev.dcgn.atomkraftwerke.controls.ConsoleType;
import dev.dcgn.atomkraftwerke.simulation.server.PlantManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Bedienpult (siehe docs/project.md, Abschnitt 9). Rechtsklick auf ein Bedienelement der Oberseite löst die
 * Handlung aus, Schleichen und Rechtsklick wechselt den Konsolentyp. Der Klick kommt mit Trefferposition beim
 * Server an, der die Reichweite schon geprüft hat; der Server allein bestimmt das getroffene Bedienelement.
 */
public class ControlDeskBlock extends BaseEntityBlock {
	public static final MapCodec<ControlDeskBlock> CODEC = simpleCodec(ControlDeskBlock::new);
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	/** Nach dieser Zeit klappt die Schutzkappe von selbst zu. */
	private static final int COVER_TICKS = 200;

	public ControlDeskBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ControlDeskBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!(level.getBlockEntity(pos) instanceof ControlDeskBlockEntity desk)) {
			return InteractionResult.PASS;
		}
		if (player.isShiftKeyDown()) {
			if (!level.isClientSide()) {
				desk.setConsoleType(desk.consoleType().next());
				player.sendOverlayMessage(Component.literal("Konsole: " + desk.consoleType().germanName()));
			}
			return InteractionResult.SUCCESS;
		}
		if (hit.getDirection() != Direction.UP) {
			return InteractionResult.PASS;
		}
		Vec3 p = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
		Direction facing = state.getValue(FACING);
		int button = desk.consoleType().hit(surfaceU(facing, p.x, p.z), surfaceV(facing, p.x, p.z));
		if (button < 0) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			player.sendOverlayMessage(Component.literal(press(server, pos, desk, button)));
		}
		return InteractionResult.SUCCESS;
	}

	/** Waagrechte Koordinate auf der Pultfläche (0 = links aus Sicht des Bedieners). */
	public static double surfaceU(Direction facing, double x, double z) {
		return switch (facing) {
			case NORTH -> 1 - x;
			case EAST -> 1 - z;
			case WEST -> z;
			default -> x;
		};
	}

	/** Senkrechte Koordinate auf der Pultfläche (0 = vom Bediener abgewandte Kante). */
	public static double surfaceV(Direction facing, double x, double z) {
		return switch (facing) {
			case NORTH -> 1 - z;
			case EAST -> x;
			case WEST -> 1 - x;
			default -> z;
		};
	}

	/** Betätigt ein Bedienelement und liefert die Rückmeldung für den Bediener. */
	public static String press(ServerLevel level, BlockPos pos, ControlDeskBlockEntity desk, int buttonIndex) {
		ConsoleType.Button button = desk.consoleType().buttons().get(buttonIndex);
		PlantManager plant = PlantManager.get(level.getServer());
		level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6f, 1.0f);
		if (button.action() == ConsoleAction.SCRAM_BUTTON && !desk.coverOpen()) {
			desk.setCoverOpen(true);
			level.scheduleTick(pos, desk.getBlockState().getBlock(), COVER_TICKS);
			return "Schutzkappe offen – noch einmal drücken löst die Notabschaltung aus";
		}
		desk.markPressed(buttonIndex);
		int index = button.index();
		if (button.action() == ConsoleAction.ACKNOWLEDGE_ONE) {
			index = firstUnacknowledged(plant, desk.plantId());
		}
		boolean ok = plant.perform(desk.plantId(), button.action().command(index));
		return button.action().message(ok, index);
	}

	private static int firstUnacknowledged(PlantManager plant, int plantId) {
		for (AlarmInstance a : plant.engine(plantId).alarms().currentAlarms()) {
			if (a.state == AlarmState.ACTIVE_UNACKNOWLEDGED || a.state == AlarmState.CLEARED_UNACKNOWLEDGED) {
				return a.id.ordinal();
			}
		}
		return -1;
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (PlantManager.get(level.getServer()).isRecording()) {
			// Während einer Videoaufnahme läuft die Spielzeit anders als die Videozeit.
			level.scheduleTick(pos, this, COVER_TICKS);
		} else if (level.getBlockEntity(pos) instanceof ControlDeskBlockEntity desk) {
			desk.setCoverOpen(false);
		}
	}
}

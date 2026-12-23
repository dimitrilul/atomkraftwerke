"""Erzeugt Blockzustände, Modelle, Item-Definitionen und Sprachdateien."""
import json, os, sys
R = sys.argv[1]
NS = 'atomkraftwerke'
def w(path, data):
    p = os.path.join(R, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8', newline='\n') as f: json.dump(data, f, indent=2, ensure_ascii=False); f.write('\n')
def t(n): return f'{NS}:block/{n}'
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}

def simple(name, model):
    w(f'blockstates/{name}.json', {'variants': {'': {'model': f'{NS}:block/{name}'}}})
    w(f'models/block/{name}.json', model)
def facing(name, model, extra=None):
    variants = {}
    for d, y in ROT.items():
        v = {'model': f'{NS}:block/{name}'}
        if y: v['y'] = y
        variants[f'facing={d}'] = v
    w(f'blockstates/{name}.json', {'variants': variants})
    w(f'models/block/{name}.json', model)
def item(name, model=None):
    w(f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': model or f'{NS}:block/{name}'}})

simple('reactor_vessel_casing', {'parent': 'minecraft:block/cube_all', 'textures': {'all': t('reactor_vessel_casing')}})
simple('fuel_assembly', {'parent': 'minecraft:block/cube_column', 'textures': {'side': t('fuel_assembly'), 'end': t('fuel_assembly_top')}})
simple('control_rod_drive', {'parent': 'minecraft:block/cube_column', 'textures': {'side': t('control_rod_drive'), 'end': t('control_rod_drive_top')}})
simple('pressurizer', {'parent': 'minecraft:block/cube_column', 'textures': {'side': t('pressurizer'), 'end': t('reactor_vessel_casing')}})
simple('steam_generator', {'parent': 'minecraft:block/cube_column', 'textures': {'side': t('steam_generator'), 'end': t('pressurizer')}})
simple('steam_outlet', {'parent': 'minecraft:block/cube_column', 'textures': {'side': t('condenser'), 'end': t('pipe_end')}})
simple('condenser', {'parent': 'minecraft:block/cube_all', 'textures': {'all': t('condenser')}})

for name in ('coolant_pump', 'cooling_water_pump', 'turbine', 'generator'):
    facing(name, {'parent': 'minecraft:block/orientable', 'textures': {'front': t(f'{name}_front'), 'side': t(f'{name}_side'), 'top': t(f'{name}_top')}})
facing('control_desk', {'parent': 'minecraft:block/orientable', 'textures': {'front': t('control_desk_front'), 'side': t('control_desk_side'), 'top': t('control_desk_top')}})
facing('monitor', {'parent': 'minecraft:block/orientable', 'textures': {'front': t('monitor_front'), 'side': t('monitor_side'), 'top': t('monitor_side')}})

# Controller mit Zustand formed
variants = {}
for formed in ('false', 'true'):
    m = 'reactor_controller' + ('_formed' if formed == 'true' else '')
    for d, y in ROT.items():
        v = {'model': f'{NS}:block/{m}'}
        if y: v['y'] = y
        variants[f'facing={d},formed={formed}'] = v
w('blockstates/reactor_controller.json', {'variants': variants})
w('models/block/reactor_controller.json', {'parent': 'minecraft:block/orientable', 'textures': {'front': t('reactor_controller_front'), 'side': t('reactor_vessel_casing'), 'top': t('reactor_vessel_casing')}})
w('models/block/reactor_controller_formed.json', {'parent': 'minecraft:block/orientable', 'textures': {'front': t('reactor_controller_front_on'), 'side': t('reactor_vessel_casing'), 'top': t('reactor_vessel_casing')}})

# Rohre: eigenes Modell entlang der y-Achse, gedreht wie Baumstämme
for name in ('pipe', 'insulated_pipe'):
    side = t(name); end = t(f'{name}_end')
    model = {'parent': 'minecraft:block/block', 'textures': {'particle': side, 'side': side, 'end': end},
             'elements': [{'from': [3, 0, 3], 'to': [13, 16, 13], 'faces': {
                 'north': {'uv': [3, 0, 13, 16], 'texture': '#side'}, 'south': {'uv': [3, 0, 13, 16], 'texture': '#side'},
                 'east': {'uv': [3, 0, 13, 16], 'texture': '#side'}, 'west': {'uv': [3, 0, 13, 16], 'texture': '#side'},
                 'up': {'uv': [3, 3, 13, 13], 'texture': '#end', 'cullface': 'up'},
                 'down': {'uv': [3, 3, 13, 13], 'texture': '#end', 'cullface': 'down'}}}]}
    w(f'models/block/{name}.json', model)
    w(f'blockstates/{name}.json', {'variants': {
        'axis=y': {'model': f'{NS}:block/{name}'},
        'axis=z': {'model': f'{NS}:block/{name}', 'x': 90},
        'axis=x': {'model': f'{NS}:block/{name}', 'x': 90, 'y': 90}}})

for name in ('transformer', 'switchgear', 'diesel_generator'):
    facing(name, {'parent': 'minecraft:block/orientable', 'textures': {'front': t(f'{name}_front'), 'side': t(f'{name}_side'), 'top': t(f'{name}_top')}})
simple('storage_cask', {'parent': 'minecraft:block/cube_column', 'textures': {'side': t('storage_cask'), 'end': t('storage_cask_top')}})

# Isolator: schlanker Stab mit Schirmen und Metallkappen; dazu Klemmen zu waagerechten Leiterseilen
def box(a, b, tex):
    return {'from': a, 'to': b, 'faces': {s: {'texture': tex} for s in ('north', 'south', 'east', 'west', 'up', 'down')}}
textures = {'particle': t('insulator'), 'side': t('insulator'), 'metal': t('insulator_metal')}
w('models/block/insulator.json', {'parent': 'minecraft:block/block', 'textures': textures, 'elements': [
    box([6, 0, 6], [10, 16, 10], '#side'),
    box([5, 0, 5], [11, 2, 11], '#metal'), box([5, 14, 5], [11, 16, 11], '#metal'),
    box([4, 3, 4], [12, 5, 12], '#side'), box([4, 7, 4], [12, 9, 12], '#side'), box([4, 11, 4], [12, 13, 12], '#side')]})
w('models/block/insulator_clamp.json', {'textures': {'particle': t('insulator_metal'), 'metal': t('insulator_metal')},
                                        'elements': [box([7, 7, 0], [9, 9, 6], '#metal')]})
parts = [{'apply': {'model': f'{NS}:block/insulator'}}]
for d, y in ROT.items():
    v = {'model': f'{NS}:block/insulator_clamp'}
    if y: v['y'] = y
    parts.append({'when': {d: 'true'}, 'apply': v})
w('blockstates/insulator.json', {'multipart': parts})

names_de = {
    'reactor_vessel_casing': 'Reaktordruckbehälter-Hülle', 'fuel_assembly': 'Brennelement', 'control_rod_drive': 'Steuerstabantrieb',
    'reactor_controller': 'Reaktordruckbehälter-Controller', 'coolant_pump': 'Hauptkühlmittelpumpe', 'pressurizer': 'Druckhalter',
    'steam_generator': 'Dampferzeuger', 'turbine': 'Turbine', 'generator': 'Generator', 'condenser': 'Kondensator',
    'cooling_water_pump': 'Kühlwasserpumpe', 'pipe': 'Rohrleitung', 'insulated_pipe': 'Isolierte Rohrleitung',
    'monitor': 'Monitor', 'control_desk': 'Bedienpult', 'steam_outlet': 'Dampfauslass',
    'transformer': 'Transformator', 'switchgear': 'Leistungsschalter', 'insulator': 'Isolator',
    'diesel_generator': 'Notstromdiesel', 'storage_cask': 'Lagerbehälter'}
names_en = {
    'reactor_vessel_casing': 'Reactor Pressure Vessel Casing', 'fuel_assembly': 'Fuel Assembly', 'control_rod_drive': 'Control Rod Drive',
    'reactor_controller': 'Reactor Pressure Vessel Controller', 'coolant_pump': 'Reactor Coolant Pump', 'pressurizer': 'Pressurizer',
    'steam_generator': 'Steam Generator', 'turbine': 'Turbine', 'generator': 'Generator', 'condenser': 'Condenser',
    'cooling_water_pump': 'Cooling Water Pump', 'pipe': 'Pipe', 'insulated_pipe': 'Insulated Pipe',
    'monitor': 'Monitor', 'control_desk': 'Control Desk', 'steam_outlet': 'Steam Outlet',
    'transformer': 'Transformer', 'switchgear': 'Circuit Breaker', 'insulator': 'Insulator',
    'diesel_generator': 'Emergency Diesel Generator', 'storage_cask': 'Storage Cask'}
for n in names_de: item(n)
de = {f'block.{NS}.{k}': v for k, v in names_de.items()}; de['itemGroup.atomkraftwerke'] = 'Atomkraftwerke'
en = {f'block.{NS}.{k}': v for k, v in names_en.items()}; en['itemGroup.atomkraftwerke'] = 'Nuclear Power Plants'
w('lang/de_de.json', de); w('lang/en_us.json', en)
w('particles/steam.json', {'textures': [f'{NS}:steam_{i}' for i in range(4)]})
print('ok')

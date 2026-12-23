# Umsetzungsstand M1 bis M4

Diese Datei beschreibt, was in den Meilensteinen M1 (Simulationskern), M2 (Physische Maschinen), M3 (Bildschirm-Rendering) und M4 (Leitwarte) sowie für den Videoexport umgesetzt wurde und wo die Umsetzung bewusst von der [Projektspezifikation](project.md) abweicht. Die Spezifikation bleibt die Referenz für die Ziele.

## Überblick

| Meilenstein | Stand | Wichtigste Klassen |
|---|---|---|
| M0 Projektgrundlage | abgeschlossen | `Atomkraftwerke`, `AtomkraftwerkeClient`, `fabric.mod.json`, `de_de.json`, JUnit |
| M1 Simulationskern | abgeschlossen, 26 Unit-Tests (mit Alarmen und Zahlenformat) | `simulation`, `reactor`, `cooling`, `energy`, `alarms` |
| M2 Physische Maschinen | abgeschlossen (MVP-Umfang) | `registry`, `blocks`, `blockentity`, `multiblock`, `simulation.server` |
| M3 Bildschirm-Rendering | abgeschlossen (alle sieben Bildschirmtypen) | `monitors`, `networking`, `client.rendering`, `client.screens` |
| M4 Leitwarte | abgeschlossen (MVP-Umfang) | `controls`, `ControlDeskBlock`, `ControlDeskRenderer` |
| Videoexport (aus M6) | abgeschlossen, siehe [video.md](video.md) | `video`, `client.video`, `client.mixin` |

## Bedienung im Spiel

### Bedienpulte

Rechtsklick auf eine Taste auf der Oberseite des Pults löst die Handlung aus. Schleichen und Rechtsklick wechselt den Konsolentyp.

| Konsole | Bedienelemente |
|---|---|
| Überwachungsstation | nur Anzeige |
| Reaktorsteuerung | Steuerstäbe um 5 % einfahren oder ausfahren |
| Notabschaltung | NOT-AUS (erster Klick öffnet die Schutzkappe, zweiter löst aus; die Kappe schließt nach 10 s), Rücksetzen |
| Kühlmittelpumpen | Pumpen 1 bis 4 ein und aus |
| Kühlwasser | Kühlwasserpumpe ein und aus |
| Alarmkonsole | Alarme einzeln oder alle quittieren |

### Befehle

Für Szenarien, Zeitraffer und Video gibt es den Operator-Befehl `/akw`. Auch Stäbe, Pumpen und Notabschaltung lassen sich damit bedienen.

| Befehl | Wirkung |
|---|---|
| `/akw status` | Kurzer Zustandsbericht im Chat |
| `/akw szenario <name>` | Szenario starten: `normalbetrieb`, `reduzierter_fluss`, `pumpenausfall`, `temperaturanstieg`, `staebe_einfahren`, `notabschaltung`, `kuehlung_wiederherstellen`, `kuehlwasserausfall` |
| `/akw zeitraffer <1–60>` | Zeitrafferfaktor setzen |
| `/akw staebe <0–1>` | Sollwert der Steuerstäbe (0 = ausgefahren, 1 = eingefahren) |
| `/akw notabschaltung` | Notabschaltung auslösen |
| `/akw ruecksetzen` | Notabschaltung zurücksetzen (erst wenn die Nachzerfallswärme unter 2 % liegt) |
| `/akw quittieren` | Alle Alarme quittieren |
| `/akw pumpe <1–4> start\|stopp` | Hauptkühlmittelpumpe schalten |
| `/akw kuehlwasser start\|stopp` | Kühlwasserpumpe schalten |
| `/akw video` | Alle Szenen des Erklärvideos aufnehmen; `/akw video szene <1–10>` nur eine, `/akw video liste` zeigt die Szenen |
| `/akw demo` | Demonstrationsanlage nördlich der eigenen Position bauen |
| `/akw block <1\|2> <befehl>` | `status`, `szenario`, `zeitraffer`, `staebe`, `notabschaltung`, `ruecksetzen`, `quittieren`, `pumpe` und `kuehlwasser` für einen bestimmten Block; ohne `block` gelten sie für Block 1 |
| `/akw zuordnen <position> <1\|2>` | Monitor, Bedienpult, Reaktordruckbehälter-Controller oder Dampfauslass einem Block zuordnen |

Demonstrationsanlage: `/akw demo` baut ein eingezäuntes Werksgelände von 131 × 121 Blöcken mit Straßen, Parkplatz, Rasen und Bäumen. Alles, was dort steht, wird ersetzt; vorgesehen ist eine Flachwelt.

| Bereich | Inhalt |
|---|---|
| Block 1 (Süden) und Block 2 (Norden) | je Reaktorgebäude mit Galerie, Abklingbecken und Personenschleuse, Maschinenhaus mit Laufsteg und Werkstatt, Kühlturm |
| Leitwarten | Block 1 neben der Zufahrt, Block 2 westlich des Infozentrums |
| Schaltanlage | zwischen den Maschinenhäusern: Transformatoren, Sammelschiene, Leistungsschalter und Freileitung nach Osten |
| Notstromdiesel | vier Aggregate mit Tagestank; Schauobjekt ohne Einfluss auf die Simulation |
| Zwischenlager | Halle mit Behältern für abgebrannte Brennelemente; ebenfalls Schauobjekt |

Zwei Kraftwerksblöcke: Beide Reaktoren laufen unabhängig voneinander. Monitore und Pulte gehören immer zu einem Block; Bildschirme von Block 2 tragen oben die Kennzeichnung „Block 2“. Von Hand gesetzte Teile gehören zuerst zu Block 1. Das Video zeigt und steuert nur Block 1; Block 2 steht während der Aufnahme still.

Ältere Anlagen (109 × 63 Blöcke) vergrößert `/akw video` vor der Aufnahme automatisch, wenn die neue Fläche im Norden und Westen frei ist. Umbauten innerhalb der Anlage werden dabei ersetzt.

Dampfauslass: Dieser Block erzeugt die weißen Schwaden über dem Kühlturm. Ihre Stärke folgt der Abwärme der Anlage.

Erklärtafeln: Monitore haben zusätzlich vier animierte Bildschirmtypen (Verbrennung, Kernspaltung, Kettenreaktion, Energieumwandlung). In der Demonstrationsanlage hängen sie im Infozentrum westlich der Leitwarte.

Monitore: Schleichen und Rechtsklick wechselt den Bildschirmtyp. Benachbarte Monitore mit gleicher Ausrichtung und gleichem Typ bilden automatisch eine rechteckige Monitorwand.

Reaktordruckbehälter: 3 × 3 Blöcke Grundfläche, 4 Blöcke hoch. Unterste Ebene Hülle, Ebenen 1 und 2 Hülle ringsum mit Brennelement in der Mitte, oberste Ebene Hülle ringsum mit Steuerstabantrieb in der Mitte. Der Controller ersetzt vorne in Ebene 1 ein Hüllenteil. Rechtsklick auf den Controller zeigt den Zustand.

## Abweichungen und Präzisierungen gegenüber der Spezifikation

### Simulationsmodell (Abschnitt 6)

| Punkt | Umsetzung | Grund |
|---|---|---|
| Temperaturrückkopplung | Zwei Anteile: Brennstoff (Kerntemperatur, $\alpha_K = -1 \cdot 10^{-4}$) und Moderator (Primärtemperatur, $\alpha_P = -2 \cdot 10^{-4}$) statt nur der Kerntemperatur | Mit nur einem Anteil bleibt die Kerntemperatur bei verminderter Kühlung konstant; das Szenario „Steigende Reaktortemperatur“ wäre nicht darstellbar. |
| Kerntemperatur | Mittlere Brennstofftemperatur, Nennwert 600 °C | Ergibt mit dem Wärmeübergang plausible Anstiege bei Pumpenausfall. |
| Nachzerfallswärme | Drei Gruppen (3,17 % / 6,5 s, 1,69 % / 150 s, 1,64 % / 19 300 s) | Liegt zwischen 10 s und 1 h innerhalb von 25 % der Way-Wigner-Kurve (Test). |
| Druckhalter | Asymmetrisch: Heizungen gleichen bis 60 bar Druckabfall aus, Sprühung nur 8 bar Anstieg; Druck nie unter 1 bar | Verhindert negative Drücke beim Abkühlen. |
| Reaktorschutz | Kerntemperatur > 690 °C, Primärdruck > 172 bar, Durchfluss < 40 % bei Fluss > 30 % | Ein oder zwei ausgefallene Pumpen führen zu Warnungen und kritischen Alarmen, aber nicht sofort zur Abschaltung. So bleibt im Video Zeit für die manuelle Notabschaltung. |
| Szenario „temperaturanstieg“ | Pumpen 1 und 2 fallen aus | Erreicht nach etwa 3 Minuten Simulationszeit den kritischen Alarm, ohne automatische Abschaltung. |
| Einfahren der Steuerstäbe | Die Leistung sinkt, unterschwingt kurz und pendelt sich auf einem niedrigeren Niveau ein | Physikalisch richtig: Die sinkende Kühlmitteltemperatur gibt einen Teil der Reaktivität zurück. Der Test in 19.2 prüft daher „sinkt auf ein neues Niveau“ statt „monoton“. |
| Anfahren aus kaltem Zustand | Stäbe nur teilweise ausfahren (z. B. 0,6), dann schrittweise weiter | Kaltes Kühlmittel liefert viel positive Reaktivität. |

Diagnose: `./gradlew trace -PtraceArgs="TEMPERATURE_RISE 300 20"` gibt den Verlauf eines Szenarios als Tabelle aus.

### Multiblock (Abschnitt 11)

- Der Controller prüft das Muster einmal pro Sekunde in seinem Block-Entity-Tick statt ereignisgesteuert. Die Prüfung umfasst 35 Blöcke und ist sehr günstig. Ist ein Teil des Musters nicht geladen, wird die Prüfung verschoben.
- Der Zustand „gebildet“ wird im Weltspeicher der Anlage gemerkt. Das Entladen des Chunks ändert ihn nicht, nur der Abbau des Controllers.
- Ohne gebildeten Reaktordruckbehälter bleiben die Steuerstäbe eingefahren; Ausfahrbefehle werden abgelehnt.

### Anlagen-Zuordnung (Abschnitt 11.6, Entscheidung E9)

- Statt einer Anlage gibt es zwei Kraftwerksblöcke pro Welt (`PlantManager.PLANT_COUNT`). Jeder Monitor, jedes Pult, jeder Controller und jeder Dampfauslass speichert seine Anlagen-ID.
- Block 2 ruht im Nennbetrieb, bis sein Reaktordruckbehälter steht oder er bedient wird. Welten aus früheren Versionen laden unverändert als Block 1.

### Monitore und Rendering (Abschnitt 7)

- Entscheidung E7: Technik A (direktes Zeichnen). Rechtecke werden als farbige Vierecke über den Render-Typ für Texthintergründe gezeichnet, Text über den normalen Textpfad. Beides voll beleuchtet.
- Entscheidung E8: 64 virtuelle Pixel pro Block. Die Layouts sind für eine Zeichenfläche von 192 Pixeln Breite entworfen und werden auf die Wand skaliert. Einzelne Monitore (1 Block breit) zeigen eine Kompaktansicht mit drei Kennwerten.
- Der Bildschirminhalt wird nur neu aufgebaut, wenn ein neuer Snapshot eintrifft, sich die Wand ändert oder die Blinkphase eines unquittierten kritischen Alarms wechselt. Eine Interpolation zwischen Snapshots ist noch nicht umgesetzt; Werte springen mit etwa 4 Hz.
- Ab 48 Blöcken Entfernung wird nur noch eine vereinfachte Fläche ohne Text gezeichnet (Detailstufe).
- Monitorwände werden ohne Sichtbarkeitsprüfung pro Abschnitt gezeichnet, damit eine Wand nicht verschwindet, wenn nur ihr Master-Block außerhalb des Bildes liegt.

### Leitwarte (Abschnitt 9)

- Statt eines eigenen Pakets `ControlActionPayload` nutzt die Bedienung den normalen Rechtsklick auf Blöcke. Er überträgt die Trefferposition, und Minecraft prüft die Reichweite schon auf dem Server. Das Bedienelement bestimmt allein der Server; ein Client kann also keine unerlaubten Aktionen senden.
- Entscheidung E11: Alle Spieler dürfen die Pulte bedienen. Der Befehl `/akw` bleibt Operatoren vorbehalten.
- Nicht umgesetzt (optional): Drehzahl der Pumpen am Pult, Hupe, Szenariokonsole als Block und eine eigene Ratenbegrenzung.

### Multiplayer (Abschnitt 12)

- Snapshots gehen derzeit an alle Spieler der Welt, nicht nur an Spieler in Reichweite der Leitwarte. Bei zwei Blöcken pro Welt ist die Datenmenge klein (je etwa 150 Byte bei 4 Hz). Die Reichweitenbegrenzung folgt in M5.
- Beim Betreten der Welt erhält der Client zusätzlich den Verlauf der letzten 300 Sekunden Simulationszeit für die Trendkurven.

## Tests und Screenshots

- `./gradlew test` führt die Unit-Tests aus (Simulationskern, Alarme, Zahlenformat).
- `./gradlew runClientGameTest` startet einen Client, baut die Demonstrationsanlage in einer Flachwelt, spielt die Videoszenen durch und legt Screenshots unter `build/run/clientGameTest/screenshots` ab. Im Container ohne Grafikkarte: `xvfb-run -a -s "-screen 0 1920x1080x24" ./gradlew runClientGameTest`.

- `./gradlew runClientGameTest -PgameArgs="-Dakw.test=video"` bedient die Pulte mit echten Klicks und nimmt das Video auf. Mit `-Dakw.test=screenshots` laufen nur die Screenshots, mit `-Dakw.test.shots=^7` davon nur die Bilder, deren Name zum regulären Ausdruck passt. Weitere Schalter: `-Dakw.test.scene=7`, `-Dakw.video.width`, `-Dakw.video.height` (ungerade Werte werden abgerundet), `-Dakw.video.fps` und `-Dakw.video.format=mov`. Ohne Grafikkarte kleine Werte wählen, z. B. 800 × 450 bei 2 Bildern pro Sekunde.
- Unit-Tests prüfen für jede Szene, dass die Simulation zeigt, was der Sprechertext sagt.

## Screenshots

Automatisch vom Client-Gametest erzeugt (Auflösung verkleinert).

| Ansicht | Bild |
|---|---|
| Demonstrationsanlage aus der Luft | ![Luftbild](screenshots/01_anlage_luftbild.jpg) |
| Block 2 mit Schaltanlage | ![Block 2](screenshots/72_block2_von_weststrasse.jpg) |
| Schaltanlage | ![Schaltanlage](screenshots/76_schaltanlage.jpg) |
| Zwischenlager | ![Zwischenlager](screenshots/81_zwischenlager_innen.jpg) |
| Reaktordruckbehälter-Multiblock mit Controller | ![RDB](screenshots/05_reaktordruckbehaelter.jpg) |
| Leitwarte im Normalbetrieb | ![Leitwarte](screenshots/07_leitwarte_normalbetrieb.jpg) |
| Reaktorübersicht im Normalbetrieb | ![Übersicht](screenshots/10_reaktoruebersicht_normal.jpg) |
| Leitwarte im Störfall (zwei Pumpen ausgefallen) | ![Störfall](screenshots/31_stoerfall_leitwarte.jpg) |
| Reaktorkern im Störfall mit Trendkurve | ![Reaktorkern](screenshots/34_stoerfall_reaktorkern.jpg) |
| Reaktorübersicht nach der Notabschaltung | ![Notabschaltung](screenshots/41_notabschaltung_uebersicht.jpg) |
| Stromerzeugung: Nachzerfallswärme nach der Abschaltung | ![Nachzerfallswärme](screenshots/51_nachzerfallswaerme_stromerzeugung.jpg) |

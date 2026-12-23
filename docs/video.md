# Erklärvideo: Aufnahme und Schnitt

Ein Befehl im Spiel nimmt alle Szenen auf. Den Sprechertext gibt es auch vorab zum Lesen: [drehbuch.md](drehbuch.md). Danach fehlen nur noch die eigene Stimme und der Schnitt.

## Aufnehmen

1. Eine neue **Flachwelt** im Kreativmodus mit erlaubten Befehlen anlegen und betreten.
2. `/akw video` eingeben. Gibt es noch keine Demonstrationsanlage, wird sie an der eigenen Position gebaut.
3. Warten. Der Fenstertitel zeigt den Fortschritt, **Esc** bricht ab. Das Fenster darf im Hintergrund liegen und jede Größe haben, aber nicht minimiert sein.
4. Am Ende steht im Chat der Ordner mit den Videos zum Anklicken: `atomkraftwerke-videos/<Datum>/` im Spielordner.

| Befehl | Wirkung |
|---|---|
| `/akw video` | alle zehn Szenen (zusammen gut 5½ Minuten) |
| `/akw video szene 6` | nur Szene 6, z. B. zum Wiederholen |
| `/akw video liste` | alle Szenen mit Länge |

Außerhalb einer Flachwelt baut der Befehl nichts von selbst, weil dabei Gelände ersetzt wird. Dort zuerst `/akw demo` an einer ebenen Stelle ausführen. Auch in einer Flachwelt muss der Bauplatz (131 × 121 Blöcke) frei sein. In einer für das LAN geöffneten Welt geht die Aufnahme nicht.

Die Aufnahme verändert die eigene Anlage nicht: Anlagenzustand, Position, Spielmodus, Uhrzeit und Einstellungen sind danach wieder wie vorher. Nur das Wetter bleibt klar.

## Was im Ordner liegt

| Datei | Inhalt |
|---|---|
| `01_aussenansicht.mov` bis `10_abschluss.mov` | die Szenen in 1920 × 1080 mit 30 Bildern pro Sekunde, ohne Ton |
| `01_aussenansicht.srt` usw. | Untertitel je Szene |
| `gesamt.srt` | Untertitel für alle Szenen direkt hintereinander, ohne gekürzte Übergänge |
| `drehbuch.md` | Sprechertext mit Zeiten |

Ist das Programm [ffmpeg](https://ffmpeg.org/) installiert, entstehen automatisch kleinere `.mp4`-Dateien (H.264) statt `.mov` (Motion-JPEG). Für alle Szenen sollten 6 GB frei sein.

## Schneiden

Automatisch mit KI-Stimme, Übergängen und Untertiteln: siehe [video/README.md](../video/README.md). Die Quellen stehen in [quellen.md](quellen.md). Von Hand geht es so:

1. Die Videos nach Nummer sortiert auf die Zeitleiste ziehen.
2. Den Sprechertext aus `drehbuch.md` aufnehmen und unterlegen. Die Bilder sind auf ruhiges Sprechen abgestimmt.
3. Jede Szene hat vorn 1 s und hinten 1,5 s ruhiges Bild als Reserve zum Kürzen oder für Überblendungen.
4. Untertitel: Wer Szenen kürzt, nimmt die `.srt`-Dateien der einzelnen Szenen, sonst passt `gesamt.srt`.

Nimmt das Schnittprogramm keine `.mov`-Dateien an, hilft ffmpeg (siehe oben) und eine neue Aufnahme.

## Text ändern

Sprechertext, Kamerafahrten und Handlungen stehen in `VideoScript.java`. Länge, Untertitel und Drehbuch richten sich automatisch nach dem Text. `./gradlew test` prüft, ob die Simulation noch zu den Aussagen passt und das Video zwischen 2 und 6 Minuten lang ist. Danach `drehbuch.md` aus einem neuen Export nach `docs/` kopieren; auch das prüft ein Test.


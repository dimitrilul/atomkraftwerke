# Erklärvideo schneiden

Dieses Remotion-Projekt macht aus einer Aufnahme von `/akw video` ein fertiges Video: Titel, Kapitelkarten, Übergänge, KI-Stimme und Untertitel.

Voraussetzungen: Node.js ab 24, ffmpeg und ein OpenRouter-Schlüssel in `~/.config/openrouter/api-key`.

```bash
npm ci
npm run vorbereiten -- "<Spielordner>/atomkraftwerke-videos/<Datum>" matilda
npm run rendern -- probevideo
```

| Schritt | Ergebnis |
|---|---|
| `vorbereiten` | kopiert die Szenen, spricht jeden Satz aus `drehbuch.md` mit `elevenlabs/eleven-v4-turbo` und schreibt die Zeiten nach `public/daten.json` |
| `studio` | Vorschau im Browser |
| `rendern` | `out/<Name>.mp4` mit zuschaltbaren Untertiteln, dazu `out/<Name>.srt` |

Ein Durchlauf der Stimme kostet etwa 0,15 $. Bereits gesprochene Sätze liegen in `public/roh` und werden nicht noch einmal berechnet; nur geänderter Text oder eine andere Stimme erzeugt neue Anfragen.

`public/` und `out/` gehören nicht ins Repository.

## Schnitt ändern

- `src/schnitt.ts`: welcher Übergang wo steht, Länge von Titel, Kapitelkarten und Schluss. Alle Zeiten und die Untertitel ergeben sich daraus.
- `src/Karten.tsx`: Texte auf Titel-, Kapitel- und Schlusskarte.
- `src/Skizzen.tsx`: Filzstift-Skizzen auf den Kapitelkarten.
- `src/quellen.ts`: Quellenblatt am Ende, geprüfte Angaben in [docs/quellen.md](../docs/quellen.md).
- `src/Bauteil.tsx`: Beschriftung der Maschinen in Szene 3.

Die Aufnahme läuft im Originaltempo. Nur wo die Stimme länger braucht als das Bild, wird das Bild etwas verlangsamt.

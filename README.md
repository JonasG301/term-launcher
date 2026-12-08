# term – minimalistischer Terminal-Launcher

Kotlin + Jetpack Compose, minSdk 29, getestet für Pixel 7 (Gestensteuerung).

## Bauen und installieren

1. Ordner in Android Studio öffnen und Gradle-Sync abwarten.
   Falls Android Studio ein Update für das Android-Gradle-Plugin vorschlägt, einfach annehmen.
2. Am Pixel: Entwickleroptionen → USB-Debugging an, per USB verbinden.
3. In Android Studio auf **Run** tippen (oder `./gradlew installDebug`).
4. Im Launcher `:launcher` eingeben und **term** als Standard-App für den Startbildschirm wählen.

Für eine schnellere Version ohne Debug-Overhead: `./gradlew installRelease`
(nutzt den Debug-Schlüssel, nur für dich selbst gedacht).

## Bedienung

| Aktion | Wirkung |
|---|---|
| Auf `❯` tippen oder auf freier Fläche hochwischen | Suche, Tastatur öffnet sich |
| Tippen | Treffer erscheinen, grauer Text ist der Vorschlag |
| Enter | besten Treffer starten |
| Daumen auf Buchstabenleiste ziehen | Apps zum Buchstaben, loslassen startet |
| …dabei nach links ziehen | eine andere App aus der Liste wählen |
| Auf freier Fläche runterwischen | Benachrichtigungen |
| Lange auf eine App drücken | `[+fav]` `[↑]` `[info]` `[löschen]` |
| Auf die Uhr tippen | Wecker |
| Auf das Datum tippen | Kalender |

## Befehle

Tippe `:` für die Liste. Abkürzungen funktionieren (`:th` → `:theme`).

```
:theme <tokyo|cat|gruv|mono>   farben
:timer <min>                   timer ohne uhr-app zu öffnen
:wlan  :bt                     schnellzugriff
:name <name>                   name im prompt
:strip <on|off>                buchstabenleiste
:settings                      android-einstellungen
:launcher                      standard-launcher wählen
```

## Aufbau

```
MainActivity          Home-Activity, Reset bei Home-Taste
LauncherViewModel     Zustand, Befehle, Favoriten
AppRepository         App-Liste über LauncherApps (inkl. Arbeitsprofil, live bei Installationen)
Search                Präfix → Wortanfang → enthalten → fuzzy
Prefs                 DataStore (Theme, Name, Favoriten, Leiste)
ui/LauncherScreen     Hauptscreen
ui/AlphabetStrip      Buchstabenleiste + Overlay
ui/Prompt             Eingabezeile mit Block-Cursor und Vorschlag
```

## Schrift

JetBrains Mono, © The JetBrains Mono Project Authors, SIL Open Font License 1.1
(https://github.com/JetBrains/JetBrainsMono/blob/master/OFL.txt).

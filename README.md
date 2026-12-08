# Trtl Core (Fabric-Mod für Minecraft 26.2)

Client-seitige Mod für den Trtl Client. Stand: **Gerüst, ungetestet.**

## Was schon drin ist
- Auto-Essen (Hotbar)
- XP-Mender: Flasche per Nebenhand-Swap werfen, bis das Werkzeug in der Haupthand repariert ist (nur mit Mending)
- Enderperlen-Rettung vor dem Void (simulierte Flugbahn zur letzten sicheren Position)
- Mini-Panel (rechte Shift-Taste) mit Start/Stopp, Modus, Layer hoch/runter
- AutoBuildController als zentrale Schnittstelle (noch Platzhalter)

## Bauen
1. JDK 25 installieren
2. Im Projektordner einmal `gradle wrapper --gradle-version 9.5.1` ausführen (braucht installiertes Gradle)
3. `./gradlew build` bzw. `./gradlew runClient` zum Testen

## Hinweise
- 26.x ist unobfuscated: Mojang-Namen, kein Yarn, keine `modImplementation`.
- Versionsnummern in `gradle.properties` bitte auf https://fabricmc.net/develop prüfen.
- Falls Klassen/Methoden nicht gefunden werden: im Fabric-Blog zu 26.2 nach Umbenennungen schauen.

## Nächste Schritte
1. Baritone (26.2-Fork) als Dependency einbinden, BuilderProcess starten/stoppen
2. Litematica/MaLiLib einbinden: aktive Platzierung und Layer lesen/setzen
3. Shulker-Nachschub
4. Abbau-Modus (3x3-Hacke), Lava/Wasser zubauen

## JAR automatisch bauen lassen (ohne lokales Setup)
Projekt in ein GitHub-Repo pushen. Unter "Actions" läuft "Build Trtl Mod"; die fertige .jar
liegt danach beim Lauf unter "Artifacts" (trtl-mod-jar). Die Datei ohne "-sources" in den mods-Ordner legen.

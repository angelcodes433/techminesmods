# TechMines Dungeons HUD (Fabric, Minecraft Java 1.21.11)
## Build without installing tools
1. Make a new GitHub repository and upload everything inside this folder, including `.github`.
2. Open the Actions tab, wait for "build", download the `mod-jar` artifact and unzip it.
3. Put the jar (not -sources) and Fabric API in `.minecraft/mods`. Install Fabric Loader for 1.21.11.

Local build: JDK 21 + Gradle 9.2, run `gradle build`.

## Use
J opens the menu (toggles, colors, move and resize).
If Auto doesn't detect Dungeons, set Mode to ON in the menu, run a dungeon, then press Capture (in Move / resize)
and check `config/techmines_dungeons_capture.txt` for the real wording.

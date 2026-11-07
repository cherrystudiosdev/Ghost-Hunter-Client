# Ghost Hunter Client

Ghost Hunter Client 1.0.0 is an MIT-licensed, client-side Fabric utility mod for Minecraft Java 26.3 Wilderness Bound.

**Use this client in your own singleplayer worlds and on servers where these features are permitted. Most multiplayer servers prohibit cheating and can ban accounts for it. You are responsible for following the Mojang EULA and the rules of any server you join.**

## Installation

Install Java 25, then install a Fabric Loader profile for Minecraft Java 26.3. Place the Fabric API JAR and `ghosthunter-1.0.0.jar` in that profile's `mods` directory and launch it. The source JAR is for development.

## Controls

- Press **Right Shift** in a world to open ClickGUI. Press it again or press **Escape** to close. Change the binding in **Options → Controls → Key Binds → Ghost Hunter Client**.
- Left-click a module to toggle it. Right-click it for settings. Click **Bind**, then press a key or mouse button to assign it. Middle-click a module or hover it and press **Delete** to clear the bind.
- Drag a title bar to move its panel. Click the bar to collapse or expand it. Scroll inside long lists. **Ctrl+F** opens the search field.
- Enable **Hud** and drag its readouts in ClickGUI. Right-click **Hud** to configure which readouts appear.
- Enable **Terminal** and press the grave-accent key to open the local console. Enabled Terminal also handles dot commands typed in chat.

```text
.help
.toggle Hud
.bind Hud k
.bind Hud none
.friend add ExamplePlayer
.friend remove ExamplePlayer
.friend list
.config save practice
.config load practice
```

Configuration lives under `config/ghosthunter/`. Profiles use case-insensitive ASCII names of 1–32 characters. Modules, settings, friends and placements are saved in versioned JSON. Corrupt profiles restore defaults. A missing profile preserves the current configuration. Game packet modules operate through the existing Minecraft connection. The mod contains no separate network client, telemetry, account collection or update checks.

## Verified Versions

| Component | Version | Verification |
| --- | --- | --- |
| Minecraft Java | 26.3 | [Mojang release notes](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-3) |
| JDK | Eclipse Temurin 25.0.5+8 | `java -version` and the official 26.3 game manifest |
| Fabric Loader | 0.20.1 | [Fabric Develop](https://fabricmc.net/develop/) and [Loader Maven POM](https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.pom) |
| Fabric API | 0.165.2+26.3 | [Fabric Maven](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.165.2+26.3/) |
| Fabric Loom | 1.19.4 | [Fabric Maven](https://maven.fabricmc.net/net/fabricmc/fabric-loom/1.19.4/) and Gradle configuration output |
| Gradle | 9.8.2 | Supplied wrapper and official distribution SHA-256 |
| LWJGL SDL | 3.4.3 | Official Mojang 26.3 game manifest |
| Fabric Client GameTest API | 6.0.12+131f8d475d | [Fabric Maven](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-client-gametest-api-v1/6.0.12+131f8d475d/), matching the API bundle's networking dependency |
| JUnit Jupiter / jqwik | 5.14.4 / 1.10.2 | Maven Central and Gradle test resolution |
| Checkstyle / Error Prone | 14.4.0 / 2.52.0 | Maven Central and Gradle analysis |
| SpotBugs engine | 4.10.5 | Gradle dependency resolution |
| SpotBugs Gradle plugin / Error Prone Gradle plugin | 6.5.13 / 5.2.0 | Gradle Plugin Portal |

The supplied split-source template uses non-remapping Loom and official unobfuscated names. Production logic and assets live in `src/client` and the main source set contains mod metadata. 26.3 removed GLFW, so Right Shift uses Minecraft's SDL-backed `InputConstants.KEY_RSHIFT`. The current [class tweaker format](https://docs.fabricmc.net/develop/class-tweakers/) starts with `classTweaker v1 official`. This mod uses focused mixins and accessors.

## Build and test

```powershell
.\gradlew.bat clean build --console=plain
.\gradlew.bat runClientGameTest --console=plain
```

On Unix-like systems use `./gradlew`. The release JAR and sources JAR are in `build/libs`. The game test opens a graphical client and creates disposable local worlds. Build and game test results are recorded in [BUG_REPORT.md](BUG_REPORT.md).

## Module Reference

Every module has a persistent bind. Settings shown are in addition to the bind.

| Module | Category | Behavior | Settings |
| --- | --- | --- | --- |
| NoMiningTrace | Player | Targets a block through an entity while the attack key is held. | Bind only |
| AutoRespawn | Player | Respawns automatically after the death screen appears. | Bind only |
| ChestStealer | Player | Quick-moves one chest stack at a time. | Delay 3 ticks (1–20) |
| GhostHand | Player | Uses the block behind a non-interactable entity under the cursor. | Bind only |
| AntiHunger | Player | Keeps the local player from sprinting to conserve food. | Bind only |
| NoRotate | Player | Preserves your view when the server corrects your position. | Bind only |
| Freecam | Player | Detaches the camera. Use movement, jump, and sneak to fly. | Speed 0.45 (0.05–2) |
| NoSwing | Player | Suppresses local hand-swing animations. | Bind only |
| AutoTool | Player | Selects the fastest suitable hotbar tool while mining. | Bind only |
| AutoFish | Player | Reels in a biting hook and casts again with a held fishing rod. | Recast 8 ticks (3–40) |
| Scaffold | Player | Places a held block underfoot using a neighboring solid face. | Delay 4 ticks (2–20) |
| XCarry | Player | Keeps the 2×2 crafting grid open when closing your inventory. | Bind only |
| Sneak | Player | Holds sneak while you play. | Bind only |
| Timer | Player | Changes the rate of local client simulation ticks. | Multiplier 1.10× (0.50–1.50×) |
| Blink | Player | Holds movement and sends the latest position when released or the buffer limit is reached. | Bind only |
| NoBadEffects | Render | Suppresses blindness and darkness visuals, nausea and screen distortion. | Bind only |
| StorageESP | Render | Outlines loaded storage blocks through walls. | Range 40 blocks (4–96), color |
| NoHurtCam | Render | Suppresses the damage camera tilt. | Bind only |
| NameTags | Render | Shows player names, distance, and health through walls. | Range 48 blocks (4–96), color |
| NoOverlay | Render | Hides fire, water, and suffocation overlays. | Bind only |
| Brightness | Render | Brightens the extracted world lightmap. | Bind only |
| ItemESP | Render | Outlines dropped items and displays stack counts. | Range 28 blocks (4–64), color |
| Terminal | Render | Enables the local terminal key and dot commands in chat. | Bind only |
| ClickGui | Render | Enables a custom highlight color for the always-available ClickGUI. | Accent color |
| Tracers | Render | Draws lines from the crosshair to nearby players. | Range 48 blocks (4–96), color |
| Xray | Render | Outlines selected ore blocks in loaded chunks through walls. | Range 14 blocks (4–24), color, all ores or valuables |
| ESP | Render | Outlines nearby living entities through walls. | Range 40 blocks (4–96), color |
| Hud | Render | Shows individually movable readouts and an active module list. | Watermark, module list, coordinates, FPS, ping, text color |
| CrystalOptimizer | Combat | Removes hit end crystals locally while awaiting server confirmation. | Bind only |
| ClickAimAssist | Combat | Nudges aim toward a visible target before an attack. | Aim cone 8° (1–20°) |
| ShieldBreaker | Combat | Temporarily selects a hotbar axe against a blocking target. | Bind only |
| AntiMisclick | Combat | Cancels attacks on air, optionally also blocks. | Block swings |
| AutoCrystal | Combat | While holding a crystal, places on the aimed base and hits nearby crystals. | Delay 5 ticks (3–20) |
| JumpReset | Combat | Jumps after a new hit while you are grounded and moving forward. | Bind only |
| ElytraSwap | Combat | Equips an inventory elytra while falling with jump held, then swaps back on landing. | Bind only |
| AutoTotem | Combat | Moves a totem into the offhand below the configured health. | Health 10 HP (1–20) |
| AutoArmor | Combat | Equips better armor based on defense, toughness, and condition. | Bind only |
| TriggerBot | Combat | Attacks a living target under the crosshair when charged. | Falling only |
| AimAssist | Combat | Smooths aiming toward visible living targets while attack is held. | 2°/tick (0.25–8) |
| Hitboxes | Combat | Expands client raycast boxes around living targets. | Padding 0.15 blocks (0–0.6) |
| Misplace | Combat | Moves the effective target box toward your eye by a bounded distance. | Offset 0.15 blocks (0–0.6) |
| Velocity | Combat | Scales horizontal and vertical server knockback. | Horizontal 0.5, vertical 1 (both 0–1) |
| Reach | Combat | Extends local entity targeting within the configured range. | 3.5 blocks (3–6) |
| WTap | Combat | Releases sprint on attack and restores it on the next tick while moving. | Bind only |
| MoveClickBypass | Movement | Stops movement briefly when sending an inventory click. | Bind only |
| InventoryMove | Movement | Reads physical movement keys while a container screen is open. | Allow jump |
| NoJumpDelay | Movement | Removes the repeat-jump cooldown for the local player. | Bind only |
| NoSlowDown | Movement | Removes the local movement penalty from using an item. | Bind only |
| EntityControl | Movement | Steers a living mount locally when it cannot normally be controlled. | Speed 0.24 (0.05–0.65) |
| StairsSpeed | Movement | Maintains a minimum walking speed on stairs of any material. | Speed 0.27 (0.1–0.45) |
| WaterWalk | Movement | Keeps the player buoyant at the water surface unless sneaking. | Bind only |
| SafeWalk | Movement | Applies sneak edge protection while walking. | Bind only |
| NoPush | Movement | Ignores client-side entity and fluid pushes. | Bind only |
| Spider | Movement | Climbs vertical walls while pushing into them. | Bind only |
| Strafe | Movement | Applies horizontal velocity in the pressed movement direction. | Speed 0.22 (0.1–0.45) |
| Sprint | Movement | Starts sprinting when forward input and vanilla sprint conditions allow it. | Bind only |
| Step | Movement | Increases the local player's collision step height. | Height 1 block (0.6–1.5) |
| Fly | Movement | Flies with movement keys, jump to rise and sneak to descend. | Speed 0.32 (0.08–0.8) |
| MiddleClickFriend | Misc | Middle-click a player to add or remove them as a friend. | Bind only |
| NoFriendDamage | Misc | Blocks direct attacks on players in your friend list. | Bind only |
| NoChangeHotbar | Misc | Prevents server-forced hotbar selection changes. | Bind only |
| LegitCrosshair | Misc | Uses a small static crosshair with an optional target color. | Target color |
| KeybindPearl | Misc | Throws one ender pearl when enabled, then switches itself off. | Bind only |
| StaticFOV | Misc | Keeps camera FOV at the configured vanilla value. | Bind only |
| PingSpoof | Misc | Adds a bounded delay to vanilla keep-alive replies. | Delay 150 ms (0–750) |
| PortalFix | Misc | Keeps inventory and other screens open inside portals. | Bind only |
| SaverBreakBlock | World | Stops mining before a damageable tool breaks. | Durability left 3 (1–32) |
| NoGlitchBlock | World | Waits for server confirmation before removing mined blocks. | Bind only |
| PacketBreak | World | Uses a sequenced start and stop mining action with measured break progress. | Bind only |
| WorldTime | World | Overrides the displayed dimension clock locally. | Time 6000 (0–23999) |
| BlockFixer | World | Requests a mining abort and refreshes the aimed block when enabled. | Bind only |
| FastPlace | World | Reduces repeat delay for held block items. | Delay 1 tick (0–4) |
| Weather | World | Overrides displayed rain and thunder locally. | Clear, Rain, Thunder |
| Nuker | World | Mines nearby exposed blocks while attack is held. | Radius 3 blocks (1–4) |

## Scope and limitations

- The ClickGUI follows the supplied written panel order, spacing, shape and palette. A screenshot comparison against an original reference requires the original image.
- ESP and Xray are screen-space outlines over geometry the client has loaded. Server-side ore concealment and untracked entities limit what they can display. Xray highlights ore positions through terrain.
- Reach, movement, inventory and mining changes remain subject to server authority. A server can reject attacks, movement, inventory changes or block actions.
- NoFriendDamage protects direct targeted attacks. Area damage, projectiles and damage applied by the server are outside that check.
- StairsSpeed uses the vanilla stair class, Scaffold and FastPlace use the vanilla block-item type, and Nuker uses block hardness, reach and outline raycasts. Those paths include the new 26.3 materials without maintaining a manual list. Individual new block and creature interactions are outside the lifecycle smoke test.
- The game test exercises lifecycle, inputs and recovery. It does not establish long-duration memory behavior or validate every gameplay interaction.




#   G h o s t - H u n t e r - C l i e n t 
 
 #   G h o s t - H u n t e r - C l i e n t  
 
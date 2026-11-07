<div align="center">

# 👻 Ghost Hunter Client

### A clean, transparent, open-source utility client for Minecraft Java 26.3 "Wilderness Bound"

![Minecraft](https://img.shields.io/badge/Minecraft-26.3-62B47A?style=for-the-badge&logo=minecraft&logoColor=white)
![Fabric](https://img.shields.io/badge/Mod%20Loader-Fabric-DBD0B4?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-25-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-3D4DFF?style=for-the-badge)
![Side](https://img.shields.io/badge/Side-Client--only-555555?style=for-the-badge)

**74 modules** • **Clean ClickGUI** • **Right Shift to open** • **No telemetry** • **100% open source**

</div>

---

## ✨ What is Ghost Hunter Client?

Ghost Hunter Client is a client-side Fabric mod for Minecraft Java Edition **26.3 (Wilderness Bound)**. It gives you a sharp, minimal ClickGUI and a large set of utility modules across five categories: Player, Render, Combat, Movement, and Misc, plus a World panel.

It is built with a focus on **code quality, stability, and transparency**.

---

## 🛡️ Why you can trust it

| | |
|---|---|
| 🔍 **Fully open source** | Every line of code is readable on GitHub. No obfuscation. |
| 📡 **Zero telemetry** | No analytics, no tracking, no hidden network calls. |
| 🔐 **Never touches your account** | No token, session, password, or file collection. Ever. |
| 🚫 **No backdoors** | No remote code loading, no hidden commands. |
| 💾 **Safe configs** | Atomic saves. A corrupted config falls back to safe defaults instead of crashing. |
| 🧪 **Tested** | Unit tests, fuzz tests, and in-game client gametests. |
| 🧱 **Crash-guarded modules** | A faulty module disables itself and tells you, instead of crashing your game. |

> 💡 Don't just take our word for it: read the source, build it yourself, and compare the JAR.

---

## 🎮 Features

- 🖱️ **ClickGUI** with draggable, collapsible panels, per-module settings, search (`Ctrl+F`), and tooltips
- ⌨️ **Right Shift** opens and closes the GUI in-game (rebindable in Minecraft's Controls menu)
- 🧩 **74 modules** with sliders, toggles, enums, color pickers, and keybinds
- 📟 **Terminal** with an in-game command console
- 🖥️ **HUD** with an ArrayList, watermark, coordinates, FPS, and ping
- 👥 **Friend system** (middle-click to add, saved across sessions)
- 💼 **Config profiles** (`.config save <name>` / `.config load <name>`)
- 🌲 **26.3 ready** and built for the Wilderness Bound content (Dappled Forest, Poplar, Abandoned Camps, and more)

---

## 📦 Installation

1. ☕ Install **Java 25** (Temurin recommended).
2. 🧵 Install [**Fabric Loader**](https://fabricmc.net/use/) for Minecraft **26.3**.
3. 📚 Download [**Fabric API**](https://modrinth.com/mod/fabric-api) for 26.3 and put it in your `mods` folder.
4. 👻 Download `ghosthunter-1.0.0.jar` from the [**Releases**](../../releases) page and put it in your `mods` folder.
5. ▶️ Launch the game and press **Right Shift** to open the ClickGUI.

---

## 🧩 Modules

<details>
<summary><b>🧍 Player (15)</b></summary>

`NoMiningTrace` `AutoRespawn` `ChestStealer` `GhostHand` `AntiHunger` `NoRotate` `Freecam` `NoSwing` `AutoTool` `AutoFish` `Scaffold` `XCarry` `Sneak` `Timer` `Blink`
</details>

<details>
<summary><b>👁️ Render (13)</b></summary>

`NoBadEffects` `StorageESP` `NoHurtCam` `NameTags` `NoOverlay` `Brightness` `ItemESP` `Terminal` `ClickGui` `Tracers` `Xray` `ESP` `Hud`
</details>

<details>
<summary><b>⚔️ Combat (16)</b></summary>

`CrystalOptimizer` `ClickAimAssist` `ShieldBreaker` `AntiMisclick` `AutoCrystal` `JumpReset` `ElytraSwap` `AutoTotem` `AutoArmor` `TriggerBot` `AimAssist` `Hitboxes` `Misplace` `Velocity` `Reach` `WTap`
</details>

<details>
<summary><b>🏃 Movement (14)</b></summary>

`MoveClickBypass` `InventoryMove` `NoJumpDelay` `NoSlowDown` `EntityControl` `StairsSpeed` `WaterWalk` `SafeWalk` `NoPush` `Spider` `Strafe` `Sprint` `Step` `Fly`
</details>

<details>
<summary><b>🎛️ Misc (8)</b></summary>

`MiddleClickFriend` `NoFriendDamage` `NoChangeHotbar` `LegitCrosshair` `KeybindPearl` `StaticFOV` `PingSpoof` `PortalFix`
</details>

<details>
<summary><b>🌍 World (8)</b></summary>

`SaverBreakBlock` `NoGlitchBlock` `PacketBreak` `WorldTime` `BlockFixer` `FastPlace` `Weather` `Nuker`
</details>

---

## ⌨️ Controls

| Action | Input |
|---|---|
| Open / close ClickGUI | `Right Shift` (rebindable) |
| Toggle a module | Left click |
| Module settings | Right click |
| Clear a keybind | Middle click or `Delete` |
| Move a panel | Drag its title |
| Collapse / expand a panel | Click its title |
| Search modules | `Ctrl + F` |

---

## 🔨 Building from source

Requirements: **JDK 25** and an internet connection (Gradle downloads dependencies on the first build).

```bash
git clone https://github.com/cherrystudiosdev/Ghost-Hunter-Client.git
cd Ghost-Hunter-Client
./gradlew clean build
```

On Windows, use `gradlew.bat clean build`.

The compiled JAR will be at `build/libs/ghosthunter-1.0.0.jar`.

### 🧪 Running the tests

```bash
./gradlew test
```

---

## 📋 Verified versions

| Component | Version |
|---|---|
| Minecraft | 26.3 |
| Java | 25 |
| Fabric Loader | see `gradle.properties` |
| Fabric API | see `gradle.properties` |
| Fabric Loom | see `build.gradle` |

---

## ⚠️ Disclaimer

> **Please read this before using the client.**
>
> Ghost Hunter Client is intended for **your own singleplayer worlds** and for **servers where such utilities are explicitly allowed**. Most multiplayer servers prohibit cheating and will ban accounts that use it. Following the [Minecraft EULA](https://www.minecraft.net/en-us/eula) and each server's rules is **your responsibility**. The authors are not responsible for bans or any other consequences of misuse.
>
> This project is not affiliated with, endorsed by, or associated with Mojang Studios or Microsoft.

---

## 🐛 Reporting issues

Found a bug? 🕵️ Please [open an issue](../../issues) and include:

- Your Minecraft, Fabric Loader, and Fabric API versions
- The module involved
- Your `latest.log` (or the crash report)
- Steps to reproduce

---

## 🤝 Contributing

Contributions are welcome! 💙

1. 🍴 Fork the repository
2. 🌿 Create a feature branch (`git checkout -b feature/my-feature`)
3. ✅ Make sure `./gradlew clean build` passes with all tests green
4. 📬 Open a Pull Request

---

## 📜 License

Released under the **MIT License**. See [`LICENSE`](LICENSE) for details.

---

<div align="center">

### 👻 Built with care. Hunt smart.

⭐ If you like the project, consider giving it a star!

</div>

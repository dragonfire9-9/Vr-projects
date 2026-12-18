# Zenith Client

A modular Minecraft Java Edition PvP client built on Fabric. Clean event-driven core, GSON-persisted settings, draggable HUD, click GUI, and a batch of real combat/visual/movement modules.

**Target:** Minecraft `1.21.1` · Fabric Loader `0.16.5` · Fabric API `0.102.1` · Java 21

> Use this on servers that allow modified clients, in LAN worlds, or in your own test realms. You know what you have permission to run.

## Features

### Combat
- **AutoCrystal** — place/break end crystals with damage scoring (`dmg(target) − dmg(self)`), config for ranges, damage floors, per-tick throttles, silent rotation, and optional swap.
- **AutoMace** — detects a mace, tracks fall state, swaps and attacks on the predicted landing tick, swaps back.
- **Triggerbot** — attacks the entity under the crosshair with filters (players / mobs / both), range, delay, weapon-only, and crit-only checks.

### Visuals
- **XRay** — see configured blocks through terrain (`Block#shouldDrawSide` mixin), reloads chunks on toggle, default set covers diamond/netherite/emerald/gold/iron/copper/lapis/redstone/coal (plus deepslate + nether variants).
- **Fullbright** — `WorldRenderer#getLightmapCoordinates` mixin returns max light level without touching gamma.

### Movement / Player
- **Sprint** — always sprint; optional omni-direction and keep-on-hit.
- **NoFall** — spoof on-ground on fall.

### Compatibility
- **ServerCompat** — logs setbacks, classifies the server heuristically, exposes latency so timing-sensitive modules can space actions. **Not a bypass guarantee.**

### Interface
- Click GUI with search, draggable panels, right-click to collapse / expand settings, dark theme.
- HUD: watermark, FPS, coords, ping, direction, active-module list, target info with health bar.
- GSON-backed profile system in `.minecraft/config/zenith/profiles/*.json`.
- Keybinds per module via `KeySetting` (default `RightShift` opens GUI).

## Building

Prereqs: JDK 21 on PATH.

```bash
./gradlew build
```

Produces `build/libs/zenith-client-0.1.0.jar`. Drop it into `.minecraft/mods/` alongside `fabric-api` and start Minecraft with the Fabric 1.21.1 loader.

## Running in the dev environment

```bash
./gradlew runClient
```

Fabric Loom handles the mappings and a one-shot Minecraft install. First run downloads Minecraft; subsequent runs are cached.

## Project layout

```
src/main/java/dev/zenith/client/
├── ZenithClient.java            entry point, wires Fabric events to the bus
├── event/                       EventBus, Cancellable, event types
├── module/
│   ├── Module.java              base + lifecycle + tick plumbing
│   ├── Category.java
│   ├── ModuleManager.java       registry + key dispatch
│   ├── setting/                 Bool, Number, Enum, Key, Color, Blocks
│   └── modules/{combat,visual,movement,player,misc,anticheat}/
├── gui/
│   ├── click/                   ClickGui, Panel, Theme
│   └── hud/                     HudElement, HudManager, elements/
├── config/ConfigManager.java    GSON profile load/save
├── util/                        CrystalDamage, Rotations, Targeting, InvUtils
└── mixin/                       Keyboard, Network, GameRenderer, WorldRenderer, Block
```

## Extending

Add a module in two steps:
1. Create a class in `module/modules/<category>/` extending `Module`, add `Setting<?>` fields with `addSetting(...)`, override `onEnable`/`onDisable`/`onTick` as needed.
2. Register it in `ModuleManager#registerDefaults`.

Settings auto-serialize. The ClickGUI picks them up by type.

## Testing

```bash
./gradlew test
```

Includes unit tests for the event bus, module lifecycle, and setting round-trip. For in-game testing use `runClient` and connect to a local LAN world or singleplayer flat world.

## Keys

| Key          | Action           |
|--------------|------------------|
| `RightShift` | Open ClickGUI    |
| `ESC`        | Close ClickGUI   |
| per-module   | Toggle (bind in GUI, right-click a module for settings, click "Bind" and press a key) |

## License

MIT. See `LICENSE`.

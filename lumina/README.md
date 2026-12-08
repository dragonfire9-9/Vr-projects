# Lumina — a visual and audio overhaul for Minecraft (Java Edition)

Lumina changes the look and sound of Minecraft. It comes as one **Fabric mod jar** that bundles:

| Part | What you get |
|---|---|
| **Shader pack** (Iris / OptiFine) | Volumetric **god rays** traced through the shadow map · soft **coloured shadows** (stained glass tints light) · **dynamic hand-held lighting** (hold a torch, soul lantern, redstone torch… and the world around you lights up in that colour) · flickering warm torch light · HDR **bloom**, **anamorphic glare** and a **lens flare** with starburst on the sun · round HDR sun with corona · procedural sky with golden hour and dusk purples · **water** with animated waves, Fresnel **screen-space reflections**, depth absorption and **caustics** · reflective **rain puddles** on wet ground · sun glare (GGX specular) on metals, gems and polished stone · glowing emissive blocks (lava, glowstone, froglights…) · height fog in valleys · eye adaptation, ACES filmic tone mapping, colour grade, vignette, chromatic aberration, film grain · **waving leaves, grass, crops and flowers** in gusting wind |
| **View model animation** | The first-person hand/item breathes, lags behind when you turn the camera, and drifts with your movement |
| **3D view models** | All six swords are true 3D models (pommel, wrapped grip, crossguard, bevelled blade, raised fuller, tapered tip) · torches, soul torches, redstone torches, lanterns and soul lanterns are held as 3D objects · new first-person pose for every tool and item |
| **Particles** | 97 new particle sprites: billowing smoke, flame wisps, soft glowing sparks and glitter, refractive bubbles, splash droplets, starburst crits, smooth sweep arcs, fireball → smoke explosions. Nothing blocky |
| **Sound design** | 36 original sounds made from scratch: layered rain with individual droplets, muffled rain on roofs, rolling thunder, 9 eerie cave ambiences with echoing drips, fire and campfire crackle, babbling water, bubbling lava, underwater ambience, and bell-chime level-up / XP / UI sounds |

Everything is generated procedurally by the scripts in `tools/`. No vanilla or third-party assets are redistributed.

## Install

1. Install **Fabric Loader** for Minecraft 1.20 or newer, plus **Fabric API**, **Iris** and **Sodium**.
2. Put `dist/Lumina-1.0.0.jar` into `.minecraft/mods`.
3. Start the game. On first launch, Lumina copies its shader pack to `.minecraft/shaderpacks/Lumina-Shaders.zip`. If you have not picked a shader pack yet, it also selects Lumina and turns shaders on. If you already use another pack, it leaves your choice alone, so you can pick Lumina under *Video Settings → Shader Packs*.

No Fabric? You can use the two files separately:
* `dist/Lumina-Shaders.zip` → `.minecraft/shaderpacks/` (works with OptiFine or Iris)
* `dist/Lumina-Resources.zip` → `.minecraft/resourcepacks/` (sounds, particles, 3D models)

## Settings
In the shader menu you can pick a **Low / Medium / High / Ultra** profile. You can also tune each part: lighting, shadows, god rays, water, animation, and camera/post FX (bloom, flare, exposure, saturation, and so on).

## Build from source
```
./build.sh                 # validates the GLSL, then builds dist/*.jar and the two zips
python3 tools/gen_sounds.py    resources/assets/lumina/sounds               # regenerate audio (numpy, scipy, ffmpeg)
python3 tools/gen_particles.py resources/assets/minecraft/textures/particle # regenerate particles (numpy, Pillow)
python3 tools/gen_models.py    resources/assets/minecraft/models/item       # regenerate 3D swords
```
The mod only needs Fabric Loader's public `PreLaunchEntrypoint` / `FabricLoader` API. It is compiled against the small API stubs in `stubs/`, which are not packaged into the jar.

## Layout
```
shaderpack/shaders/   GLSL programs (gbuffers_*, shadow, composite, composite1, final) + lib/ + program/
resources/assets/     sounds.json, sounds, particle textures, item models, icon
src/main/java/        pre-launch installer
tools/                procedural generators + shader validator
dist/                 built jar and zips
```

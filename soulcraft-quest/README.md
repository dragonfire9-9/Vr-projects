# Soul Craft (Unity, Meta Quest)

A VR launcher for Minecraft: Java Edition aimed at standalone Quest headsets, supporting versions **1.8.x → 26.x**.

> NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.
> Inspired by QuestCraft; not affiliated with the QuestCraft team.

## Open and run it

1. Install **Unity 6 LTS** (6000.0.x) with **Android Build Support** (OpenJDK + Android SDK/NDK) from Unity Hub.
2. Unity Hub → **Add → Add project from disk** → pick this `soulcraft-quest` folder, open it with Unity 6.
3. In the menu bar: **Soul Craft → 1. Install XR Packages**. Say **Yes** if Unity asks to enable the new Input System and restart.
4. Open **Edit → Project Settings → XR Plug-in Management** once (this creates its settings).
5. **Soul Craft → 2. Configure for Quest**. This sets Android/IL2CPP/ARM64/Vulkan, turns on OpenXR with *Meta Quest Support*, and creates `Scenes/Main.unity`.
   If the dialog shows a ⚠, tick **OpenXR** and **Meta Quest Support** by hand under XR Plug-in Management → Android.
6. Press **Play** to try it in the Editor: right-drag to look around, click to use the menu.
7. **Soul Craft → 3. Build APK**, then install `Builds/SoulCraft.apk` with SideQuest or `adb install -r Builds/SoulCraft.apk` (headset in Developer Mode).

The whole scene is built from code, so the only scene object is `Soul Craft` with `SoulCraftApp`.

## What's in it

| Area | What it does |
|---|---|
| **Living background** | A small blocky world rendered onto a big curved screen behind the menu (a screen keeps the camera moves comfortable in VR). Before sign-in, *the Wanderer* stands there breathing in daylight. On sign-in the sky turns to night (sunset, stars, moon, soul-fire lanterns), he looks to his left, and the shot slides over to **your avatar**: black hooded cloak with soul trim, a scythe in one hand and a severed head in the other, slowly dripping blood into a pool. Your real Minecraft skin is loaded onto the avatar. |
| **Home** | Play (big PLAY button, version picker 1.8 → 26.x, loader picker, memory/render distance), Instances (create/select/delete), News |
| **Mods** | Installed (on/off, remove), Browse (Modrinth search + install with dependencies), Import (your own `.jar`s from a folder or a download link). **Sodium + Fabric API are installed automatically** on Fabric/Quilt instances whenever a build exists for that version. |
| **Party** | Party (4 slots, start/leave/kick), Friends (add by Java username, checked against Mojang), Invites. When a friend joins they **load in next to your avatar with a soul burst, look frightened, then turn serious**. |
| **Shop** | Coming soon |
| **Settings** | Appearance (8 themes + **custom colours**, animation speed, reduce motion, blood on/off, background on/off), VR & Comfort, Performance (**72/90/120 Hz**, render scale, foveation, background quality, FPS counter), Game, Account |
| **About** | Soul Craft, **Notebook** (inspired by QuestCraft / not affiliated with Mojang), Legal |
| **Top right** | **Credits (coming soon)** and the account button |

## What's real, and what still needs work

**Working code (not tested on a headset yet):**
- Microsoft → Xbox Live → Minecraft sign-in using a *device code* (you type a short code at microsoft.com/link on your phone).
- Version list from Mojang's manifest, filtered to 1.8–26.x, cached for offline use.
- Downloading and SHA-1 checking the client, libraries and assets from Mojang, plus installing Fabric and Quilt from their meta servers.
- Modrinth search/install, automatic Sodium + Fabric API, import folder, links.

**You need to supply:**
1. **Azure app id.** Register an app in Microsoft Entra (personal Microsoft accounts, public client, device code flow allowed). Put its id in `Scripts/Services/AccountService.cs → AuthConfig.ClientId`. New apps also need **Mojang's approval** to use the Minecraft login API (they have an application form). Until then a **demo account** lets you try everything except downloading the game.
2. **The game runtime.** Running Java Edition on a Quest needs an Android JVM, an OpenGL → GLES translation layer, and a VR mod for every supported version. This is the hard part QuestCraft solved, and it's why it's stuck on certain versions. It plugs in through `IGameRuntime` (`Scripts/Services/GameRuntime.cs`). Until one exists, PLAY downloads and verifies everything, then tells you the runtime isn't included.
3. **Online parties.** `IPartyService` is the contract. `LocalPartyService` simulates friends accepting invites so the whole flow can be built and tested now. Real parties need a backend (for example Unity Gaming Services Lobby + Friends).
4. **Forge / NeoForge installs.** These need Java to run their installers, so they're left for the game runtime.

## Characters and content

The default characters are **original**. The Wanderer, the avatar's default skin, the cloak, the scythe and the severed "merchant" head are all generated in code. **No Mojang artwork, characters or textures ship with the app**, which keeps it clear of Mojang's brand rules and makes store review easier. A signed-in player's avatar uses their own skin from Mojang's skin service, like other launchers do.

The blood effect can be switched off in Settings → Appearance. Expect it to affect store age ratings.

## Store notes

Meta's store may not accept an app that downloads and runs Java Edition. QuestCraft is distributed through SideQuest, so plan on SideQuest first.

## Project layout

```
Assets/SoulCraft/
  Editor/SoulCraftSetup.cs        menu: install XR, configure Quest, build APK
  Resources/Shaders/              Voxel (lit, day/night), Sky, Unlit, UnlitAlpha, Additive
  Scripts/Core/                   app bootstrap, save data, themes, tweens, JSON, materials
  Scripts/VR/                     XR rig, laser input module, refresh rate / foveation
  Scripts/Avatar/                 skin-mapped block characters, animation, cloak/scythe/head/blood
  Scripts/Backdrop/               living background world, day→night, camera slide, party spawns
  Scripts/UI/                     UI kit, launcher shell, pages, dialogs, VR keyboard, flows
  Scripts/Services/               auth, skins, versions, installer, mods, party, runtime interface
```

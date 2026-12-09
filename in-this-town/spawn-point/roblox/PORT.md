# Spawn Point: Roblox Studio port (Rojo project)

A playable/recordable Roblox version of the "In This Town: Spawn Point" short (story: ../../../.. see /tmp/claude-0/s/771300714328/scratchpad/town4/pitches/pitch3.md
and the video contract /tmp/claude-0/s/771300714328/scratchpad/town4/CONTRACT.md). The user can `rojo serve` this into Studio on their own machine
(no Studio is available in this cloud container, so nothing can be playtested here: write carefully, lint with the DevKit tools, and be honest).

Goal: in Studio, pressing Play builds the town, and a "Cutscene" mode replays the 13-shot short with the camera, NPC rigs, captions and respawn FX,
so the user can screen-record it or remix it. Free play also works: players respawn on a SpawnLocation; a "Mom" admin command moves the spawn point.

## Ownership (one agent per area; never edit another area's files)
| area | owner | paths |
|---|---|---|
| project + core gameplay | luau-engineer | `default.project.json`, `src/shared/Config.luau`, `src/shared/Remotes.luau`, `src/server/Respawn/*`, `src/server/Npc/*`, `README.md` |
| map | map-builder | `src/server/Map/*` (a MapBuilder module that procedurally builds the 6 locations from Parts at the same set-local coordinates as CONTRACT.md §4, each location a Model under workspace.Town.<SetName>, origins from Config.SetOrigins) |
| cutscene + animation | animation-engineer | `src/client/Cutscene/*`, `src/shared/Shots/*` (one ModuleScript per shot S1..S13 with timings from vo.json), `src/shared/Rigs/*` (R6 NPC rig builder + procedural pose helpers matching the video characters) |
| UI | ui-designer | `src/client/UI/*`, `src/shared/Script.luau` (VO lines + one-word caption timing, generated from vo.json) |

## Shared contract
- Rojo layout: `src/shared` → ReplicatedStorage.Shared, `src/server` → ServerScriptService.Server, `src/client` → StarterPlayer.StarterPlayerScripts.Client.
- `Config.luau` (luau-engineer owns, others read): `SetOrigins = {square=Vector3, street=..., shopExt=..., shopInt=..., living=..., bedroom=...}` (spread 600 studs apart on X),
  `Colors` (palette matching the video), `Timeline = {{id="S1", start=0, finish=6.9, set="square"}, ...}` (from CONTRACT §6).
- `Remotes.luau`: creates/returns RemoteEvents in ReplicatedStorage.Remotes: `PlayCutscene` (server→client: startTime), `RespawnFx` (server→all: position, colors), `MoveSpawn` (client→server request, server validates the sender is in `Config.Admins` or is the place owner).
- Map API: `MapBuilder.Build(): {[setName]: Model}`; each set Model has Attachments or Parts named after the CONTRACT anchors (e.g. `Anchor_pad`), and the spawn pads are real `SpawnLocation`s (square pad enabled; bedroom pad disabled until moved).
- Rig API (animation-engineer): `Rigs.Create(charId) -> Model` for dex/mom/gramps/gary/driver/crowd1..6 (R6, Humanoid, colours from Config), `Rigs.Pose(model, poseName, alpha)`.
- Respawn FX: `src/shared/RespawnFx.luau` owned by luau-engineer: `RespawnFx.Burst(position, colors)`, `RespawnFx.Appear(position)` (client-side parts + ParticleEmitters + tweens, cleaned up with Debris).
- Captions: `UI.Captions.Show(word, speakerId)`; Cutscene drives it from Script.luau.
- Strict typing where it helps (`--!strict` on modules), no deprecated APIs (use task.wait, task.spawn), no free models, no copyrighted assets or sounds (use only built-in materials; sounds are left as TODO asset ids with comments).
- Lint your files with the roblox-devkit MCP tools (luau_lint, naming_convention_check; project_validate at the end) and report results honestly.

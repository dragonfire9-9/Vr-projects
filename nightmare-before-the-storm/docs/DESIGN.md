# The Nightmare Before the Storm — Design & Implementation Plan

## 1. Technical audit (Phase 1)

| Item | Finding / Decision |
|---|---|
| Existing project | Repository contained only a README. No prior code to preserve. |
| Minecraft | **1.21.1** |
| Loader | **NeoForge 21.1.268**, built with ModDevGradle 2.0.x |
| Java | **21** (installed toolchain) |
| Build | Gradle 8.14.3 wrapper |
| External libraries | **None.** GeckoLib and similar were rejected to keep the mod self-contained; the mod ships its own skeletal animation framework. |
| Mixins | NeoForge's bundled Mixin is used for the camera (cinematics) and the player model (micro-animations). |
| Rendering | Vanilla `PostChain` post-processing (GLSL 150), custom `DimensionSpecialEffects` sky, NeoForge fog events, emissive render types. No Iris/Oculus dependency; every effect has a config toggle and a "fallback" path. |
| Assets | Generated deterministically by `tools/assetgen` (Python + PIL + numpy + ffmpeg/libvorbis). Generated output is committed so the mod builds without Python. |

## 2. Story

### The cast
* **The Player — "the Witness".** Never speaks. The only one the dimension refuses to kill.
* **Mara Vance** — the leader. Practical, sceptical, protective. She found the mansion on an old survey map she claims she had never seen before, yet she knew the way. *Arc:* denial → acceptance → sacrifice.
* **Theo Hart** — the joker. Records everything on a battered tape recorder ("for the documentary"). Jokes because he is terrified. *Arc:* humour as armour → one genuinely brave act.
* **Iris Lowe** — the quiet artist. She recognises the paintings in the mansion: she has painted them herself, in dreams. *Arc:* silence → understanding → choosing to finish the picture.

### The Ashgrave mystery
Ashgrave Manor was built in 1871 by Lord Edmund Ashgrave above a "thin place". Edmund opened the way to the **Otherworld**, a dimension that is less a place than a memory being eaten by **the Storm**. The Storm cannot exist unless someone remembers it; it keeps one guest alive each time — **the Witness** — and consumes everyone else.

* **The Widow** is Eleanor Ashgrave, who followed Edmund through and has been setting the table for guests ever since. She *collects voices*.
* **The Hollow King** is Aurel, the Otherworld's last ruler, who made a pact with the Storm and kept his crown by giving it his people. He *collects faces* — every corrupted villager is one of his subjects.
* **The Stormbringer** is the Storm itself, wearing the shape of whoever it consumed last. It *collects the ending*.

Each paintings in the mansion shows four figures; the fourth face is always smeared. As the campaign progresses the smear clears — it is the player.

### Chapters
| # | Chapter | Region | Friend beat | Boss |
|---|---|---|---|---|
| 0 | **The House on the Hill** | Overworld — Ashgrave Manor | Group explores; Iris reacts to the paintings; Theo records; Mara finds the sealed basement key. The Rift opens and takes the friends; the player follows. | — |
| 1 | **The Forgotten Forest** | Forgotten Forest | Regroup at a camp. The **Watcher** stalks. The group finds the **Mirror Manor** — Ashgrave Manor, but wrong. | **The Widow** (Mirror Manor's underground cathedral). **Theo** is taken by the Widow mid-fight; afterwards only his recorder remains, still running. His tapes become audio logs. |
| 2 | **The Drowned Village** → **The Hollow Cathedral** | Drowned Village, Hollow Cathedral | Iris begins hearing the King. The village's records reveal Aurel's pact. | **The Hollow King**. **Iris** finishes the King's portrait in the stained glass to break his seal; when he falls the window holds her. |
| 3 | **The Crimson Expanse** → **The Eye of the Storm** | Crimson Expanse, Eye of the Storm | Mara finally admits she dreamed of this place for years. | **The Stormbringer**. In the final phase **Mara** holds the Storm's heart open so the player can strike. |
| E | **After the Storm** | Overworld | The player wakes on the lawn of Ashgrave Manor at dawn. Storm clouds on the horizon. The painting in the hall now shows three friends — and one clear face. | — |

Delivery: cinematic camera sequences, subtitle dialogue, collectible **Manuscripts** (readable documents), **Theo's Tapes** (audio recordings with subtitles), **Sealed Memories** (consumable flashbacks), and environmental scenes built into the structures.

## 3. Systems architecture (package `com.nightmarestorm`)

| Package | Responsibility |
|---|---|
| `core` | Mod entry, registries (`ModBlocks`, `ModItems`, `ModEntities`, `ModSounds`, `ModParticles`, `ModEffects`, `ModAttachments`, `ModWorldgen`…), common utilities (`Easing`, `Rng`). |
| `config` | `ClientConfig` (visual quality, particle budget, post effects, camera shake, flashing reduction, subtitles, text speed) and `ServerConfig` (difficulty scaling, injury toggles, limb-separation effect, horror event frequency). |
| `network` | Typed payloads (`CinematicPayload`, `DialoguePayload`, `HorrorEventPayload`, `ScreenFxPayload`, `CampaignSyncPayload`, `InjurySyncPayload`, `DocumentPayload`). |
| `animation` | Data-driven skeletal models (`SkeletonModel` loaded from JSON), keyframe clips with easing curves, `AnimationController` with layered cross-fading and procedural layers. |
| `entity` / `ai` | Creatures and their state-machine AI (`HorrorBrain`: Dormant, Wandering, Observing, Investigating, Stalking, Hunting, Attacking, Retreating, Searching, Vanishing). Memory of the last player encounter, sound investigation (`NoiseEvents`), light sensitivity, territories. |
| `boss` | `BossPhaseMachine`, the three bosses, their arenas and attack telegraphs. |
| `injury` | Bleeding, Fracture, Hex (curse), Distortion and Spectral Severance; treatment logic; sync. |
| `item` | Survival gear, weapons, artifacts, documents, tapes. |
| `block` | Mansion decor, otherworld blocks, Rift Portal, ritual candles, Vigil Lanterns (checkpoints), arena mechanics blocks. |
| `world` | Dimension keys, `RegionBiomeSource` (deterministic campaign geography), `BlueprintStructure` (code-built structures, clipped per chunk), fixed + spread placements. |
| `story` | `CampaignData` (SavedData), chapter state machine, cinematic scripts, dialogue scripts, friend NPC directors. |
| `events` | `HorrorDirector` — dread meter per player, weighted context-sensitive events with cooldowns. |
| `client.render` | Entity renderers, post-processing manager, sky renderer, fog. |
| `client.particle` | Particle library + `AtmosphereDirector` (wind, region particles, distance budget). |
| `client.audio` | `AmbienceDirector` (non-repeating ambient scheduling, silences), `MusicDirector` (intensity-layered music). |
| `client.ui` | Dialogue/subtitle overlay, cinematic letterbox, boss bars, injury HUD, document reader, title-screen dressing, loading overlay. |
| `mixin` | Camera override, player model micro-animation hook. |
| `gametest` | Automated GameTests run by `runGameTestServer`. |

## 4. Known limitations (documented, not silently dropped)
* **Shaders:** "Volumetric" fog is approximated with layered distance fog, height-tinted colour and mist-bank particles; true ray-marched volumetrics would require Iris/Oculus or a core-shader replacement that breaks other mods. Bloom is approximated by a bright-pass + blur post shader.
* **Limb separation** is rendered as a *spectral* (translucent, glowing) limb drifting from the body — never gore — and can be disabled in config.
* **Voice acting:** dialogue is delivered as subtitles with synthesised vocal "murmur" cues; no recorded voice lines.
* **Textures, models and sounds are procedurally authored** by the asset pipeline rather than hand-painted; the pipeline is deterministic and editable.

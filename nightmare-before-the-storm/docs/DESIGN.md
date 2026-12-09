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
| `mixin` | Camera override, player model micro-animation hook, dynamic light (chunk meshing + entity light), lightmap grading, first-person view model. |
| `gametest` | Automated GameTests (`MechanicsTests`) run by `./gradlew runGameTestServer` in its own `run-gametest/` directory. |

## 3b. Expansion systems

### Multiplayer lobby (`lobby-server/`, `client.lobby`, `client.ui`)
* **Entry:** a corrupted "MULTIPLAYER" button in the title screen's bottom-left (toggle `glitchMultiplayerButton`). Clicking it tears the screen like paper into the lobby browser (`TearTransitionScreen`).
* **Service:** `lobby-server` is a standalone Java 21 program with no dependencies (`./gradlew lobbyJar` / `runLobby`; `lobbyTest` runs 26 end-to-end checks). It handles discovery, join codes, invites, host permissions (kick, private, max players) and reconnection. Its relay pipes joiners to the host's own integrated server through the host's outbound connection, so no port forwarding is needed. **The service never simulates the game**; gameplay is the host's Minecraft server.
* **Synchronized events** (cinematics, lives, chases, boss state, Mimic calls) are all server-authoritative payloads sent to every affected player.

### Lives (`story.Lives`, `client.gui.NightmareDeathScreen`, `GameOverScreen`, `Candles`)
The party shares three lives, shown as candles in the top-left that gutter and go out. A death plays a falling, rolling death screen. The last death brings GAME OVER for everyone, with options to begin again (the whole campaign restarts on the manor lawn), spectate ("Watch the Dark") or quit.

### Campaign completed (`client.gui.CompletionScreen`)
After the credits, "CAMPAIGN COMPLETED" appears and cracks line by line with glitching audio. It then shatters: the captured frame falls away as textured shards. Darkness and a final toll follow. Any key hurries it. It always returns cleanly to the title screen, saving a local world first.

### Mimics (`entity.creature.Mimic`, `events.MimicDirector`, `client.render.entity.MimicRenderer`)
* **Appearance:** in the Otherworld, from the Forest onward, a player who has strayed more than 20 blocks from everyone may be visited by a Mimic.
* **Disguise:** it wears a teammate's skin, name and held item, or a missing friend's. It **never** wears its victim and never changes disguise once chosen.
* **Stages:** Spawn, Observation, Imitation (mirrors the worn player's sneaking, sprinting and swings), Luring (beckons toward darkness and calls out), Pursuit, Consumption (a fade to black, never graphic; two hits break free) and Despawn.
* **Personalities** (shy, bold, patient, cruel) change its pacing.
* **Lifetime:** every Mimic dissolves 30 s after it appeared (`lifetimeSeconds`). Nothing resets the count, including target changes.
* **Tells:** no shadow, the held item in the wrong hand, a letter slipping in the name tag, an over-turned head, footsteps that don't match, and brief glimpses of the true form (always during a lightning flash). The imitated player always sees its true form.
* **Privacy:** the disguise uses only what the game client already has (the in-game name and skin of a player already in the session). No account data is read, stored or sent.
* **Voice:** calls use a *synthetic*, wordless formant voice with captions, generated from two numbers (pitch, breathiness). A player is imitated this way only if they turned on `allowSyntheticVoiceImitation` on their own client (off by default). The server may also switch it off for everyone (`syntheticVoices`). Without consent a Mimic only beckons silently. No microphone audio is ever used for imitation.

### Proximity voice chat (`client.voice`, `events.VoiceRelay`)
* **Opt-in:** voice chat is off by default (`proximityVoice`). With push-to-talk (V, rebindable) the microphone is opened only while the key is held; voice activation is available with a dB threshold.
* **Transport:** each 40 ms of 16 kHz audio is compressed to 323 bytes (IMA ADPCM) and sent through the game server. The server only forwards it to players in the same dimension within `maxRange`. Players who are out of lives are heard only by each other. A per-player rate limit drops floods. Nothing is decoded, recorded or kept, and Mimics cannot read it.
* **Playback:** a 3D stream at the speaker's mouth in the vanilla Voice/Speech volume category. It fades over the listener's `voiceRange` and is low-passed and quieter behind walls. The top-right list shows who is talking, greyed when they are muffled.

### Lighting (`client.light`, `core.LightSources`, `events.LightReactions`)
* **Dynamic lights:** held lanterns, torches, candles and any other glowing block, burning creatures, dropped light items and Lumen bolts light the blocks and entities around them as they move. Only chunk sections a light moved through are re-meshed. Light count follows the quality preset; the update interval is configurable.
* **Light mood:** the lightmap is graded per place (manor by day, blue moonlight by night, one colour per Otherworld region), per nearby boss (deeper with each phase), by chase intensity, and by named cinematic cues (`dark`, `candle`, `blood`, `storm`, `cold`, `dawn`). Live modulators ride on top: candle flicker with gutters, slow pulses, and lightning flashes that light the ground and the fog (capped by `reduceFlashing`).
* **Creatures react:** light-fearing creatures back away from any strong light a player carries and recoil from nearby lightning. Carried light also makes players easier to spot.

### Chases (`story.Chase`, `client.ChaseClient`)
On the last stretch to the cathedral, the drowned village's hollowed folk are loosed behind the party. Progress is the share of the distance to the doors covered by the furthest runner. **At 95% the chase hands off to the `sanctuary` cinematic:** the runners are inside the doors and the pack stands frozen on the steps. Pursuers are rubber-banded (they surge when far behind and ease off when on someone's heels). A party wipe makes the chase retryable. On the client it brings red throbbing light, the tension score, a quickening heartbeat, a breathing field of view and a heavier vignette. `/nightmare chase <id>|stop` drives it by hand.

### First-person view model (`client.anim.ViewModel`)
* **Hands:** breathing, a walk and run figure-eight (harder in a chase), look inertia with overshoot, a landing dip, crouch steadying, shaking under terror or low health, and a fractured arm held low.
* **Items:** a raised lantern is held up, and lanterns swing from the hand as a pendulum.
* Springs run at tick rate and are interpolated per frame. Toggle with `viewModelMotion`.

## 4. Known limitations (documented, not silently dropped)
* **Shaders:** "Volumetric" fog is approximated with layered distance fog, height-tinted colour and mist-bank particles; true ray-marched volumetrics would require Iris/Oculus or a core-shader replacement that breaks other mods. Bloom is approximated by a bright-pass + blur post shader.
* **Limb separation** is rendered as a *spectral* (translucent, glowing) limb drifting from the body — never gore — and can be disabled in config.
* **Voice acting:** dialogue is delivered as subtitles with synthesised vocal "murmur" cues; no recorded voice lines.
* **Textures, models and sounds are procedurally authored** by the asset pipeline rather than hand-painted; the pipeline is deterministic and editable.
* **Audio was never heard in testing.** The headless test machine has no sound device (OpenAL fails to open), so every sound event is registered and fires, but mix, volume and timing are unverified by ear.
* **Fog and darkness are tuned on one setup** (render distance 6, default gamma). The Drowned Village sea fog in particular is very heavy; `fogDistance` in the client config scales it.
* **Multiplayer was tested with two clients on one machine** (a dedicated server plus two local clients) and the lobby service on localhost. Real-internet latency, NAT variety and large parties have not been exercised.
* **Lobby names are not authenticated by the lobby service.** It trusts the name a client reports. The Minecraft server's own authentication (online mode) still applies when joining.
* **Voice chat was never heard.** The test machine has no microphone or sound device. Capture was exercised with a WAV file in place of the microphone (`-PvoiceTestInput=…`); transport, range, wall muffling and the HUD were verified on screen. Latency, echo and loudness are untuned. There is no echo cancellation or noise suppression, so headphones are recommended.
* **The synthetic Mimic voice is wordless formant babble with captions**, not speech synthesis. This is by design, so that no one's voice can be reproduced.
* **Mimics are brief.** With the 30 s lifetime every stage is short; a Mimic that hasn't caught anyone by then simply dissolves.
* **Dynamic light is a block-light overlay**, not per-pixel lighting. It re-meshes nearby chunk sections as lights move, which costs CPU with many moving lights; the quality preset caps them (4 to 40), and `dynamicLights` and `dynamicLightInterval` tune it. It is visual only: the server's light level (used by spawning) is unchanged. Light-fearing AI works from the same rules, server-side.
* **Light grading changes the lightmap** and may stack oddly with shader packs; `lightGrading` turns it off.
* **Chase pursuers path over generated terrain.** Rubber-banding re-places a pursuer that loses the trail, so a stuck one reappears behind the party rather than ending the chase.
* **A world restarted mid-chase** forgets the chase (it is not saved), and the run can trigger again.
* **Arena entrances have a one-block step.** The Eye of the Storm's floor sits a block above the surrounding ground; players jump in at the gate.

## 5. Verification

### Automated (`./gradlew runGameTestServer`): 12/12 passing
| Test | What it proves |
|---|---|
| `deathsSpendSharedLives` | Survival deaths spend the party's shared lives, and the last one is GAME OVER. |
| `mimicLeavesOnSchedule` | A Mimic dissolves on schedule even when its victim changes halfway; its birth time is never reset. |
| `mimicNeverWearsItsVictim` | A Mimic can't wear its victim, can't change disguise once chosen, and can't target the player it wears. |
| `mimicVoiceNeedsConsent` | No voice is imitated without opt-in; opting out or sending garbage values leaves none. |
| `voiceStaysInEarshot` | Voice reaches only nearby players in the same level, a flood is throttled while real-time speech passes, and the codec round-trips. |
| `chaseHandsOffAtNinetyFive` | A chase spawns its pack, refuses a second chase, and hands off at 95%: it ends, freezes the pack and records the run. |
| `oathBrazierSnuffsAndBurns` | Using a lit Oath Brazier puts it out and costs the user health. |
| `stormSpireChargeExpires` | A charged storm spire stays charged for its window, then goes dark by itself. |
| `bleedingHalvesHealing` | The Bleeding effect halves incoming healing. |
| `cinematicProtectsPlayer` | Players can't be hurt during a cinematic, and can be again afterwards. |
| `storyItemsAreKept` | Story items survive death; food and medical supplies don't. |
| `decaySparesFunctionalBlocks` | Blueprint weathering never eats ladders, chests or vigil lanterns. |

### Manual playthrough (real client, real mouse and keyboard input)
The whole campaign was played from a fresh world to the credits: prologue and lantern hand-off; study chest, key and journal; rift cinematic and portal; Forgotten Forest; the Widow (candelabra wards, phase transitions, death cinematic); Drowned Village; the Hollow King (brazier burns, relighting, Iris's window); Vigil Lantern checkpoints; the observatory climb and Fragment of Wrath; forging the Storm Sigil; unsealing the Eye; the Stormbringer (luring lightning onto spires to break the ward); the ending, epilogue and credits.
Boss kills in that run used console damage to save time; the mechanics that gate damage (wards, spires, braziers) were exercised by hand.

### Expansion, checked in the running game (screenshots)
* **Lives:** the candles HUD, the falling death screen, the last flame, GAME OVER with spectating, and a campaign restart to the lawn with the intro, synchronized to a second client.
* **Completion:** the cracking and shattering sequence, and the return to the title screen without a crash.
* **Mimic:**
  * seen by Witness: wearing Wren's skin and name, holding the lantern in the wrong hand, beckoning with captioned calls ("Wren: Over here…");
  * seen by Wren: its true form;
  * it pursued and consumed a player, and dissolved at exactly 30 s.
* **Voice:** Wren's client streamed the test WAV; Witness's HUD showed Wren talking with a live meter, greyed it behind a stone wall, and dropped it beyond range.
* **Lighting:**
  * a torch in hand lit a dark wall that was otherwise lit only by blue moonlight;
  * the intro played in the storm mood, with strikes lighting the manor front;
  * a summoned lightning bolt brightened the scene.
* **Chase:** it triggered on the approach to the cathedral under red, pulsing light as the pack closed in. It handed off at 96% to the sanctuary scene, with the pack frozen on the steps, both captions and the lightning cue, and returned control afterwards.
* **View model:** the hand sat differently idle, mid-sprint and after a fast turn, where the lantern visibly lagged and swung.

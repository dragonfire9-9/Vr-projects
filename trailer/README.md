# VR Projects trailer (sources)

56-second 1080p trailer built in code. Scenes are drawn on a canvas in `trailer.html` and captured frame by frame with Playwright (`render.js`). The SoulCraft footage is a live recording of `soulcraft-launcher/index.html` (`cap2.js`). The music is synthesized from scratch in `music.py`; thunder and rain come from Lumina's own generated sounds.

Frames expect `fr/sc`, `fr/t1..t3` (footage frames) and `src/` (logos, Lumina sounds) next to `trailer.html`.

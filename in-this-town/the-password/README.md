# In This Town: The Password

Episode 4. Same family, same town, new rule: every family has a password, and if someone knocks after midnight you ask for it.

Pipeline (same as The Count):
1. `vo4.py` (run next to `kokoro-v1.0.onnx` and `voices-v1.0.bin`) records the cast into `v4/`; the takes used are in `vo/` and timings in `vo4.json`.
2. `cues4.py` turns the line timings into shared event times (`cues4.json`) for picture and sound.
3. `index.html` is the three.js scene. `node render.js all 0/4` (and 1/4, 2/4, 3/4 in parallel) writes 720x1280 frames at 60 fps; `RANGES=a-b node render.js all 0/1` re-renders a time range; `node render.js 12.5,30` writes preview stills. Needs `three` in `node_modules` and Playwright.
4. `audio4.py` builds the mix: dialogue, story effects and an original synthesized music-box score only.
5. Encode: frames scaled to 1080x1920, H.264 2-pass 9 Mb/s + AAC (`../in_this_town_the_password.mp4`).

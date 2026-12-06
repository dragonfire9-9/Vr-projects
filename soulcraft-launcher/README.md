# Soul Craft Launcher (UI prototype)

A VR launcher concept for Minecraft: Java Edition, aiming to support versions 1.8.x through 26.x on standalone headsets.

This folder holds the **launcher layout prototype** (`index.html`). Open it in any browser, including the Quest browser.

- **Play**: selected instance, PLAY button (simulated download/launch), version picker, mod loader, RAM / render distance / graphics preset
- **Instances**: separate setups, each with its own version and loader; create new ones
- **Mods**: sample mod list per instance (placeholder data)
- **Settings**: VR comfort and display options
- **Notebook** (brown tab on the right edge): about page, credit to QuestCraft as inspiration, and the not-affiliated-with-Mojang notice

The version list loads live from Mojang's public version manifest, with a built-in list as a fallback when offline. Settings and instances are saved in the browser's localStorage.

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.

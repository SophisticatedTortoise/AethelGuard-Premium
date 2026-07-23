## AethelGuard Premium v0.2.8.1-runic

Small console-quality patch for the new Premium GUI config growth. This release keeps the useful “missing settings were added” notice, but stops long key lists from flooding the console unless the admin explicitly enables details. 🧹

### ✨ What changed

- Added a global console logging toggle for missing setting additions.
- Added a separate detail toggle for missing setting addition key lists.
- Applied the same behavior to `config.yml`, `gui.yml`, and `sounds.yml` missing-setting logs.
- Added localized console messages for concise and detailed missing-setting addition output.
- Kept layout-correction logging separate, so the existing layout correction keys still do exactly what they did before.

### 🔧 Technical details

- New `config.yml` keys:
  - `console-logging.log-missing-setting-additions`
  - `console-logging.log-missing-setting-addition-details`
- Default behavior:
  - addition logging is enabled;
  - detailed key lists are disabled.
- With defaults, a large GUI migration now logs a short count-based message instead of printing every added path.

### ✅ Stability note

This version has passed code review/build checks. It is a low-risk logging/config patch on top of `v0.2.8-runic`. Latest stable remains `v0.2-aegis` until you confirm the runic update in-game.

### 📦 Assets

- `AethelGuard-v0.2.8.1-runic.jar`
- `AethelGuard-v0.2.8.1-runic-changelog.md`

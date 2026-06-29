## AethelGuard Premium v0.2.2.1-runic

This bugfix patch gives GUI fonts their own clean home. PIN keypad textures now live in `fonts.yml`, Player Search keyboard letters can use built-in head fonts, and server owners can import their own font packs without touching the jar. 🎨

## ✨ What changed

- Added a dedicated `fonts.yml` file for Premium GUI font selections.
- Moved PIN GUI digit/action/secret head textures into the new font config flow.
- Added Player Search keyboard font selection with built-in `netherite`, `pumpkin`, `quartz`, `gilded-blackstone`, `gui`, `monitor`, and `rainbow` font packs.
- Added `font-template.yml` so admins can paste custom head base64 values into a safe template.
- Added `custom-fonts/` import support through `/ag reload fonts`.
- Added dynamic available-font lists so imported/deleted custom fonts are reflected after reload.

## 🛠️ Technical details

- `pin.active-font` and `search.active-font` are now the main font selectors.
- Existing `pin-gui.theme` remains as a legacy fallback for old configs and preview compatibility.
- Missing search characters safely fall back to the configured keyboard material instead of breaking the GUI.
- Custom search fonts may be partial; custom PIN fonts require complete digit/action/secret data before import.
- The template resets after a successful import, while custom font files stay editable/deletable under `custom-fonts/`.
- Added `/ag reload fonts` with tab completion and EN/TR admin messages.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.2.1-runic.jar`
- `AethelGuard-v0.2.2.1-runic-changelog.md`

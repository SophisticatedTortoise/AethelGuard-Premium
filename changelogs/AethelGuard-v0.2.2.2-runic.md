## AethelGuard Premium v0.2.2.2-runic

This bugfix patch cleans up the new font system so server owners see one simple public file while AethelGuard keeps its bundled fonts protected inside the jar. 🧼

## ✨ What changed

- Removed bundled font base64 values from the public `fonts.yml` file.
- Moved built-in font texture data into an internal read-only `builtin-fonts.yml` resource.
- Merged the old separate `font-template.yml` flow into `fonts.yml` under `custom-template`.
- Kept custom font importing through `/ag reload fonts`.
- After a successful custom import, `custom-template` is reset inside the same `fonts.yml` file.

## 🛠️ Technical details

- `fonts.yml` is now the only public font management file.
- Built-in font names are still selectable through `pin.active-font` and `search.active-font`.
- Built-in font textures can no longer be edited from the public config.
- Existing oversized `fonts.yml` files are layout-synced back to the clean public format on reload.
- `font-template.yml` is no longer generated or packaged.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.2.2-runic.jar`
- `AethelGuard-v0.2.2.2-runic-changelog.md`

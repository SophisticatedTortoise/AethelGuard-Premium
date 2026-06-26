# AethelGuard Premium v0.2.1.2-runic — Premium GUI Layout Standard Polish

This Premium Runic update focuses on making the current GUI experience feel cleaner, calmer, and more consistent. It introduces the shared bottom-control-row layout rule and applies it to the existing Account Security and Admin Control Center screens. ✨

## ✨ What changed

- Added the Premium GUI layout standard to the written project rules.
- Expanded the Admin Control Center to a 6x9 layout so Refresh and Close sit on the bottom row.
- Reworked Account Security sub-GUIs to use a 5x9 layout where needed.
- Added a full filler breathing row between content and navigation controls.
- Rebalanced Password Management into a cleaner, more symmetric layout.
- Added Refresh and Close controls to Account Info.
- Added Refresh and Close controls to Auth Mode.

## 🛠️ Technical details

- Moved sub-GUI navigation controls to a shared bottom row pattern: Back, Refresh when useful, and Close.
- Expanded Recovery Method and Recovery Confirmation away from 3x3 Dropper layouts so they can follow the same navigation rule.
- Added refresh-feedback child defaults for:
  - `auth-mode`
  - `account-info`
  - `password-management`
- Added the shared release/changelog Markdown rule file for future Free and Premium releases.
- Switched future package-build changelog archives to Markdown format.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.1.2-runic.jar`
- `AethelGuard-v0.2.1.2-runic-changelog.md`

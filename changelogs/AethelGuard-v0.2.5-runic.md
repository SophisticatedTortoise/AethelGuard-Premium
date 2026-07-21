## AethelGuard Premium v0.2.5-runic

This update adds the first credential action panel for selected players, letting staff manage password and PIN recovery from the GUI without exposing secrets in public chat. 🔐

## ✨ What changed

- Added a new Credential Actions GUI for the selected player flow.
- Staff can now create or change a target player's password through protected chat input.
- Staff can now set a target player's PIN through protected chat input.
- Staff can now reset a target player's PIN after a confirmation step.
- The Admin Control Center credential shortcut now opens the player selection flow instead of showing a future-version notice.

## 🛠️ Technical details

- Reused the existing password policy, PIN policy, BCrypt hashing and Local/MySQL account update paths.
- Protected credential input is intercepted by the chat input manager, so secrets are not broadcast to public chat.
- Password and PIN values are never shown in the confirmation GUI.
- PIN reset is blocked when the target is in PIN mode and has no usable password, preventing accidental account lockout.
- Added safe GUI material customization keys for the credential panel and confirmation buttons.
- Added matching English and Turkish message keys for every new credential status, prompt, warning and result message.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.5-runic.jar`
- `AethelGuard-v0.2.5-runic-changelog.md`

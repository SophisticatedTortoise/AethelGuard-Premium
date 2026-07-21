## AethelGuard Premium v0.2.3-runic

This update adds the first read-only player security profile panel inside Player Search, so staff can inspect a target account before the later action buttons arrive. 🔎

## ✨ What changed

- Added a new Player Auth Status View for the selected player flow.
- Staff can now review login state, password/auth mode, PIN, 2FA, recovery, session and activity details from a GUI.
- The Auth Status button in the selected-player screen is now active instead of marked as a future feature.
- The Player Security Profile shortcut in the Admin Control Center now opens the player selection flow instead of showing an outdated coming-soon notice.

## 🛠️ Technical details

- Reused the existing account status snapshot provider for Local and MySQL-backed accounts.
- Added dedicated GUI material keys for the Auth Status View sections in `gui.yml`.
- Added matching English and Turkish message keys for every new status line.
- Kept the view read-only; session actions, credential resets, security resets and unregister controls stay reserved for later `v0.2.x-runic` updates.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.3-runic.jar`
- `AethelGuard-v0.2.3-runic-changelog.md`

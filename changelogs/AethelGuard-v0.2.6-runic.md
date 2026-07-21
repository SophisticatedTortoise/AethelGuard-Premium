## AethelGuard Premium v0.2.6-runic

This update adds the selected-player security reset panel, giving staff a focused GUI for resetting 2FA and security question data without touching password or PIN credentials. 🛡️

## ✨ What changed

- Added a new Security Actions GUI for the selected player flow.
- Staff can now review 2FA, recovery and security question status in one panel.
- Staff can now reset a target player's 2FA setup after confirmation.
- Staff can now reset a target player's security question after confirmation.
- The selected-player Security Reset button is now active instead of marked as a future feature.

## 🛠️ Technical details

- Added shared reset helpers for Local and MySQL account storage.
- Reset 2FA clears the stored authenticator secret and pending 2FA setup/login state.
- Reset Security Question clears the stored question id, text and answer hash.
- Backup code regeneration is intentionally left as a future safe-flow item because code delivery needs a separate UX decision.
- Added safe GUI material customization keys for the security panel and confirmation buttons.
- Added matching English and Turkish message keys for every new security status, warning and result message.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.6-runic.jar`
- `AethelGuard-v0.2.6-runic-changelog.md`

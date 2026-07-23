## AethelGuard Premium v0.2.8-runic

This Premium update turns Player Search into a better investigation tool. Staff can now open an IP & Linked Accounts view for a selected player, review account relationships safely, and jump between related accounts without running risky actions. 🔎

### ✨ What changed

- Added an `IP & Linked Accounts` screen to the Player Search selected-player flow.
- Added a read-only IP overview with the target's last known IP, account source, registration state and online state.
- Added a linked-account summary showing how many accounts share the same stored IP signal.
- Added registration-limit and suspicious-IP threshold hints so staff can understand the signal at a glance.
- Added a linked-account list screen with player heads and account details.
- Added click-to-select navigation from linked-account list entries back into the Selected Player flow.
- Added configurable GUI materials for the new linked-account screens.
- Added full English and Turkish message keys for the new linked-account GUI flow.

### 🔧 Technical details

- The linked-account lookup uses the existing AethelGuard `getAccountsByIp` helper, so it works with both Local YAML and MySQL storage.
- The first implementation uses the selected account's stored `lastIp` as the lookup signal.
- Each linked account item shows match type, registration IP, last IP, created date and last-login date when available.
- The screen is intentionally read-only: it does not ban, unregister, trust, flag or mutate accounts.
- The new layout follows the Premium GUI spacing rule with a dedicated bottom control row and a full breathing row before controls.

### ✅ Stability note

This version has passed code review/build checks, but it still needs manual in-game verification for the new linked-account screens and list navigation. Latest stable remains `v0.2-aegis` until you confirm the runic update in-game.

### 📦 Assets

- `AethelGuard-v0.2.8-runic.jar`
- `AethelGuard-v0.2.8-runic-changelog.md`

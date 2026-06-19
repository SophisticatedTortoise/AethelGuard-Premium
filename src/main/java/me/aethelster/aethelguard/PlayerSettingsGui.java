package me.aethelster.aethelguard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PlayerSettingsGui implements CommandExecutor, Listener {
    private static final int MAIN_SIZE = 54;
    private static final int AUTH_MODE_SIZE = 9;
    private static final int ACCOUNT_INFO_SIZE = 27;
    private static final int PASSWORD_SIZE = 27;
    private static final int PIN_MANAGEMENT_SIZE = 45;

    private static final int PROFILE_SLOT = 4;
    private static final int PASSWORD_SLOT = 10;
    private static final int AUTH_MODE_SLOT = 13;
    private static final int PIN_SLOT = 16;
    private static final int TWO_FACTOR_SLOT = 19;
    private static final int SECURITY_QUESTION_SLOT = 22;
    private static final int RECOVERY_SLOT = 25;
    private static final int BACKUP_CODES_SLOT = 28;
    private static final int SESSION_SLOT = 31;
    private static final int ACCOUNT_INFO_SLOT = 34;
    private static final int REFRESH_SLOT = 48;
    private static final int CLOSE_SLOT = 50;

    private static final int PASSWORD_MODE_SLOT = 2;
    private static final int AUTH_BACK_SLOT = 4;
    private static final int PIN_MODE_SLOT = 6;
    private static final int INFO_PROFILE_SLOT = 4;
    private static final int INFO_SECURITY_SLOT = 11;
    private static final int INFO_ACTIVITY_SLOT = 13;
    private static final int INFO_STORAGE_SLOT = 15;
    private static final int INFO_BACK_SLOT = 22;
    private static final int PASSWORD_STATUS_SLOT = 10;
    private static final int PASSWORD_SECURITY_SLOT = 12;
    private static final int PASSWORD_CHANGE_SLOT = 13;
    private static final int PASSWORD_HINT_SLOT = 14;
    private static final int PASSWORD_BACK_SLOT = 21;
    private static final int PASSWORD_CLOSE_SLOT = 23;
    private static final int PIN_STATUS_SLOT = 10;
    private static final int PIN_CREATE_SLOT = 12;
    private static final int PIN_CHANGE_SLOT = 14;
    private static final int PIN_MODE_SLOT_MANAGEMENT = 16;
    private static final int PIN_RESET_SLOT = 28;
    private static final int PIN_INFO_SLOT = 31;
    private static final int PIN_REFRESH_SLOT = 33;
    private static final int PIN_BACK_SLOT = 35;
    private static final int PIN_CLOSE_SLOT = 40;
    private static final int TWO_FACTOR_STATUS_SLOT = 1;
    private static final int TWO_FACTOR_ACTION_SLOT = 3;
    private static final int TWO_FACTOR_INFO_SLOT = 4;
    private static final int TWO_FACTOR_REFRESH_SLOT = 5;
    private static final int TWO_FACTOR_BACK_SLOT = 6;
    private static final int TWO_FACTOR_CLOSE_SLOT = 8;

    private final Aethelguard plugin;
    private final PlayerPasswordCommand playerPasswordCommand;
    private final PinCommand pinCommand;
    private final TwoFactorCommand twoFactorCommand;
    private final Set<UUID> switchingScreens = new HashSet<>();

    public PlayerSettingsGui(Aethelguard plugin, PlayerPasswordCommand playerPasswordCommand,
                             PinCommand pinCommand, TwoFactorCommand twoFactorCommand) {
        this.plugin = plugin;
        this.playerPasswordCommand = playerPasswordCommand;
        this.pinCommand = pinCommand;
        this.twoFactorCommand = twoFactorCommand;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getRawStringMessage("messages.only-players", false));
            return true;
        }
        openMain(player);
        return true;
    }

    public void closeAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof SettingsHolder) {
                switchingScreens.add(player.getUniqueId());
                player.closeInventory();
            }
        }
    }

    private void openMain(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.MAIN),
                MAIN_SIZE,
                message("messages.player-settings-title")
        );
        fill(inventory);

        inventory.setItem(PROFILE_SLOT, profileItem(player, status));
        inventory.setItem(PASSWORD_SLOT, item(
                material("items.password-material", Material.NAME_TAG),
                "messages.player-settings-password-name",
                List.of(line("messages.player-settings-password-status",
                        Map.of("status", state(status.passwordUsable()))),
                        line("messages.password-gui-main-click", Map.of()))
        ));
        inventory.setItem(AUTH_MODE_SLOT, item(
                material("items.auth-mode-material", Material.COMPASS),
                "messages.player-settings-auth-mode-name",
                List.of(line("messages.player-settings-auth-mode-current",
                                Map.of("mode", status.authMode())),
                        line("messages.player-settings-auth-mode-click", Map.of()))
        ));
        inventory.setItem(PIN_SLOT, item(
                material("items.pin-material", Material.TRIPWIRE_HOOK),
                "messages.player-settings-pin-name",
                List.of(line("messages.player-settings-pin-system",
                                Map.of("status", state(plugin.isPinEnabled()))),
                        line("messages.player-settings-pin-set",
                                Map.of("status", state(status.pinSet()))),
                        line("messages.pin-management-main-click", Map.of()))
        ));
        inventory.setItem(TWO_FACTOR_SLOT, item(
                material("items.two-factor-material", Material.ENDER_EYE),
                "messages.player-settings-two-factor-name",
                List.of(line("messages.player-settings-two-factor-status",
                                Map.of("status", state(status.twoFactorEnabled()))),
                        line("messages.two-factor-gui-main-click", Map.of()))
        ));
        inventory.setItem(SECURITY_QUESTION_SLOT, item(
                material("items.security-question-material", Material.WRITABLE_BOOK),
                "messages.player-settings-security-question-name",
                List.of(line("messages.player-settings-security-question-status",
                                Map.of("status", state(status.securityQuestionSet()))),
                        line("messages.player-settings-future-page",
                                Map.of("version", "v0.1.8")))
        ));
        inventory.setItem(RECOVERY_SLOT, item(
                material("items.recovery-material", Material.TOTEM_OF_UNDYING),
                "messages.player-settings-recovery-name",
                List.of(line("messages.player-settings-recovery-method",
                                Map.of("method", status.recoveryMethod())),
                        line("messages.player-settings-future-page",
                                Map.of("version", "v0.1.8")))
        ));
        inventory.setItem(BACKUP_CODES_SLOT, item(
                material("items.backup-codes-material", Material.PAPER),
                "messages.player-settings-backup-codes-name",
                List.of(line("messages.player-settings-backup-codes-count",
                                Map.of("count", String.valueOf(status.backupCodeCount()))),
                        line("messages.player-settings-future-page",
                                Map.of("version", "v0.1.8")))
        ));
        inventory.setItem(SESSION_SLOT, item(
                material("items.session-material", Material.CLOCK),
                "messages.player-settings-session-name",
                List.of(line("messages.player-settings-session-system",
                                Map.of("status", state(plugin.getConfig().getBoolean("sessions.enabled", true)))),
                        line("messages.player-settings-session-active",
                                Map.of("status", state(status.activeSession()))),
                        line("messages.player-settings-future-page",
                                Map.of("version", "v0.1.9")))
        ));
        inventory.setItem(ACCOUNT_INFO_SLOT, item(
                material("items.account-info-material", Material.BOOK),
                "messages.player-settings-account-info-name",
                List.of(line("messages.player-settings-account-info-click", Map.of()))
        ));
        inventory.setItem(REFRESH_SLOT, item(
                material("items.refresh-material", Material.SUNFLOWER),
                "messages.player-settings-refresh-name",
                List.of(line("messages.player-settings-refresh-lore", Map.of()))
        ));
        inventory.setItem(CLOSE_SLOT, item(
                material("items.close-material", Material.BARRIER),
                "messages.player-settings-close-name",
                List.of(line("messages.player-settings-close-lore", Map.of()))
        ));

        openInventory(player, inventory);
    }

    private void openAuthMode(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.AUTH_MODE),
                AUTH_MODE_SIZE,
                message("messages.player-settings-auth-title")
        );
        fill(inventory);

        boolean passwordAvailable = status.passwordUsable();
        boolean pinAvailable = plugin.isPinEnabled() && status.pinSet();
        inventory.setItem(PASSWORD_MODE_SLOT, item(
                material(passwordAvailable ? "items.available-material" : "items.unavailable-material",
                        passwordAvailable ? Material.LIME_DYE : Material.RED_DYE),
                "messages.player-settings-auth-password-name",
                List.of(line("messages.player-settings-auth-option-status",
                                Map.of("status", available(passwordAvailable))),
                        line("messages.player-settings-auth-option-current",
                                Map.of("status", current(status.authMode().equalsIgnoreCase("PASSWORD")))))
        ));
        inventory.setItem(AUTH_BACK_SLOT, backItem());
        inventory.setItem(PIN_MODE_SLOT, item(
                material(pinAvailable ? "items.available-material" : "items.unavailable-material",
                        pinAvailable ? Material.LIME_DYE : Material.RED_DYE),
                "messages.player-settings-auth-pin-name",
                List.of(line("messages.player-settings-auth-option-status",
                                Map.of("status", available(pinAvailable))),
                        line("messages.player-settings-auth-option-current",
                                Map.of("status", current(status.authMode().equalsIgnoreCase("PIN")))))
        ));

        openInventory(player, inventory);
    }

    private void openPasswordManagement(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.PASSWORD),
                PASSWORD_SIZE,
                message("messages.password-gui-title")
        );
        fill(inventory);
        inventory.setItem(PASSWORD_STATUS_SLOT, item(
                material("items.password-status-material", Material.NAME_TAG),
                "messages.password-gui-status-name",
                List.of(
                        line("messages.player-settings-password-status", Map.of("status", state(status.passwordUsable()))),
                        line("messages.player-settings-info-last-wrong", Map.of("value", status.lastWrongAttempt()))
                )
        ));
        inventory.setItem(PASSWORD_SECURITY_SLOT, item(
                material("items.password-security-material", Material.SHIELD),
                "messages.password-gui-security-name",
                List.of(
                        line("messages.player-settings-info-auth-mode", Map.of("mode", status.authMode())),
                        line("messages.player-settings-info-two-factor", Map.of("status", state(status.twoFactorEnabled()))),
                        line("messages.player-settings-info-pin", Map.of("status", state(status.pinSet())))
                )
        ));
        inventory.setItem(PASSWORD_CHANGE_SLOT, item(
                material("items.password-change-material", Material.WRITABLE_BOOK),
                "messages.password-gui-change-name",
                List.of(
                        line("messages.password-gui-change-lore", Map.of()),
                        line("messages.password-gui-chat-lock-lore", Map.of())
                )
        ));
        inventory.setItem(PASSWORD_HINT_SLOT, item(
                material("items.password-hint-material", Material.LANTERN),
                "messages.password-gui-hint-name",
                List.of(
                        line("messages.password-gui-hint-lore-one", Map.of()),
                        line("messages.password-gui-hint-lore-two", Map.of())
                )
        ));
        inventory.setItem(PASSWORD_BACK_SLOT, backItem());
        inventory.setItem(PASSWORD_CLOSE_SLOT, item(
                material("items.close-material", Material.BARRIER),
                "messages.player-settings-close-name",
                List.of(line("messages.player-settings-close-lore", Map.of()))
        ));

        openInventory(player, inventory);
    }

    private void openPinManagement(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.PIN),
                PIN_MANAGEMENT_SIZE,
                message("messages.pin-management-title")
        );
        fill(inventory);
        boolean pinAvailable = plugin.isPinEnabled() && status.pinSet();
        inventory.setItem(PIN_STATUS_SLOT, item(
                material("items.pin-status-material", Material.TRIPWIRE_HOOK),
                "messages.pin-management-status-name",
                List.of(
                        line("messages.player-settings-pin-system", Map.of("status", state(plugin.isPinEnabled()))),
                        line("messages.player-settings-pin-set", Map.of("status", state(status.pinSet()))),
                        line("messages.player-settings-auth-mode-current", Map.of("mode", status.authMode()))
                )
        ));
        inventory.setItem(PIN_CREATE_SLOT, item(
                material(status.pinSet() ? "items.unavailable-material" : "items.pin-create-material",
                        status.pinSet() ? Material.RED_DYE : Material.LIME_DYE),
                "messages.pin-management-create-name",
                List.of(
                        line(status.pinSet() ? "messages.pin-management-create-disabled-lore" : "messages.pin-management-create-lore", Map.of()),
                        line("messages.password-gui-chat-lock-lore", Map.of())
                )
        ));
        inventory.setItem(PIN_CHANGE_SLOT, item(
                material(status.pinSet() ? "items.pin-change-material" : "items.unavailable-material",
                        status.pinSet() ? Material.WRITABLE_BOOK : Material.RED_DYE),
                "messages.pin-management-change-name",
                List.of(
                        line(status.pinSet() ? "messages.pin-management-change-lore" : "messages.pin-management-change-disabled-lore", Map.of()),
                        line("messages.password-gui-chat-lock-lore", Map.of())
                )
        ));
        inventory.setItem(PIN_MODE_SLOT_MANAGEMENT, item(
                material("items.pin-mode-material", Material.COMPASS),
                "messages.pin-management-mode-name",
                List.of(
                        line("messages.player-settings-auth-mode-current", Map.of("mode", status.authMode())),
                        line("messages.pin-management-mode-lore", Map.of())
                )
        ));
        inventory.setItem(PIN_RESET_SLOT, item(
                material("items.pin-reset-material", Material.RECOVERY_COMPASS),
                "messages.pin-management-reset-name",
                List.of(line("messages.pin-management-reset-lore", Map.of()))
        ));
        inventory.setItem(PIN_INFO_SLOT, item(
                material("items.pin-info-material", Material.LANTERN),
                "messages.pin-management-info-name",
                List.of(
                        line("messages.pin-management-info-lore-one", Map.of()),
                        line("messages.pin-management-info-lore-two", Map.of())
                )
        ));
        inventory.setItem(PIN_REFRESH_SLOT, item(
                material("items.refresh-material", Material.SUNFLOWER),
                "messages.player-settings-refresh-name",
                List.of(line("messages.player-settings-refresh-lore", Map.of()))
        ));
        inventory.setItem(PIN_BACK_SLOT, backItem());
        inventory.setItem(PIN_CLOSE_SLOT, item(
                material("items.close-material", Material.BARRIER),
                "messages.player-settings-close-name",
                List.of(line("messages.player-settings-close-lore", Map.of()))
        ));

        openInventory(player, inventory);
    }

    private void openTwoFactorManagement(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        boolean systemEnabled = plugin.getConfig().getBoolean("auth-settings.two-factor.enabled", true);
        boolean enabled = status.twoFactorEnabled();
        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.TWO_FACTOR),
                InventoryType.DROPPER,
                message("messages.two-factor-gui-title")
        );
        fill(inventory);
        inventory.setItem(TWO_FACTOR_STATUS_SLOT, item(
                material(enabled ? "items.two-factor-status-enabled-material" : "items.two-factor-status-disabled-material",
                        enabled ? Material.ENDER_EYE : Material.ENDER_PEARL),
                "messages.two-factor-gui-status-name",
                List.of(
                        line("messages.two-factor-gui-system-status", Map.of("status", state(systemEnabled))),
                        line("messages.two-factor-gui-account-status", Map.of("status", state(enabled)))
                )
        ));
        inventory.setItem(TWO_FACTOR_ACTION_SLOT, item(
                material(enabled ? "items.two-factor-disable-material" : "items.two-factor-enable-material",
                        enabled ? Material.RED_DYE : Material.LIME_DYE),
                enabled ? "messages.two-factor-gui-disable-name" : "messages.two-factor-gui-enable-name",
                List.of(line(enabled ? "messages.two-factor-gui-disable-lore" : "messages.two-factor-gui-enable-lore", Map.of()))
        ));
        inventory.setItem(TWO_FACTOR_INFO_SLOT, item(
                material("items.two-factor-security-material", Material.SHIELD),
                "messages.two-factor-gui-security-name",
                List.of(
                        line("messages.two-factor-gui-security-lore-one", Map.of()),
                        line("messages.two-factor-gui-security-lore-two", Map.of())
                )
        ));
        inventory.setItem(TWO_FACTOR_REFRESH_SLOT, item(
                material("items.refresh-material", Material.SUNFLOWER),
                "messages.player-settings-refresh-name",
                List.of(line("messages.player-settings-refresh-lore", Map.of()))
        ));
        inventory.setItem(TWO_FACTOR_BACK_SLOT, backItem());
        inventory.setItem(TWO_FACTOR_CLOSE_SLOT, item(
                material("items.close-material", Material.BARRIER),
                "messages.player-settings-close-name",
                List.of(line("messages.player-settings-close-lore", Map.of()))
        ));

        openInventory(player, inventory);
    }

    private void openAccountInfo(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.ACCOUNT_INFO),
                ACCOUNT_INFO_SIZE,
                message("messages.player-settings-info-title")
        );
        fill(inventory);
        inventory.setItem(INFO_PROFILE_SLOT, profileItem(player, status));
        inventory.setItem(INFO_SECURITY_SLOT, item(
                material("items.info-security-material", Material.SHIELD),
                "messages.player-settings-info-security-name",
                List.of(
                        line("messages.player-settings-info-auth-mode", Map.of("mode", status.authMode())),
                        line("messages.player-settings-info-password", Map.of("status", state(status.passwordUsable()))),
                        line("messages.player-settings-info-pin", Map.of("status", state(status.pinSet()))),
                        line("messages.player-settings-info-two-factor", Map.of("status", state(status.twoFactorEnabled())))
                )
        ));
        inventory.setItem(INFO_ACTIVITY_SLOT, item(
                material("items.info-activity-material", Material.CLOCK),
                "messages.player-settings-info-activity-name",
                List.of(
                        line("messages.player-settings-info-created", Map.of("value", status.createdAt())),
                        line("messages.player-settings-info-last-login", Map.of("value", status.lastLogin())),
                        line("messages.player-settings-info-login-count", Map.of("value", String.valueOf(status.loginCount()))),
                        line("messages.player-settings-info-last-wrong", Map.of("value", status.lastWrongAttempt()))
                )
        ));
        inventory.setItem(INFO_STORAGE_SLOT, item(
                material("items.info-storage-material", Material.CHEST),
                "messages.player-settings-info-storage-name",
                List.of(
                        line("messages.player-settings-info-storage", Map.of("value", status.storage())),
                        line("messages.player-settings-info-world", Map.of("value", status.lastWorld())),
                        line("messages.player-settings-info-session", Map.of("status", state(status.activeSession())))
                )
        ));
        inventory.setItem(INFO_BACK_SLOT, backItem());
        openInventory(player, inventory);
    }

    private boolean canOpen(Player player) {
        if (!plugin.getGuiConfig().getBoolean("player-settings.enabled", true)) {
            plugin.sendMessage(player, "messages.player-settings-disabled", true);
            return false;
        }
        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.player-settings-auth-required", true);
            return false;
        }
        return true;
    }

    private void selectAuthMode(Player player, String mode) {
        if (!plugin.isPlayerAuthModeChangeAllowed()) {
            plugin.sendMessage(player, "messages.auth-mode-change-disabled", true);
            return;
        }
        if (mode.equals("PIN")) {
            if (!plugin.isPinEnabled()) {
                plugin.sendMessage(player, "messages.pin-disabled", true);
                return;
            }
            if (!plugin.hasUsablePin(player.getUniqueId())) {
                plugin.sendMessage(player, "messages.auth-mode-pin-missing", true);
                return;
            }
        } else if (!plugin.isPasswordUsable(player.getUniqueId())) {
            plugin.sendMessage(player, "messages.auth-mode-password-missing", true);
            return;
        }

        if (plugin.getAuthMode(player.getUniqueId()).equals(mode)) {
            openAuthMode(player);
            return;
        }
        if (plugin.setAuthMode(player.getUniqueId(), mode)) {
            plugin.sendMessage(player, "messages.auth-mode-changed", true, Map.of("mode", mode));
            plugin.playConfiguredSound(player, "sounds.player-settings-confirm");
            openMain(player);
        } else {
            plugin.sendMessage(player, "messages.auth-mode-error", true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof SettingsHolder holder)) return;
        if (!holder.uuid().equals(player.getUniqueId())) return;

        event.setCancelled(true);
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }
        if (!plugin.isAuthenticated(player)) {
            switchingScreens.add(player.getUniqueId());
            player.closeInventory();
            plugin.sendMessage(player, "messages.player-settings-auth-required", true);
            return;
        }

        int slot = event.getRawSlot();
        plugin.playConfiguredSound(player, "sounds.player-settings-click");
        switch (holder.screen()) {
            case MAIN -> handleMainClick(player, slot);
            case AUTH_MODE -> handleAuthModeClick(player, slot);
            case ACCOUNT_INFO -> {
                if (slot == INFO_BACK_SLOT) openMain(player);
            }
            case PASSWORD -> handlePasswordClick(player, slot);
            case PIN -> handlePinClick(player, slot);
            case TWO_FACTOR -> handleTwoFactorClick(player, slot);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SettingsHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof SettingsHolder)) return;
        if (switchingScreens.remove(player.getUniqueId())) return;
        plugin.playConfiguredSound(player, "sounds.player-settings-close");
    }

    private void handleMainClick(Player player, int slot) {
        if (slot == AUTH_MODE_SLOT) {
            openAuthMode(player);
        } else if (slot == PASSWORD_SLOT) {
            openPasswordManagement(player);
        } else if (slot == PIN_SLOT) {
            openPinManagement(player);
        } else if (slot == TWO_FACTOR_SLOT) {
            openTwoFactorManagement(player);
        } else if (slot == ACCOUNT_INFO_SLOT) {
            openAccountInfo(player);
        } else if (slot == REFRESH_SLOT) {
            plugin.playConfiguredSound(player, "sounds.player-settings-refresh");
            openMain(player);
        } else if (slot == CLOSE_SLOT) {
            player.closeInventory();
        } else if (List.of(SECURITY_QUESTION_SLOT, RECOVERY_SLOT, BACKUP_CODES_SLOT, SESSION_SLOT).contains(slot)) {
            String version = switch (slot) {
                case PASSWORD_SLOT -> "v0.1.5";
                case PIN_SLOT -> "v0.1.6";
                case TWO_FACTOR_SLOT -> "v0.1.7";
                case SESSION_SLOT -> "v0.1.9";
                default -> "v0.1.8";
            };
            plugin.sendMessage(player, "messages.player-settings-coming-soon", true, Map.of("version", version));
        }
    }

    private void handleAuthModeClick(Player player, int slot) {
        if (slot == AUTH_BACK_SLOT) {
            openMain(player);
        } else if (slot == PASSWORD_MODE_SLOT) {
            selectAuthMode(player, "PASSWORD");
        } else if (slot == PIN_MODE_SLOT) {
            selectAuthMode(player, "PIN");
        }
    }

    private void handlePasswordClick(Player player, int slot) {
        if (slot == PASSWORD_BACK_SLOT) {
            openMain(player);
        } else if (slot == PASSWORD_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == PASSWORD_CHANGE_SLOT) {
            switchingScreens.add(player.getUniqueId());
            player.closeInventory();
            playerPasswordCommand.startGuiPasswordChange(player, () -> {
                if (player.isOnline()) {
                    openPasswordManagement(player);
                }
            });
        }
    }

    private void handlePinClick(Player player, int slot) {
        if (slot == PIN_BACK_SLOT) {
            openMain(player);
        } else if (slot == PIN_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == PIN_REFRESH_SLOT) {
            plugin.playConfiguredSound(player, "sounds.player-settings-refresh");
            openPinManagement(player);
        } else if (slot == PIN_MODE_SLOT_MANAGEMENT) {
            openAuthMode(player);
        } else if (slot == PIN_RESET_SLOT) {
            plugin.sendMessage(player, "messages.pin-management-reset-unavailable", true);
        } else if (slot == PIN_CREATE_SLOT) {
            AccountStatus status = plugin.getAccountStatus(player.getName());
            if (!status.found()) {
                plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
                return;
            }
            if (status.pinSet()) {
                plugin.sendMessage(player, "messages.pin-already-set", true);
                return;
            }
            switchingScreens.add(player.getUniqueId());
            player.closeInventory();
            pinCommand.startGuiPinCreate(player, () -> {
                if (player.isOnline()) {
                    openPinManagement(player);
                }
            });
        } else if (slot == PIN_CHANGE_SLOT) {
            AccountStatus status = plugin.getAccountStatus(player.getName());
            if (!status.found()) {
                plugin.sendMessage(player, "messages.player-settings-account-not-found", true);
                return;
            }
            if (!status.pinSet()) {
                plugin.sendMessage(player, "messages.pin-not-set", true);
                return;
            }
            switchingScreens.add(player.getUniqueId());
            player.closeInventory();
            pinCommand.startGuiPinChange(player, () -> {
                if (player.isOnline()) {
                    openPinManagement(player);
                }
            });
        }
    }

    private void handleTwoFactorClick(Player player, int slot) {
        if (slot == TWO_FACTOR_BACK_SLOT) {
            openMain(player);
        } else if (slot == TWO_FACTOR_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == TWO_FACTOR_REFRESH_SLOT) {
            plugin.playConfiguredSound(player, "sounds.player-settings-refresh");
            openTwoFactorManagement(player);
        } else if (slot == TWO_FACTOR_ACTION_SLOT) {
            boolean enabled = plugin.hasTwoFactorEnabled(player.getUniqueId());
            switchingScreens.add(player.getUniqueId());
            player.closeInventory();
            Runnable returnToGui = () -> {
                if (player.isOnline()) {
                    openTwoFactorManagement(player);
                }
            };
            boolean started = enabled
                    ? twoFactorCommand.startGuiDisable(player, returnToGui)
                    : twoFactorCommand.startGuiSetup(player, returnToGui);
            if (!started && player.isOnline()) {
                openTwoFactorManagement(player);
            }
        }
    }

    private ItemStack profileItem(Player player, AccountStatus status) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof SkullMeta skullMeta) {
            skullMeta.setOwningPlayer(player);
            skullMeta.displayName(component(
                    plugin.getFormattedMessageString("messages.player-settings-profile-name", false),
                    Map.of("player", player.getName())
            ));
            skullMeta.lore(List.of(
                    line("messages.player-settings-profile-uuid", Map.of("uuid", player.getUniqueId().toString())),
                    line("messages.player-settings-profile-storage", Map.of("storage", status.storage()))
            ));
            skullMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(skullMeta);
        }
        return item;
    }

    private ItemStack backItem() {
        return item(
                material("items.back-material", Material.ARROW),
                "messages.player-settings-back-name",
                List.of(line("messages.player-settings-back-lore", Map.of()))
        );
    }

    private ItemStack item(Material material, String namePath, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            applyMeta(meta, namePath, lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void applyMeta(ItemMeta meta, String namePath, List<Component> lore) {
        meta.displayName(message(namePath));
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
    }

    private void fill(Inventory inventory) {
        ItemStack filler = item(
                material("items.filler-material", Material.BLACK_STAINED_GLASS_PANE),
                "messages.player-settings-filler",
                List.of()
        );
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    private void openInventory(Player player, Inventory inventory) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof SettingsHolder) {
            switchingScreens.add(player.getUniqueId());
        }
        player.openInventory(inventory);
        plugin.playConfiguredSound(player, "sounds.player-settings-open");
    }

    private Material material(String path, Material fallback) {
        String configured = plugin.getGuiConfig().getString("player-settings." + path, fallback.name());
        if (configured == null || configured.isBlank()) return fallback;
        try {
            Material material = Material.valueOf(configured.toUpperCase(Locale.ROOT));
            return material.isItem() ? material : fallback;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private Component message(String path) {
        return component(plugin.getFormattedMessageString(path, false), Map.of());
    }

    private Component line(String path, Map<String, String> placeholders) {
        return component(plugin.getFormattedMessageString(path, false), placeholders);
    }

    private Component component(String text, Map<String, String> placeholders) {
        String processed = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            processed = processed.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
        }
        return plugin.getMiniMessage().deserialize(processed).decoration(TextDecoration.ITALIC, false);
    }

    private String state(boolean enabled) {
        return plugin.getFormattedMessageString(
                enabled ? "messages.player-settings-state-enabled" : "messages.player-settings-state-disabled",
                false
        );
    }

    private String available(boolean enabled) {
        return plugin.getFormattedMessageString(
                enabled ? "messages.player-settings-state-available" : "messages.player-settings-state-unavailable",
                false
        );
    }

    private String current(boolean enabled) {
        return plugin.getFormattedMessageString(
                enabled ? "messages.player-settings-state-current" : "messages.player-settings-state-not-current",
                false
        );
    }

    private enum Screen {
        MAIN,
        AUTH_MODE,
        ACCOUNT_INFO,
        PASSWORD,
        PIN,
        TWO_FACTOR
    }

    private record SettingsHolder(UUID uuid, Screen screen) implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}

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
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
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
    private static final int RECOVERY_SIZE = 27;
    private static final int SESSION_MANAGEMENT_SIZE = 27;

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
    private static final int PIN_INFO_SLOT = 30;
    private static final int PIN_REFRESH_SLOT = 32;
    private static final int PIN_BACK_SLOT = 34;
    private static final int PIN_CLOSE_SLOT = 40;
    private static final int TWO_FACTOR_STATUS_SLOT = 1;
    private static final int TWO_FACTOR_ACTION_SLOT = 3;
    private static final int TWO_FACTOR_INFO_SLOT = 4;
    private static final int TWO_FACTOR_REFRESH_SLOT = 5;
    private static final int TWO_FACTOR_BACK_SLOT = 6;
    private static final int TWO_FACTOR_CLOSE_SLOT = 8;
    private static final int RECOVERY_STATUS_SLOT = 4;
    private static final int RECOVERY_QUESTION_SLOT = 11;
    private static final int RECOVERY_METHOD_SLOT = 13;
    private static final int RECOVERY_BACKUP_CODES_SLOT = 15;
    private static final int RECOVERY_BACK_SLOT = 20;
    private static final int RECOVERY_REFRESH_SLOT = 22;
    private static final int RECOVERY_CLOSE_SLOT = 24;
    private static final int SESSION_STATUS_SLOT = 4;
    private static final int SESSION_AUTO_LOGIN_SLOT = 10;
    private static final int SESSION_ACTIVE_SLOT = 12;
    private static final int SESSION_REVOKE_SLOT = 14;
    private static final int SESSION_BACK_SLOT = 20;
    private static final int SESSION_REFRESH_SLOT = 22;
    private static final int SESSION_CLOSE_SLOT = 24;
    private static final int RECOVERY_METHOD_STATUS_SLOT = 1;
    private static final int RECOVERY_METHOD_QUESTION_SLOT = 3;
    private static final int RECOVERY_METHOD_INFO_SLOT = 4;
    private static final int RECOVERY_METHOD_BACKUP_SLOT = 5;
    private static final int RECOVERY_METHOD_BACK_SLOT = 6;
    private static final int RECOVERY_METHOD_REFRESH_SLOT = 7;
    private static final int RECOVERY_METHOD_CLOSE_SLOT = 8;
    private static final int CONFIRM_WARNING_SLOT = 1;
    private static final int CONFIRM_CANCEL_SLOT = 3;
    private static final int CONFIRM_INFO_SLOT = 4;
    private static final int CONFIRM_ACCEPT_SLOT = 5;
    private static final int CONFIRM_BACK_SLOT = 6;
    private static final int CONFIRM_CLOSE_SLOT = 8;

    private final AethelGuard plugin;
    private final PlayerPasswordCommand playerPasswordCommand;
    private final PinCommand pinCommand;
    private final TwoFactorCommand twoFactorCommand;
    private final PlayerGuiInventoryHandler inventoryHandler;
    private final Set<UUID> switchingScreens = new HashSet<>();
    private final Map<UUID, BukkitTask> refreshFeedbackTasks = new HashMap<>();

    public PlayerSettingsGui(AethelGuard plugin, PlayerPasswordCommand playerPasswordCommand,
                             PinCommand pinCommand, TwoFactorCommand twoFactorCommand,
                             PlayerGuiInventoryHandler inventoryHandler) {
        this.plugin = plugin;
        this.playerPasswordCommand = playerPasswordCommand;
        this.pinCommand = pinCommand;
        this.twoFactorCommand = twoFactorCommand;
        this.inventoryHandler = inventoryHandler;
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
        for (BukkitTask task : refreshFeedbackTasks.values()) {
            task.cancel();
        }
        refreshFeedbackTasks.clear();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof SettingsHolder) {
                inventoryHandler.restore(player);
                switchingScreens.add(player.getUniqueId());
                player.closeInventory();
            }
        }
    }

    private void openMain(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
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
                        line("messages.recovery-gui-main-click", Map.of()))
        ));
        inventory.setItem(RECOVERY_SLOT, item(
                material("items.recovery-material", Material.TOTEM_OF_UNDYING),
                "messages.player-settings-recovery-name",
                List.of(line("messages.player-settings-recovery-method",
                                Map.of("method", status.recoveryMethod())),
                        line("messages.recovery-gui-main-click", Map.of()))
        ));
        inventory.setItem(BACKUP_CODES_SLOT, item(
                material("items.backup-codes-material", Material.PAPER),
                "messages.player-settings-backup-codes-name",
                List.of(line("messages.player-settings-backup-codes-count",
                                Map.of("count", String.valueOf(status.backupCodeCount()))),
                        line("messages.recovery-gui-main-click", Map.of()))
        ));
        inventory.setItem(SESSION_SLOT, item(
                material("items.session-material", Material.CLOCK),
                "messages.player-settings-session-name",
                List.of(line("messages.player-settings-session-system",
                                Map.of("status", state(plugin.getConfig().getBoolean("auth-settings.sessions.enabled", true)))),
                        line("messages.player-settings-session-active",
                                Map.of("status", state(status.activeSession()))),
                        line("messages.player-settings-session-auto-login",
                                Map.of("status", state(status.autoLoginEnabled()))),
                        line("messages.session-gui-main-click", Map.of()))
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
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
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
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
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
                material(status.passwordUsable()
                                ? "items.password-change-material"
                                : "items.password-create-material",
                        status.passwordUsable() ? Material.WRITABLE_BOOK : Material.LIME_DYE),
                status.passwordUsable()
                        ? "messages.password-gui-change-name"
                        : "messages.password-gui-create-name",
                status.passwordUsable()
                        ? List.of(
                                line("messages.password-gui-change-lore", Map.of()),
                                line("messages.password-gui-chat-lock-lore", Map.of()))
                        : List.of(
                                line("messages.password-gui-create-lore", Map.of()),
                                line(plugin.isPinGuiEnabled()
                                        ? "messages.password-gui-create-pin-gui-lore"
                                        : "messages.password-gui-create-pin-chat-lore", Map.of()),
                                line("messages.password-gui-chat-lock-lore", Map.of()))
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
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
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
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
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

    private void openRecoveryManagement(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        boolean recoveryEnabled = plugin.getConfig().getBoolean("recovery.enabled", true);
        boolean questionsEnabled = plugin.getConfig().getBoolean("recovery.security-questions.enabled", true);
        boolean backupCodesEnabled = plugin.getConfig().getBoolean("recovery.backup-codes.enabled", true);
        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.RECOVERY),
                RECOVERY_SIZE,
                message("messages.recovery-gui-title")
        );
        fill(inventory);
        inventory.setItem(RECOVERY_STATUS_SLOT, item(
                material("items.recovery-status-material", Material.RECOVERY_COMPASS),
                "messages.recovery-gui-status-name",
                List.of(
                        line("messages.recovery-gui-system-status", Map.of("status", state(recoveryEnabled))),
                        line("messages.player-settings-recovery-method", Map.of("method", status.recoveryMethod())),
                        line("messages.player-settings-security-question-status", Map.of("status", state(status.securityQuestionSet()))),
                        line("messages.player-settings-backup-codes-count", Map.of("count", String.valueOf(status.backupCodeCount())))
                )
        ));
        inventory.setItem(RECOVERY_QUESTION_SLOT, item(
                material("items.recovery-question-material", Material.WRITABLE_BOOK),
                "messages.recovery-gui-question-name",
                List.of(
                        line("messages.recovery-gui-feature-status", Map.of("status", state(questionsEnabled))),
                        line("messages.player-settings-security-question-status", Map.of("status", state(status.securityQuestionSet()))),
                        line(status.securityQuestionSet()
                                ? "messages.recovery-gui-question-change-lore"
                                : "messages.recovery-gui-question-setup-lore", Map.of())
                )
        ));
        inventory.setItem(RECOVERY_METHOD_SLOT, item(
                material("items.recovery-method-material", Material.TOTEM_OF_UNDYING),
                "messages.recovery-gui-method-name",
                List.of(
                        line("messages.player-settings-recovery-method", Map.of("method", status.recoveryMethod())),
                        line("messages.recovery-gui-method-lore", Map.of())
                )
        ));
        inventory.setItem(RECOVERY_BACKUP_CODES_SLOT, item(
                material("items.recovery-backup-codes-material", Material.PAPER),
                "messages.recovery-gui-backup-name",
                List.of(
                        line("messages.recovery-gui-feature-status", Map.of("status", state(backupCodesEnabled))),
                        line("messages.player-settings-backup-codes-count", Map.of("count", String.valueOf(status.backupCodeCount()))),
                        line(status.backupCodeCount() > 0
                                ? "messages.recovery-gui-backup-regenerate-lore"
                                : "messages.recovery-gui-backup-generate-lore", Map.of())
                )
        ));
        inventory.setItem(RECOVERY_BACK_SLOT, backItem());
        inventory.setItem(RECOVERY_REFRESH_SLOT, item(
                material("items.refresh-material", Material.SUNFLOWER),
                "messages.player-settings-refresh-name",
                List.of(line("messages.player-settings-refresh-lore", Map.of()))
        ));
        inventory.setItem(RECOVERY_CLOSE_SLOT, item(
                material("items.close-material", Material.BARRIER),
                "messages.player-settings-close-name",
                List.of(line("messages.player-settings-close-lore", Map.of()))
        ));
        openInventory(player, inventory);
    }

    private void openSessionManagement(Player player) {
        if (!canOpen(player)) return;

        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        boolean systemEnabled = plugin.getConfig().getBoolean("auth-settings.sessions.enabled", true);
        boolean playerControl = plugin.canPlayerControlAutoLogin();
        long durationMinutes = Math.max(1L,
                plugin.getConfig().getLong("auth-settings.sessions.duration-minutes", 10L));
        boolean matchIp = plugin.getConfig().getBoolean("auth-settings.sessions.match-ip", true);
        boolean activeSession = plugin.hasActiveAuthSession(player.getUniqueId());
        String remainingTime = plugin.getAuthSessionRemaining(player.getUniqueId());

        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.SESSION),
                SESSION_MANAGEMENT_SIZE,
                message("messages.session-gui-title")
        );
        fill(inventory);
        inventory.setItem(SESSION_STATUS_SLOT, item(
                material("items.session-status-material", Material.CLOCK),
                "messages.session-gui-status-name",
                List.of(
                        line("messages.session-gui-system-status", Map.of("status", state(systemEnabled))),
                        line("messages.session-gui-duration", Map.of("minutes", String.valueOf(durationMinutes))),
                        line("messages.session-gui-match-ip", Map.of("status", state(matchIp))),
                        line("messages.session-gui-player-control", Map.of("status", state(playerControl)))
                )
        ));
        inventory.setItem(SESSION_AUTO_LOGIN_SLOT, item(
                material(status.autoLoginEnabled()
                                ? "items.session-auto-login-enabled-material"
                                : "items.session-auto-login-disabled-material",
                        status.autoLoginEnabled() ? Material.LIME_DYE : Material.GRAY_DYE),
                "messages.session-gui-auto-login-name",
                List.of(
                        line("messages.session-gui-auto-login-status",
                                Map.of("status", state(status.autoLoginEnabled()))),
                        line("messages.session-gui-auto-login-toggle-lore", Map.of())
                )
        ));
        inventory.setItem(SESSION_ACTIVE_SLOT, item(
                material(activeSession ? "items.session-active-material" : "items.session-inactive-material",
                        activeSession ? Material.ENDER_EYE : Material.ENDER_PEARL),
                "messages.session-gui-active-name",
                List.of(
                        line("messages.session-gui-active-status", Map.of("status", state(activeSession))),
                        line("messages.session-gui-remaining", Map.of("time",
                                activeSession ? remainingTime : "-"))
                )
        ));
        inventory.setItem(SESSION_REVOKE_SLOT, item(
                material("items.session-revoke-material", Material.REDSTONE),
                "messages.session-gui-revoke-name",
                List.of(line("messages.session-gui-revoke-lore", Map.of()))
        ));
        inventory.setItem(SESSION_BACK_SLOT, backItem());
        inventory.setItem(SESSION_REFRESH_SLOT, item(
                material("items.refresh-material", Material.SUNFLOWER),
                "messages.player-settings-refresh-name",
                List.of(line("messages.player-settings-refresh-lore", Map.of()))
        ));
        inventory.setItem(SESSION_CLOSE_SLOT, item(
                material("items.close-material", Material.BARRIER),
                "messages.player-settings-close-name",
                List.of(line("messages.player-settings-close-lore", Map.of()))
        ));
        openInventory(player, inventory);
    }

    private void openRecoveryMethodSelection(Player player) {
        if (!canOpen(player)) return;
        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }

        boolean recoveryEnabled = plugin.getConfig().getBoolean("recovery.enabled", true);
        boolean questionAvailable = recoveryEnabled
                && plugin.getConfig().getBoolean("recovery.security-questions.enabled", true)
                && status.securityQuestionSet();
        boolean backupAvailable = recoveryEnabled
                && plugin.getConfig().getBoolean("recovery.backup-codes.enabled", true)
                && status.backupCodeCount() > 0;
        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.RECOVERY_METHOD),
                InventoryType.DROPPER,
                message("messages.recovery-gui-method-title")
        );
        fill(inventory);
        inventory.setItem(RECOVERY_METHOD_STATUS_SLOT, item(
                material("items.recovery-status-material", Material.RECOVERY_COMPASS),
                "messages.recovery-gui-method-status-name",
                List.of(line("messages.player-settings-recovery-method", Map.of("method", status.recoveryMethod())))
        ));
        inventory.setItem(RECOVERY_METHOD_QUESTION_SLOT, item(
                material(questionAvailable ? "items.recovery-question-material" : "items.unavailable-material",
                        questionAvailable ? Material.WRITABLE_BOOK : Material.RED_DYE),
                "messages.recovery-gui-method-question-name",
                List.of(
                        line("messages.player-settings-auth-option-status", Map.of("status", available(questionAvailable))),
                        line("messages.player-settings-auth-option-current", Map.of("status", current(status.recoveryMethod().equalsIgnoreCase("question"))))
                )
        ));
        inventory.setItem(RECOVERY_METHOD_INFO_SLOT, item(
                material("items.recovery-info-material", Material.SHIELD),
                "messages.recovery-gui-method-info-name",
                List.of(
                        line("messages.recovery-gui-method-info-lore-one", Map.of()),
                        line("messages.recovery-gui-method-info-lore-two", Map.of())
                )
        ));
        inventory.setItem(RECOVERY_METHOD_BACKUP_SLOT, item(
                material(backupAvailable ? "items.recovery-backup-codes-material" : "items.unavailable-material",
                        backupAvailable ? Material.PAPER : Material.RED_DYE),
                "messages.recovery-gui-method-backup-name",
                List.of(
                        line("messages.player-settings-auth-option-status", Map.of("status", available(backupAvailable))),
                        line("messages.player-settings-auth-option-current", Map.of("status", current(status.recoveryMethod().equalsIgnoreCase("backup-code"))))
                )
        ));
        inventory.setItem(RECOVERY_METHOD_BACK_SLOT, recoveryBackItem());
        inventory.setItem(RECOVERY_METHOD_REFRESH_SLOT, item(
                material("items.refresh-material", Material.SUNFLOWER),
                "messages.player-settings-refresh-name",
                List.of(line("messages.player-settings-refresh-lore", Map.of()))
        ));
        inventory.setItem(RECOVERY_METHOD_CLOSE_SLOT, item(
                material("items.close-material", Material.BARRIER),
                "messages.player-settings-close-name",
                List.of(line("messages.player-settings-close-lore", Map.of()))
        ));
        openInventory(player, inventory);
    }

    private void openRecoveryConfirmation(Player player, RecoveryAction action) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SettingsHolder(player.getUniqueId(), Screen.RECOVERY_CONFIRM, action.name()),
                InventoryType.DROPPER,
                message("messages.recovery-gui-confirm-title")
        );
        fill(inventory);
        inventory.setItem(CONFIRM_WARNING_SLOT, item(
                material("items.confirm-warning-material", Material.REDSTONE_TORCH),
                action.warningNamePath(),
                List.of(line(action.warningLorePath(), Map.of()))
        ));
        inventory.setItem(CONFIRM_CANCEL_SLOT, item(
                material("items.cancel-material", Material.RED_DYE),
                "messages.recovery-gui-confirm-cancel-name",
                List.of(line("messages.recovery-gui-confirm-cancel-lore", Map.of()))
        ));
        inventory.setItem(CONFIRM_INFO_SLOT, item(
                material("items.recovery-info-material", Material.SHIELD),
                action.infoNamePath(),
                List.of(line(action.infoLorePath(), Map.of()))
        ));
        inventory.setItem(CONFIRM_ACCEPT_SLOT, item(
                material("items.confirm-material", Material.LIME_DYE),
                "messages.recovery-gui-confirm-accept-name",
                List.of(line("messages.recovery-gui-confirm-accept-lore", Map.of()))
        ));
        inventory.setItem(CONFIRM_BACK_SLOT, recoveryBackItem());
        inventory.setItem(CONFIRM_CLOSE_SLOT, item(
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
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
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
            sendGuiMessage(player, "messages.player-settings-disabled", true);
            return false;
        }
        if (!plugin.isAuthenticated(player)) {
            sendGuiMessage(player, "messages.player-settings-auth-required", true);
            return false;
        }
        return true;
    }

    private void selectAuthMode(Player player, String mode) {
        if (!plugin.isPlayerAuthModeChangeAllowed()) {
            sendGuiMessage(player, "messages.auth-mode-change-disabled", true);
            return;
        }
        if (mode.equals("PIN")) {
            if (!plugin.isPinEnabled()) {
                sendGuiMessage(player, "messages.pin-disabled", true);
                return;
            }
            if (!plugin.hasUsablePin(player.getUniqueId())) {
                sendGuiMessage(player, "messages.auth-mode-pin-missing", true);
                return;
            }
        } else if (!plugin.isPasswordUsable(player.getUniqueId())) {
            sendGuiMessage(player, "messages.auth-mode-password-missing", true);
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
            sendGuiMessage(player, "messages.auth-mode-error", true);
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
            inventoryHandler.restore(player);
            switchingScreens.add(player.getUniqueId());
            player.closeInventory();
            sendGuiMessage(player, "messages.player-settings-auth-required", true);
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
            case RECOVERY -> handleRecoveryClick(player, slot);
            case SESSION -> handleSessionClick(player, slot);
            case RECOVERY_METHOD -> handleRecoveryMethodClick(player, slot);
            case RECOVERY_CONFIRM -> handleRecoveryConfirmationClick(player, slot, holder.context());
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
        cancelRefreshFeedback(player.getUniqueId());
        inventoryHandler.restore(player);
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
        } else if (List.of(SECURITY_QUESTION_SLOT, RECOVERY_SLOT, BACKUP_CODES_SLOT).contains(slot)) {
            openRecoveryManagement(player);
        } else if (slot == ACCOUNT_INFO_SLOT) {
            openAccountInfo(player);
        } else if (slot == REFRESH_SLOT) {
            refreshWithFeedback(player, Screen.MAIN, () -> openMain(player));
        } else if (slot == CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == SESSION_SLOT) {
            openSessionManagement(player);
        }
    }

    private void handleSessionClick(Player player, int slot) {
        if (slot == SESSION_BACK_SLOT) {
            openMain(player);
        } else if (slot == SESSION_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == SESSION_REFRESH_SLOT) {
            refreshWithFeedback(player, Screen.SESSION, () -> openSessionManagement(player));
        } else if (slot == SESSION_AUTO_LOGIN_SLOT) {
            if (!plugin.getConfig().getBoolean("auth-settings.sessions.enabled", true)) {
                sendGuiMessage(player, "messages.session-gui-system-disabled", true);
                return;
            }
            if (!plugin.canPlayerControlAutoLogin()) {
                sendGuiMessage(player, "messages.session-gui-player-control-disabled", true);
                return;
            }
            boolean enabled = !plugin.isPlayerAutoLoginEnabled(player.getUniqueId());
            if (plugin.setPlayerAutoLoginEnabled(player.getUniqueId(), enabled)) {
                if (enabled) {
                    plugin.rememberAuthSession(player);
                }
                plugin.sendMessage(player, "messages.session-gui-auto-login-updated", true,
                        Map.of("status", state(enabled)));
                plugin.playConfiguredSound(player, "sounds.player-settings-confirm");
                openSessionManagement(player);
            } else {
                sendGuiMessage(player, "messages.session-gui-auto-login-error", true);
            }
        } else if (slot == SESSION_REVOKE_SLOT) {
            if (!plugin.hasActiveAuthSession(player.getUniqueId())) {
                sendGuiMessage(player, "messages.session-gui-no-active-session", true);
                return;
            }
            plugin.clearAuthSession(player.getUniqueId());
            plugin.sendMessage(player, "messages.session-gui-revoke-success", true);
            plugin.playConfiguredSound(player, "sounds.player-settings-confirm");
            openSessionManagement(player);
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
            boolean passwordUsable = plugin.isPasswordUsable(player.getUniqueId());
            inventoryHandler.restore(player);
            switchingScreens.add(player.getUniqueId());
            player.closeInventory();
            Runnable returnToGui = () -> {
                if (player.isOnline()) {
                    openPasswordManagement(player);
                }
            };
            if (passwordUsable) {
                playerPasswordCommand.startGuiPasswordChange(player, returnToGui);
            } else {
                playerPasswordCommand.startGuiPasswordCreate(player, returnToGui);
            }
        }
    }

    private void handlePinClick(Player player, int slot) {
        if (slot == PIN_BACK_SLOT) {
            openMain(player);
        } else if (slot == PIN_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == PIN_REFRESH_SLOT) {
            refreshWithFeedback(player, Screen.PIN, () -> openPinManagement(player));
        } else if (slot == PIN_MODE_SLOT_MANAGEMENT) {
            openAuthMode(player);
        } else if (slot == PIN_RESET_SLOT) {
            sendGuiMessage(player, "messages.pin-management-reset-unavailable", true);
        } else if (slot == PIN_CREATE_SLOT) {
            AccountStatus status = plugin.getAccountStatus(player.getName());
            if (!status.found()) {
                sendGuiMessage(player, "messages.player-settings-account-not-found", true);
                return;
            }
            if (status.pinSet()) {
                sendGuiMessage(player, "messages.pin-already-set", true);
                return;
            }
            switchingScreens.add(player.getUniqueId());
            inventoryHandler.restore(player);
            player.closeInventory();
            pinCommand.startGuiPinCreate(player, () -> {
                if (player.isOnline()) {
                    openPinManagement(player);
                }
            });
        } else if (slot == PIN_CHANGE_SLOT) {
            AccountStatus status = plugin.getAccountStatus(player.getName());
            if (!status.found()) {
                sendGuiMessage(player, "messages.player-settings-account-not-found", true);
                return;
            }
            if (!status.pinSet()) {
                sendGuiMessage(player, "messages.pin-not-set", true);
                return;
            }
            switchingScreens.add(player.getUniqueId());
            inventoryHandler.restore(player);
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
            refreshWithFeedback(player, Screen.TWO_FACTOR, () -> openTwoFactorManagement(player));
        } else if (slot == TWO_FACTOR_ACTION_SLOT) {
            boolean enabled = plugin.hasTwoFactorEnabled(player.getUniqueId());
            switchingScreens.add(player.getUniqueId());
            inventoryHandler.restore(player);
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

    private void handleRecoveryClick(Player player, int slot) {
        if (slot == RECOVERY_BACK_SLOT) {
            openMain(player);
        } else if (slot == RECOVERY_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == RECOVERY_REFRESH_SLOT) {
            refreshWithFeedback(player, Screen.RECOVERY, () -> openRecoveryManagement(player));
        } else if (slot == RECOVERY_STATUS_SLOT) {
            plugin.playConfiguredSound(player, "sounds.player-settings-refresh");
            openRecoveryManagement(player);
        } else if (slot == RECOVERY_QUESTION_SLOT) {
            if (!recoveryFeatureEnabled(player, "recovery.security-questions.enabled", "messages.security-question-disabled")) return;
            long remaining = plugin.getSecurityCooldownRemainingMillis(player, "security-question-change");
            if (remaining > 0L) {
                sendSecurityCooldown(player, remaining);
                return;
            }
            openRecoveryConfirmation(player, RecoveryAction.SECURITY_QUESTION);
        } else if (slot == RECOVERY_METHOD_SLOT) {
            if (!recoveryFeatureEnabled(player, null, "messages.recovery-gui-system-disabled")) return;
            openRecoveryMethodSelection(player);
        } else if (slot == RECOVERY_BACKUP_CODES_SLOT) {
            if (!recoveryFeatureEnabled(player, "recovery.backup-codes.enabled", "messages.backup-codes-disabled")) return;
            long remaining = plugin.getSecurityCooldownRemainingMillis(player, "backup-code-generate");
            if (remaining > 0L) {
                sendSecurityCooldown(player, remaining);
                return;
            }
            openRecoveryConfirmation(player, RecoveryAction.BACKUP_CODES);
        }
    }

    private void handleRecoveryMethodClick(Player player, int slot) {
        if (slot == RECOVERY_METHOD_BACK_SLOT) {
            openRecoveryManagement(player);
        } else if (slot == RECOVERY_METHOD_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == RECOVERY_METHOD_REFRESH_SLOT) {
            refreshWithFeedback(player, Screen.RECOVERY_METHOD, () -> openRecoveryMethodSelection(player));
        } else if (slot == RECOVERY_METHOD_STATUS_SLOT) {
            openRecoveryMethodSelection(player);
        } else if (slot == RECOVERY_METHOD_QUESTION_SLOT) {
            prepareRecoveryMethodChange(player, "question");
        } else if (slot == RECOVERY_METHOD_BACKUP_SLOT) {
            prepareRecoveryMethodChange(player, "backup-code");
        }
    }

    private void prepareRecoveryMethodChange(Player player, String method) {
        if (!recoveryFeatureEnabled(player, null, "messages.recovery-gui-system-disabled")) return;
        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
            return;
        }
        boolean question = method.equals("question");
        boolean featureEnabled = plugin.getConfig().getBoolean(
                question ? "recovery.security-questions.enabled" : "recovery.backup-codes.enabled", true);
        boolean available = featureEnabled && (question ? status.securityQuestionSet() : status.backupCodeCount() > 0);
        if (!available) {
            sendGuiMessage(player, question
                    ? "messages.recovery-gui-method-question-unavailable"
                    : "messages.recovery-gui-method-backup-unavailable", true);
            return;
        }
        if (status.recoveryMethod().equalsIgnoreCase(method)) {
            sendGuiMessage(player, "messages.recovery-gui-method-already-selected", true,
                    Map.of("method", method));
            return;
        }
        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "recovery-method-change");
        if (remaining > 0L) {
            sendSecurityCooldown(player, remaining);
            return;
        }
        openRecoveryConfirmation(player, question
                ? RecoveryAction.METHOD_QUESTION
                : RecoveryAction.METHOD_BACKUP);
    }

    private void handleRecoveryConfirmationClick(Player player, int slot, String context) {
        RecoveryAction action;
        try {
            action = RecoveryAction.valueOf(context);
        } catch (IllegalArgumentException ignored) {
            openRecoveryManagement(player);
            return;
        }

        if (slot == CONFIRM_CLOSE_SLOT) {
            player.closeInventory();
        } else if (slot == CONFIRM_CANCEL_SLOT || slot == CONFIRM_BACK_SLOT) {
            openConfirmationOrigin(player, action);
        } else if (slot == CONFIRM_ACCEPT_SLOT) {
            switch (action) {
                case SECURITY_QUESTION -> startSecurityQuestionInput(player);
                case BACKUP_CODES -> generateBackupCodesFromGui(player);
                case METHOD_QUESTION -> applyRecoveryMethod(player, "question");
                case METHOD_BACKUP -> applyRecoveryMethod(player, "backup-code");
            }
        }
    }

    private void openConfirmationOrigin(Player player, RecoveryAction action) {
        if (action == RecoveryAction.METHOD_QUESTION || action == RecoveryAction.METHOD_BACKUP) {
            openRecoveryMethodSelection(player);
        } else {
            openRecoveryManagement(player);
        }
    }

    private void startSecurityQuestionInput(Player player) {
        if (!recoveryFeatureEnabled(player, "recovery.security-questions.enabled", "messages.security-question-disabled")) return;
        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "security-question-change");
        if (remaining > 0L) {
            sendSecurityCooldown(player, remaining);
            openRecoveryManagement(player);
            return;
        }
        if (plugin.getChatInputManager().hasSession(player)) {
            sendGuiMessage(player, "messages.chat-input-already-active", true);
            openRecoveryManagement(player);
            return;
        }

        AethelGuard.SecurityQuestion question = plugin.createPendingSecurityQuestion(player);
        Runnable returnToGui = () -> {
            plugin.clearPendingSecurityQuestion(player.getUniqueId());
            if (player.isOnline()) openRecoveryManagement(player);
        };
        switchingScreens.add(player.getUniqueId());
        inventoryHandler.restore(player);
        player.closeInventory();
        boolean started = plugin.getChatInputManager().start(player, recoveryInputOptions(
                () -> {
                    sendGuiMessage(player, "messages.recovery-gui-question-input-question", true,
                            Map.of("question", question.text()));
                    sendGuiMessage(player, "messages.recovery-gui-question-input-prompt", true);
                    sendGuiMessage(player, "messages.recovery-gui-input-controls", true);
                },
                input -> {
                    if (input.isBlank() || input.length() > 256) {
                        sendGuiMessage(player, "messages.recovery-gui-question-input-invalid", true);
                        sendGuiMessage(player, "messages.recovery-gui-question-input-prompt", true);
                        return;
                    }
                    if (!plugin.confirmSecurityQuestion(player, input)) {
                        sendGuiMessage(player, "messages.recovery-gui-question-save-error", true);
                        sendGuiMessage(player, "messages.recovery-gui-question-input-prompt", true);
                        return;
                    }
                    plugin.markSecurityCooldown(player, "security-question-change");
                    plugin.getChatInputManager().complete(player);
                    sendGuiMessage(player, "messages.security-question-saved", true);
                    plugin.playConfiguredSound(player, "sounds.player-settings-confirm");
                    if (player.isOnline()) openRecoveryManagement(player);
                },
                returnToGui
        ));
        if (!started) {
            plugin.clearPendingSecurityQuestion(player.getUniqueId());
            if (player.isOnline()) openRecoveryManagement(player);
        }
    }

    private ChatInputManager.ChatInputOptions recoveryInputOptions(
            Runnable prompt, java.util.function.Consumer<String> onInput, Runnable returnToGui) {
        Set<String> cancelWords = new HashSet<>(
                plugin.getGuiConfig().getStringList("player-settings.recovery-input.cancel-words"));
        if (cancelWords.isEmpty()) {
            cancelWords.addAll(Set.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri"));
        }
        return new ChatInputManager.ChatInputOptions(
                prompt,
                cancelWords,
                Math.max(0, plugin.getGuiConfig().getInt("player-settings.recovery-input.clear-chat-lines", 80)),
                Math.max(0, plugin.getGuiConfig().getInt("player-settings.recovery-input.timeout-seconds", 60)),
                plugin.getGuiConfig().getBoolean("player-settings.recovery-input.hide-incoming-chat", true),
                plugin.getGuiConfig().getBoolean("player-settings.recovery-input.block-commands", true),
                "messages.recovery-gui-input-timeout",
                "messages.chat-input-command-blocked",
                onInput,
                returnToGui,
                returnToGui
        );
    }

    private void applyRecoveryMethod(Player player, String method) {
        AccountStatus status = plugin.getAccountStatus(player.getName());
        if (!status.found()) {
            sendGuiMessage(player, "messages.player-settings-account-not-found", true);
            openRecoveryManagement(player);
            return;
        }
        boolean question = method.equals("question");
        boolean available = plugin.getConfig().getBoolean("recovery.enabled", true)
                && plugin.getConfig().getBoolean(question
                        ? "recovery.security-questions.enabled"
                        : "recovery.backup-codes.enabled", true)
                && (question ? status.securityQuestionSet() : status.backupCodeCount() > 0);
        if (!available) {
            sendGuiMessage(player, question
                    ? "messages.recovery-gui-method-question-unavailable"
                    : "messages.recovery-gui-method-backup-unavailable", true);
            openRecoveryMethodSelection(player);
            return;
        }
        if (status.recoveryMethod().equalsIgnoreCase(method)) {
            sendGuiMessage(player, "messages.recovery-gui-method-already-selected", true,
                    Map.of("method", method));
            openRecoveryMethodSelection(player);
            return;
        }
        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "recovery-method-change");
        if (remaining > 0L) {
            sendSecurityCooldown(player, remaining);
            openRecoveryMethodSelection(player);
            return;
        }
        if (plugin.setRecoveryMethod(player.getUniqueId(), method)) {
            plugin.markSecurityCooldown(player, "recovery-method-change");
            plugin.sendMessage(player, "messages.recovery-method-set", true, Map.of("method", method));
            plugin.playConfiguredSound(player, "sounds.player-settings-confirm");
            openRecoveryManagement(player);
        } else {
            sendGuiMessage(player, "messages.recovery-method-error", true);
            openRecoveryMethodSelection(player);
        }
    }

    private void generateBackupCodesFromGui(Player player) {
        if (!recoveryFeatureEnabled(player, "recovery.backup-codes.enabled", "messages.backup-codes-disabled")) return;
        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "backup-code-generate");
        if (remaining > 0L) {
            sendSecurityCooldown(player, remaining);
            openRecoveryManagement(player);
            return;
        }
        switchingScreens.add(player.getUniqueId());
        inventoryHandler.restore(player);
        player.closeInventory();
        int clearLines = Math.max(0,
                plugin.getGuiConfig().getInt("player-settings.recovery-input.clear-chat-lines", 80));
        for (int i = 0; i < clearLines; i++) {
            player.sendMessage("");
        }
        List<String> codes = plugin.generateBackupCodes(player);
        if (codes.isEmpty()) {
            sendGuiMessage(player, "messages.backup-codes-error", true);
            if (player.isOnline()) openRecoveryManagement(player);
            return;
        }
        plugin.markSecurityCooldown(player, "backup-code-generate");
        sendGuiMessage(player, "messages.backup-codes-generated", true,
                Map.of("codes", String.join(", ", codes)));
        sendGuiMessage(player, "messages.recovery-gui-backup-generated-help", true);
        plugin.playConfiguredSound(player, "sounds.player-settings-confirm");
    }

    private boolean recoveryFeatureEnabled(Player player, String featurePath, String disabledMessagePath) {
        if (!plugin.getConfig().getBoolean("recovery.enabled", true)
                || (featurePath != null && !plugin.getConfig().getBoolean(featurePath, true))) {
            sendGuiMessage(player, disabledMessagePath, true);
            return false;
        }
        return true;
    }

    private void sendSecurityCooldown(Player player, long remaining) {
        sendGuiMessage(player, "messages.security-cooldown-active", true,
                Map.of("time", plugin.formatDuration(remaining)));
    }

    private void sendGuiMessage(Player player, String messagePath, boolean addPrefix) {
        sendGuiMessage(player, messagePath, addPrefix, Map.of());
    }

    private void sendGuiMessage(Player player, String messagePath, boolean addPrefix,
                                Map<String, String> placeholders) {
        boolean shown = showErrorFeedback(player, messagePath, placeholders);
        if (shown) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    showErrorFeedback(player, messagePath, placeholders);
                }
            });
        }
        if (!shown || !plugin.getGuiConfig().getBoolean(
                "player-settings.error-feedback.suppress-chat-when-shown", true)) {
            plugin.sendMessage(player, messagePath, addPrefix, placeholders);
        }
    }

    private boolean showErrorFeedback(Player player, String messagePath, Map<String, String> placeholders) {
        if (!plugin.getGuiConfig().getBoolean("player-settings.error-feedback.enabled", true)) {
            return false;
        }
        Inventory inventory = player.getOpenInventory().getTopInventory();
        if (!(inventory.getHolder() instanceof SettingsHolder holder)
                || !holder.uuid().equals(player.getUniqueId())) {
            return false;
        }

        ItemStack filler = item(
                material("items.filler-material", Material.BLACK_STAINED_GLASS_PANE),
                "messages.player-settings-filler",
                List.of()
        );
        ItemStack feedback = customNamedItem(
                material("error-feedback.fill-material", Material.RED_STAINED_GLASS_PANE),
                errorFeedbackName(messagePath, placeholders),
                List.of()
        );
        Map<Integer, ItemStack> originalFillers = new HashMap<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current != null && current.isSimilar(filler)) {
                originalFillers.put(slot, current.clone());
                inventory.setItem(slot, feedback);
            }
        }
        if (originalFillers.isEmpty()) return false;

        cancelRefreshFeedback(player.getUniqueId());
        double configuredSeconds = plugin.getGuiConfig().getDouble(
                "player-settings.error-feedback.duration-seconds", 2.0);
        double clampedSeconds = Math.max(0.1, Math.min(10.0, configuredSeconds));
        long durationTicks = Math.max(1L, Math.round(clampedSeconds * 20.0));
        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            refreshFeedbackTasks.remove(player.getUniqueId());
            if (!player.isOnline()
                    || !player.getOpenInventory().getTopInventory().equals(inventory)) {
                return;
            }
            for (Map.Entry<Integer, ItemStack> entry : originalFillers.entrySet()) {
                ItemStack current = inventory.getItem(entry.getKey());
                if (current != null && current.isSimilar(feedback)) {
                    inventory.setItem(entry.getKey(), entry.getValue());
                }
            }
        }, durationTicks);
        refreshFeedbackTasks.put(player.getUniqueId(), task);
        return true;
    }

    private Component errorFeedbackName(String messagePath, Map<String, String> placeholders) {
        String mode = plugin.getGuiConfig().getString("player-settings.error-feedback.mode", "MESSAGE");
        if (mode != null && mode.equalsIgnoreCase("CUSTOM")) {
            return component(plugin.getGuiConfig().getString(
                    "player-settings.error-feedback.custom-title",
                    "<red>Action unavailable"), Map.of());
        }
        return line(messagePath, placeholders);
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

    private ItemStack recoveryBackItem() {
        return item(
                material("items.back-material", Material.ARROW),
                "messages.player-settings-back-name",
                List.of(line("messages.recovery-gui-back-lore", Map.of()))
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

    private ItemStack customNamedItem(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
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

    private void refreshWithFeedback(Player player, Screen screen, Runnable refreshAction) {
        plugin.playConfiguredSound(player, "sounds.player-settings-refresh");
        refreshAction.run();
        showRefreshFeedback(player, screen);
    }

    private void showRefreshFeedback(Player player, Screen screen) {
        String screenKey = refreshFeedbackScreenKey(screen);
        if (screenKey == null) return;

        boolean mainEnabled = plugin.getGuiConfig().getBoolean(
                "player-settings.refresh-feedback.main.enabled", true);
        String settingsPath = mainEnabled
                ? "refresh-feedback.main"
                : "refresh-feedback.guis." + screenKey;
        if (!mainEnabled && !plugin.getGuiConfig().getBoolean(
                "player-settings." + settingsPath + ".enabled", false)) {
            return;
        }

        Inventory inventory = player.getOpenInventory().getTopInventory();
        if (!(inventory.getHolder() instanceof SettingsHolder holder)
                || holder.screen() != screen
                || !holder.uuid().equals(player.getUniqueId())) {
            return;
        }

        ItemStack filler = item(
                material("items.filler-material", Material.BLACK_STAINED_GLASS_PANE),
                "messages.player-settings-filler",
                List.of()
        );
        Material feedbackMaterial = material(
                settingsPath + ".fill-material", Material.LIME_STAINED_GLASS_PANE);
        ItemStack feedback = item(
                feedbackMaterial,
                "messages.player-settings-refresh-feedback-name",
                List.of(line("messages.player-settings-refresh-feedback-lore", Map.of()))
        );
        Map<Integer, ItemStack> originalFillers = new HashMap<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current != null && current.isSimilar(filler)) {
                originalFillers.put(slot, current.clone());
                inventory.setItem(slot, feedback);
            }
        }
        if (originalFillers.isEmpty()) return;

        cancelRefreshFeedback(player.getUniqueId());
        double configuredSeconds = plugin.getGuiConfig().getDouble(
                "player-settings." + settingsPath + ".duration-seconds", 1.0);
        double clampedSeconds = Math.max(0.1, Math.min(10.0, configuredSeconds));
        long durationTicks = Math.max(1L, Math.round(clampedSeconds * 20.0));
        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            refreshFeedbackTasks.remove(player.getUniqueId());
            if (!player.isOnline()
                    || !player.getOpenInventory().getTopInventory().equals(inventory)) {
                return;
            }
            for (Map.Entry<Integer, ItemStack> entry : originalFillers.entrySet()) {
                ItemStack current = inventory.getItem(entry.getKey());
                if (current != null && current.isSimilar(feedback)) {
                    inventory.setItem(entry.getKey(), entry.getValue());
                }
            }
        }, durationTicks);
        refreshFeedbackTasks.put(player.getUniqueId(), task);
    }

    private String refreshFeedbackScreenKey(Screen screen) {
        return switch (screen) {
            case MAIN -> "account-menu";
            case PIN -> "pin-management";
            case TWO_FACTOR -> "two-factor";
            case RECOVERY -> "recovery-management";
            case RECOVERY_METHOD -> "recovery-method";
            case SESSION -> "session-management";
            default -> null;
        };
    }

    private void cancelRefreshFeedback(UUID uuid) {
        BukkitTask task = refreshFeedbackTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    private void openInventory(Player player, Inventory inventory) {
        cancelRefreshFeedback(player.getUniqueId());
        boolean switching = player.getOpenInventory().getTopInventory().getHolder() instanceof SettingsHolder;
        if (!switching
                && plugin.getGuiConfig().getBoolean("player-settings.inventory-hiding.enabled", true)
                && !inventoryHandler.hide(player)) {
            sendGuiMessage(player, "messages.player-settings-inventory-hide-error", true);
            return;
        }
        if (switching) {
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
        TWO_FACTOR,
        RECOVERY,
        SESSION,
        RECOVERY_METHOD,
        RECOVERY_CONFIRM
    }

    private enum RecoveryAction {
        SECURITY_QUESTION(
                "messages.recovery-gui-confirm-question-warning-name",
                "messages.recovery-gui-confirm-question-warning-lore",
                "messages.recovery-gui-confirm-question-info-name",
                "messages.recovery-gui-confirm-question-info-lore"
        ),
        METHOD_QUESTION(
                "messages.recovery-gui-confirm-method-warning-name",
                "messages.recovery-gui-confirm-method-warning-lore",
                "messages.recovery-gui-method-question-name",
                "messages.recovery-gui-confirm-method-question-info"
        ),
        METHOD_BACKUP(
                "messages.recovery-gui-confirm-method-warning-name",
                "messages.recovery-gui-confirm-method-warning-lore",
                "messages.recovery-gui-method-backup-name",
                "messages.recovery-gui-confirm-method-backup-info"
        ),
        BACKUP_CODES(
                "messages.recovery-gui-confirm-backup-warning-name",
                "messages.recovery-gui-confirm-backup-warning-lore",
                "messages.recovery-gui-confirm-backup-info-name",
                "messages.recovery-gui-confirm-backup-info-lore"
        );

        private final String warningNamePath;
        private final String warningLorePath;
        private final String infoNamePath;
        private final String infoLorePath;

        RecoveryAction(String warningNamePath, String warningLorePath, String infoNamePath, String infoLorePath) {
            this.warningNamePath = warningNamePath;
            this.warningLorePath = warningLorePath;
            this.infoNamePath = infoNamePath;
            this.infoLorePath = infoLorePath;
        }

        private String warningNamePath() { return warningNamePath; }
        private String warningLorePath() { return warningLorePath; }
        private String infoNamePath() { return infoNamePath; }
        private String infoLorePath() { return infoLorePath; }
    }

    private record SettingsHolder(UUID uuid, Screen screen, String context) implements InventoryHolder {
        private SettingsHolder(UUID uuid, Screen screen) {
            this(uuid, screen, "");
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}

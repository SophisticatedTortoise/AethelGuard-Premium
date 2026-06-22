package me.aethelster.aethelguard;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.mindrot.jbcrypt.BCrypt;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PlayerPasswordCommand implements CommandExecutor {

    private final Aethelguard plugin;

    public PlayerPasswordCommand(Aethelguard plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getRawStringMessage("messages.only-players", false));
            return true;
        }

        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.change-password-auth-required", true);
            return true;
        }

        if (args.length < 3) {
            plugin.sendMessage(player, "messages.change-password-usage", true);
            return true;
        }

        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "changepassword");
        if (remaining > 0L) {
            plugin.sendMessage(player, "messages.security-cooldown-active", true,
                    java.util.Map.of("time", plugin.formatDuration(remaining)));
            return true;
        }

        if (!args[1].equals(args[2])) {
            plugin.sendMessage(player, "messages.passwords-dont-match", true);
            return true;
        }

        Aethelguard.PasswordPolicyResult passwordPolicy = plugin.validatePasswordPolicy(args[1], player.getName());
        if (!passwordPolicy.valid()) {
            plugin.sendMessage(player, passwordPolicy.messagePath(), true, passwordPolicy.placeholders());
            return true;
        }

        changePassword(player, args[0], args[1], () -> {
        });

        return true;
    }

    public void startGuiPasswordChange(Player player, Runnable returnToGui) {
        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.change-password-auth-required", true);
            return;
        }

        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "changepassword");
        if (remaining > 0L) {
            plugin.sendMessage(player, "messages.security-cooldown-active", true,
                    Map.of("time", plugin.formatDuration(remaining)));
            return;
        }

        PasswordChangeFlow flow = new PasswordChangeFlow(player, returnToGui == null ? () -> {
        } : returnToGui);
        flow.start();
    }

    public void startGuiPasswordCreate(Player player, Runnable returnToGui) {
        Runnable safeReturn = returnToGui == null ? () -> {
        } : returnToGui;
        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.change-password-auth-required", true);
            safeReturn.run();
            return;
        }
        if (plugin.isPasswordUsable(player.getUniqueId())) {
            plugin.sendMessage(player, "messages.password-create-already-usable", true);
            safeReturn.run();
            return;
        }
        if (!plugin.isPinEnabled() || !plugin.hasUsablePin(player.getUniqueId())) {
            plugin.sendMessage(player, "messages.password-create-pin-missing", true);
            safeReturn.run();
            return;
        }
        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "changepassword");
        if (remaining > 0L) {
            plugin.sendMessage(player, "messages.security-cooldown-active", true,
                    Map.of("time", plugin.formatDuration(remaining)));
            safeReturn.run();
            return;
        }
        new PasswordCreateFlow(player, safeReturn).start();
    }

    public void changePassword(Player player, String currentPassword, String newPassword, Runnable afterSuccess) {
        changePassword(player, currentPassword, newPassword, afterSuccess, () -> {
        });
    }

    public void changePassword(Player player, String currentPassword, String newPassword, Runnable afterSuccess, Runnable afterFailure) {
        UUID uuid = player.getUniqueId();
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            String storedHash = getStoredPassword(uuid);
            if (storedHash == null) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    sendIfOnline(player, "messages.not-registered");
                    if (player.isOnline()) afterFailure.run();
                });
                return;
            }

            if (!BCrypt.checkpw(currentPassword, storedHash)) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    sendIfOnline(player, "messages.change-password-wrong-current");
                    if (player.isOnline()) afterFailure.run();
                });
                return;
            }

            String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
            if (updatePassword(uuid, newHash)) {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    plugin.markSecurityCooldown(player, "changepassword");
                    plugin.sendMessage(player, "messages.change-password-success", true);
                    plugin.playConfiguredSound(player, "sounds.password-management-success");
                    afterSuccess.run();

                    if (plugin.getConfig().getBoolean("console-logging.log-auth-state-changes", true)) {
                        plugin.logInfo(
                                player.getName() + " kendi şifresini değiştirdi.",
                                player.getName() + " changed their own password."
                        );
                    }
                });
            } else {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        plugin.sendMessage(player, "messages.change-password-error", true);
                        afterFailure.run();
                    }
                });
            }
        });
    }

    private String getStoredPassword(UUID playerUuid) {
        String uuid = playerUuid.toString();
        if (!plugin.getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(plugin.getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return null;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            String hash = config.getString("password.hash");
            if (hash != null && !hash.isBlank()) {
                return hash;
            }
            if (config.isString("password")) {
                String legacyHash = config.getString("password");
                if (legacyHash != null && !legacyHash.isBlank()) {
                    config.set("password.hash", legacyHash);
                    try {
                        config.save(userFile);
                    } catch (IOException ignored) {
                    }
                }
                return legacyHash;
            }
            return null;
        }

        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) return null;
            try (PreparedStatement ps = conn.prepareStatement("SELECT password FROM " + plugin.getAuthTableName() + " WHERE uuid = ?;")) {
                ps.setString(1, uuid);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getString("password");
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    private boolean updatePassword(UUID playerUuid, String hash) {
        String uuid = playerUuid.toString();
        if (!plugin.getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(plugin.getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return false;

            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            config.set("password.hash", hash);
            config.set("password.usable", true);
            config.set("security.last-password-change", plugin.formatDate(new Date()));
            try {
                config.save(userFile);
                return true;
            } catch (IOException ignored) {
                return false;
            }
        }

        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement ps = conn.prepareStatement("UPDATE " + plugin.getAuthTableName() + " SET password = ?, password_usable = TRUE WHERE uuid = ?;")) {
                ps.setString(1, hash);
                ps.setString(2, uuid);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException ignored) {
            return false;
        }
    }

    private void sendIfOnline(Player player, String messagePath) {
        if (player.isOnline()) {
            plugin.sendMessage(player, messagePath, true);
        }
    }

    private final class PasswordCreateFlow {
        private final Player player;
        private final Runnable returnToGui;
        private String newPassword;
        private int failedPinAttempts;
        private boolean checkingPin;

        private PasswordCreateFlow(Player player, Runnable returnToGui) {
            this.player = player;
            this.returnToGui = returnToGui;
        }

        private void start() {
            if (plugin.isPinGuiEnabled()) {
                boolean opened = plugin.openPinGuiForPasswordCreation(
                        player, this::startNewPasswordInput, returnToGui);
                if (!opened) {
                    plugin.sendMessage(player, "messages.password-create-pin-gui-error", true);
                    returnToGui.run();
                }
                return;
            }
            startPinChatInput();
        }

        private void startPinChatInput() {
            plugin.getChatInputManager().start(player,
                    options("messages.password-create-input-pin", this::readPin));
        }

        private void readPin(String input) {
            if (checkingPin) return;
            if (input.isBlank()) {
                plugin.sendMessage(player, "messages.password-create-input-pin", true);
                return;
            }
            checkingPin = true;
            UUID uuid = player.getUniqueId();
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
                String hash = plugin.getPinHash(uuid);
                boolean valid = plugin.isUsableBcryptHash(hash) && BCrypt.checkpw(input, hash);
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    checkingPin = false;
                    if (!player.isOnline()) return;
                    if (valid) {
                        plugin.getChatInputManager().complete(player);
                        startNewPasswordInput();
                        return;
                    }
                    failedPinAttempts++;
                    int maxAttempts = Math.min(99, plugin.getPinWrongMaxAttempts());
                    if (failedPinAttempts >= maxAttempts) {
                        plugin.getChatInputManager().complete(player);
                        plugin.sendMessage(player, "messages.password-create-pin-attempts-exhausted", true);
                        returnToGui.run();
                        return;
                    }
                    plugin.sendMessage(player, "messages.password-create-pin-invalid", true,
                            Map.of("remaining", String.valueOf(maxAttempts - failedPinAttempts)));
                    plugin.sendMessage(player, "messages.password-create-input-pin", true);
                });
            });
        }

        private void startNewPasswordInput() {
            plugin.getChatInputManager().start(player,
                    options("messages.password-create-input-new", this::readNewPassword));
        }

        private void readNewPassword(String input) {
            if (input.isBlank()) {
                plugin.sendMessage(player, "messages.password-create-input-new", true);
                return;
            }
            Aethelguard.PasswordPolicyResult passwordPolicy = plugin.validatePasswordPolicy(input, player.getName());
            if (!passwordPolicy.valid()) {
                plugin.sendMessage(player, passwordPolicy.messagePath(), true, passwordPolicy.placeholders());
                plugin.sendMessage(player, "messages.password-create-input-new", true);
                return;
            }
            newPassword = input;
            plugin.getChatInputManager().complete(player);
            plugin.getChatInputManager().start(player,
                    options("messages.password-create-input-confirm", this::readConfirmation));
        }

        private void readConfirmation(String input) {
            if (!newPassword.equals(input)) {
                plugin.sendMessage(player, "messages.passwords-dont-match", true);
                newPassword = null;
                plugin.getChatInputManager().complete(player);
                startNewPasswordInput();
                return;
            }
            plugin.getChatInputManager().complete(player);
            createPassword();
        }

        private void createPassword() {
            UUID uuid = player.getUniqueId();
            String password = newPassword;
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
                boolean updated = plugin.updateAccountPassword(uuid, BCrypt.hashpw(password, BCrypt.gensalt()));
                boolean modeUpdated = updated && plugin.setAuthMode(uuid, "PASSWORD");
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (!player.isOnline()) return;
                    if (!updated) {
                        plugin.sendMessage(player, "messages.password-create-error", true);
                        returnToGui.run();
                        return;
                    }
                    plugin.markSecurityCooldown(player, "changepassword");
                    plugin.sendMessage(player, modeUpdated
                            ? "messages.password-create-success"
                            : "messages.password-create-success-mode-warning", true);
                    plugin.playConfiguredSound(player, "sounds.password-management-success");
                    if (plugin.getConfig().getBoolean("console-logging.log-auth-state-changes", true)) {
                        plugin.logInfo(
                                player.getName() + " PIN dogrulamasiyla sifre olusturdu.",
                                player.getName() + " created a password after PIN verification."
                        );
                    }
                    returnToGui.run();
                });
            });
        }

        private ChatInputManager.ChatInputOptions options(
                String promptPath, java.util.function.Consumer<String> onInput) {
            return new ChatInputManager.ChatInputOptions(
                    () -> plugin.sendMessage(player, promptPath, true),
                    cancelWords(),
                    Math.max(0, plugin.getGuiConfig().getInt("player-settings.password-input.clear-chat-lines", 80)),
                    Math.max(0, plugin.getGuiConfig().getInt("player-settings.password-input.timeout-seconds", 60)),
                    plugin.getGuiConfig().getBoolean("player-settings.password-input.hide-incoming-chat", true),
                    plugin.getGuiConfig().getBoolean("player-settings.password-input.block-commands", true),
                    "messages.password-create-input-timeout",
                    "messages.chat-input-command-blocked",
                    onInput,
                    returnToGui,
                    returnToGui
            );
        }

        private Set<String> cancelWords() {
            Set<String> words = new java.util.HashSet<>(
                    plugin.getGuiConfig().getStringList("player-settings.password-input.cancel-words"));
            if (words.isEmpty()) {
                words.addAll(Set.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri"));
            }
            return words;
        }
    }

    private final class PasswordChangeFlow {
        private final Player player;
        private final Runnable returnToGui;
        private String currentPassword;
        private String newPassword;

        private PasswordChangeFlow(Player player, Runnable returnToGui) {
            this.player = player;
            this.returnToGui = returnToGui;
        }

        private void start() {
            plugin.getChatInputManager().start(player, options("messages.password-gui-input-current", this::readCurrentPassword));
        }

        private void readCurrentPassword(String input) {
            if (input.isBlank()) {
                plugin.sendMessage(player, "messages.password-gui-input-current", true);
                return;
            }
            currentPassword = input;
            plugin.getChatInputManager().complete(player);
            plugin.getChatInputManager().start(player, options("messages.password-gui-input-new", this::readNewPassword));
        }

        private void readNewPassword(String input) {
            if (input.isBlank()) {
                plugin.sendMessage(player, "messages.password-gui-input-new", true);
                return;
            }

            Aethelguard.PasswordPolicyResult passwordPolicy = plugin.validatePasswordPolicy(input, player.getName());
            if (!passwordPolicy.valid()) {
                plugin.sendMessage(player, passwordPolicy.messagePath(), true, passwordPolicy.placeholders());
                plugin.sendMessage(player, "messages.password-gui-input-new", true);
                return;
            }

            newPassword = input;
            plugin.getChatInputManager().complete(player);
            plugin.getChatInputManager().start(player, options("messages.password-gui-input-confirm", this::readConfirmation));
        }

        private void readConfirmation(String input) {
            if (!newPassword.equals(input)) {
                plugin.sendMessage(player, "messages.passwords-dont-match", true);
                newPassword = null;
                plugin.getChatInputManager().complete(player);
                plugin.getChatInputManager().start(player, options("messages.password-gui-input-new", this::readNewPassword));
                return;
            }

            plugin.getChatInputManager().complete(player);
            changePassword(player, currentPassword, newPassword, returnToGui, returnToGui);
        }

        private ChatInputManager.ChatInputOptions options(String promptPath, java.util.function.Consumer<String> onInput) {
            return new ChatInputManager.ChatInputOptions(
                    () -> plugin.sendMessage(player, promptPath, true),
                    cancelWords(),
                    Math.max(0, plugin.getGuiConfig().getInt("player-settings.password-input.clear-chat-lines", 80)),
                    Math.max(0, plugin.getGuiConfig().getInt("player-settings.password-input.timeout-seconds", 60)),
                    plugin.getGuiConfig().getBoolean("player-settings.password-input.hide-incoming-chat", true),
                    plugin.getGuiConfig().getBoolean("player-settings.password-input.block-commands", true),
                    "messages.password-gui-input-timeout",
                    "messages.chat-input-command-blocked",
                    onInput,
                    returnToGui,
                    returnToGui
            );
        }

        private Set<String> cancelWords() {
            Set<String> words = new java.util.HashSet<>(plugin.getGuiConfig().getStringList("player-settings.password-input.cancel-words"));
            if (words.isEmpty()) {
                words.addAll(Set.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri"));
            }
            return words;
        }
    }
}

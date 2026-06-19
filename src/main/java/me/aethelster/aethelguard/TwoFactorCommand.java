package me.aethelster.aethelguard;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class TwoFactorCommand implements CommandExecutor {

    private final Aethelguard plugin;

    public TwoFactorCommand(Aethelguard plugin) {
        this.plugin = plugin;
    }

    public boolean startGuiSetup(Player player, Runnable returnToGui) {
        if (!canManageFromGui(player)) return false;
        if (plugin.getChatInputManager().hasSession(player)) {
            plugin.sendMessage(player, "messages.chat-input-already-active", true);
            return false;
        }
        if (plugin.isTwoFactorEnabled(player)) {
            plugin.sendMessage(player, "messages.two-factor-gui-already-enabled", true);
            return false;
        }
        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "two-factor-setup");
        if (remaining > 0L) {
            sendCooldown(player, remaining);
            return false;
        }

        String secret = plugin.createPendingTwoFactorSetup(player);
        String qrUrl = plugin.createTwoFactorQrUrl(player, secret);
        Runnable cancelSetup = () -> {
            plugin.clearPendingTwoFactorSetup(player.getUniqueId());
            returnToGui.run();
        };
        boolean started = startGuiInput(
                player,
                () -> {
                    plugin.sendMessage(player, "messages.two-factor-gui-setup-start", true,
                            Map.of("secret", secret, "qr_url", qrUrl));
                    plugin.sendMessage(player, "messages.two-factor-gui-input-setup", true);
                    plugin.sendMessage(player, "messages.two-factor-gui-input-controls", true);
                },
                input -> {
                    if (!plugin.confirmTwoFactorSetup(player, input)) {
                        plugin.sendMessage(player, "messages.two-factor-gui-input-setup", true);
                        plugin.sendMessage(player, "messages.two-factor-gui-input-controls", true);
                        return;
                    }
                    finishGuiInput(player, returnToGui);
                },
                cancelSetup
        );
        if (!started) {
            plugin.clearPendingTwoFactorSetup(player.getUniqueId());
        }
        return started;
    }

    public boolean startGuiDisable(Player player, Runnable returnToGui) {
        if (!canManageFromGui(player)) return false;
        if (!plugin.isTwoFactorEnabled(player)) {
            plugin.sendMessage(player, "messages.two-factor-gui-already-disabled", true);
            return false;
        }
        long remaining = plugin.getSecurityCooldownRemainingMillis(player, "two-factor-disable");
        if (remaining > 0L) {
            sendCooldown(player, remaining);
            return false;
        }

        return startGuiInput(
                player,
                () -> {
                    plugin.sendMessage(player, "messages.two-factor-gui-input-disable", true);
                    plugin.sendMessage(player, "messages.two-factor-gui-input-controls", true);
                },
                input -> {
                    if (!plugin.disableTwoFactor(player, input)) {
                        plugin.sendMessage(player, "messages.two-factor-gui-input-disable", true);
                        plugin.sendMessage(player, "messages.two-factor-gui-input-controls", true);
                        return;
                    }
                    finishGuiInput(player, returnToGui);
                },
                returnToGui
        );
    }

    private boolean canManageFromGui(Player player) {
        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.two-factor-auth-required", true);
            return false;
        }
        if (!plugin.getConfig().getBoolean("auth-settings.two-factor.enabled", true)) {
            plugin.sendMessage(player, "messages.two-factor-gui-system-disabled", true);
            return false;
        }
        return true;
    }

    private boolean startGuiInput(Player player, Runnable prompt, Consumer<String> onInput, Runnable returnToGui) {
        return plugin.getChatInputManager().start(player, new ChatInputManager.ChatInputOptions(
                prompt,
                guiCancelWords(),
                Math.max(0, plugin.getGuiConfig().getInt("player-settings.two-factor-input.clear-chat-lines", 80)),
                Math.max(0, plugin.getGuiConfig().getInt("player-settings.two-factor-input.timeout-seconds", 60)),
                plugin.getGuiConfig().getBoolean("player-settings.two-factor-input.hide-incoming-chat", true),
                plugin.getGuiConfig().getBoolean("player-settings.two-factor-input.block-commands", true),
                "messages.two-factor-gui-input-timeout",
                "messages.chat-input-command-blocked",
                onInput,
                returnToGui,
                returnToGui
        ));
    }

    private Set<String> guiCancelWords() {
        Set<String> words = new HashSet<>(plugin.getGuiConfig().getStringList("player-settings.two-factor-input.cancel-words"));
        if (words.isEmpty()) {
            words.addAll(Set.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri"));
        }
        return words;
    }

    private void finishGuiInput(Player player, Runnable returnToGui) {
        plugin.getChatInputManager().complete(player);
        if (player.isOnline()) {
            plugin.playConfiguredSound(player, "sounds.player-settings-confirm");
            returnToGui.run();
        }
    }

    private void sendCooldown(Player player, long remaining) {
        plugin.sendMessage(player, "messages.security-cooldown-active", true,
                Map.of("time", plugin.formatDuration(remaining)));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getRawStringMessage("messages.only-players", false));
            return true;
        }

        if (plugin.isWaitingTwoFactor(player)) {
            if (args.length < 1) {
                plugin.sendMessage(player, "messages.two-factor-login-usage", true);
                return true;
            }
            plugin.completeTwoFactorLogin(player, args[0]);
            return true;
        }

        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.two-factor-auth-required", true);
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            plugin.sendMessage(player, plugin.isTwoFactorEnabled(player)
                    ? "messages.two-factor-status-enabled"
                    : "messages.two-factor-status-disabled", true);
            return true;
        }

        if (args[0].equalsIgnoreCase("setup")) {
            long remaining = plugin.getSecurityCooldownRemainingMillis(player, "two-factor-setup");
            if (remaining > 0L) {
                plugin.sendMessage(player, "messages.security-cooldown-active", true,
                        java.util.Map.of("time", plugin.formatDuration(remaining)));
                return true;
            }
            String secret = plugin.createPendingTwoFactorSetup(player);
            plugin.sendMessage(player, "messages.two-factor-setup-start", true,
                    java.util.Map.of(
                            "secret", secret,
                            "qr_url", plugin.createTwoFactorQrUrl(player, secret)
                    ));
            return true;
        }

        if (args[0].equalsIgnoreCase("confirm")) {
            if (args.length < 2) {
                plugin.sendMessage(player, "messages.two-factor-confirm-usage", true);
                return true;
            }
            plugin.confirmTwoFactorSetup(player, args[1]);
            return true;
        }

        if (args[0].equalsIgnoreCase("disable")) {
            long remaining = plugin.getSecurityCooldownRemainingMillis(player, "two-factor-disable");
            if (remaining > 0L) {
                plugin.sendMessage(player, "messages.security-cooldown-active", true,
                        java.util.Map.of("time", plugin.formatDuration(remaining)));
                return true;
            }
            if (args.length < 2) {
                plugin.sendMessage(player, "messages.two-factor-disable-usage", true);
                return true;
            }
            plugin.disableTwoFactor(player, args[1]);
            return true;
        }

        plugin.sendMessage(player, "messages.two-factor-usage", true);
        return true;
    }
}

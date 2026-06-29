package me.aethelster.aethelguard;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PinGui implements Listener {
    private static final int SIZE = 45;
    private static final int PIN_LENGTH = 4;
    private static final int[] DISPLAY_SLOTS = {13, 14, 15, 16};
    private static final int ATTEMPT_LABEL_SLOT = 36;
    private static final int ATTEMPT_COLON_SLOT = 37;
    private static final int ATTEMPT_VALUE_START_SLOT = 38;
    private static final int TIME_VALUE_END_SLOT = 44;
    private static final Map<Integer, Integer> DIGIT_SLOTS = Map.of(
            0, 28,
            1, 0,
            2, 1,
            3, 2,
            4, 9,
            5, 10,
            6, 11,
            7, 18,
            8, 19,
            9, 20
    );
    private static final int CONFIRM_SLOT = 22;
    private static final int BACKSPACE_SLOT = 23;
    private static final int CLEAR_SLOT = 24;
    private static final int EXIT_SLOT = 25;
    private final AethelGuard plugin;
    private final PinCommand pinCommand;
    private final PlayerGuiInventoryHandler inventoryHandler;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<UUID, BukkitTask> updateTasks = new HashMap<>();
    private final Map<UUID, Integer> closeAttempts = new HashMap<>();
    private final Set<UUID> intentionalClose = new java.util.HashSet<>();

    public PinGui(AethelGuard plugin, PinCommand pinCommand,
                  PlayerGuiInventoryHandler inventoryHandler) {
        this.plugin = plugin;
        this.pinCommand = pinCommand;
        this.inventoryHandler = inventoryHandler;
    }

    public boolean openForCurrentState(Player player) {
        if (!plugin.isPinGuiEnabled()) return false;
        if (!plugin.isPinEnabled()) return false;
        if (plugin.isAuthenticated(player)) return false;
        if (plugin.isCaptchaRequired(player)) return false;
        if (plugin.isWaitingTwoFactor(player) || plugin.shouldSkipPasswordLoginForTwoFactor(player)) return false;

        UUID uuid = player.getUniqueId();
        if (plugin.isAccountRegistered(uuid)) {
            if (!plugin.getAuthMode(uuid).equals("PIN")) return false;
            if (!plugin.hasUsablePin(uuid)) return false;
            open(player, Mode.LOGIN, null);
            return true;
        }

        if (!plugin.shouldUsePinRegistration()) return false;
        open(player, Mode.SETUP, null);
        return true;
    }

    public boolean isOpen(Player player) {
        UUID uuid = player.getUniqueId();
        return sessions.containsKey(uuid)
                && player.getOpenInventory().getTopInventory().getHolder() instanceof PinGuiHolder holder
                && holder.uuid().equals(uuid);
    }

    public void openPreview(Player player, String themeName) {
        open(player, Mode.PREVIEW, themeName);
    }

    public boolean openPasswordCreationVerification(Player player, Runnable onSuccess, Runnable onCancel) {
        if (!plugin.isPinGuiEnabled() || !plugin.isPinEnabled()) return false;
        if (!plugin.isAuthenticated(player) || !plugin.hasUsablePin(player.getUniqueId())) return false;
        if (plugin.getGuiConfig().getBoolean("player-settings.inventory-hiding.enabled", true)
                && !inventoryHandler.hide(player)) return false;
        long timeoutSeconds = Math.max(10L, Math.min(300L,
                plugin.getGuiConfig().getLong("player-settings.password-input.timeout-seconds", 60L)));
        open(player, Mode.VERIFY_PASSWORD_CREATE, null, onSuccess, onCancel,
                System.currentTimeMillis() + timeoutSeconds * 1000L);
        return true;
    }

    public boolean showError(Player player) {
        UUID uuid = player.getUniqueId();
        Session session = sessions.get(uuid);
        if (session == null) return false;

        long errorDisplayTicks = plugin.getPinGuiInt("behavior.error-display-ticks", 100, 20, 600);
        session.fail(errorDisplayTicks * 50L);
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof PinGuiHolder holder
                && holder.uuid().equals(uuid)) {
            render(player.getOpenInventory().getTopInventory(), session, player);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Session current = sessions.get(uuid);
            if (current == null) return;
            current.clearError();
            current.clear();
            current.setSubmitting(false);
            if (player.isOnline()
                    && player.getOpenInventory().getTopInventory().getHolder() instanceof PinGuiHolder holder
                    && holder.uuid().equals(uuid)) {
                render(player.getOpenInventory().getTopInventory(), current, player);
            }
        }, errorDisplayTicks);
        return true;
    }

    public void closeForSuccess(Player player) {
        intentionalClose.add(player.getUniqueId());
        closeSession(player.getUniqueId());
        closeAttempts.remove(player.getUniqueId());
        player.closeInventory();
    }

    public void closePasswordCreationVerifications() {
        for (Map.Entry<UUID, Session> entry : List.copyOf(sessions.entrySet())) {
            if (entry.getValue().mode() != Mode.VERIFY_PASSWORD_CREATE) continue;
            Player player = plugin.getServer().getPlayer(entry.getKey());
            closeSession(entry.getKey());
            closeAttempts.remove(entry.getKey());
            if (player != null && player.isOnline()) {
                intentionalClose.add(entry.getKey());
                inventoryHandler.restore(player);
                player.closeInventory();
            }
        }
    }

    private void open(Player player, Mode mode, String themeOverride) {
        open(player, mode, themeOverride, null, null, 0L);
    }

    private void open(Player player, Mode mode, String themeOverride,
                      Runnable onSuccess, Runnable onCancel, long deadline) {
        Session session = new Session(mode, themeOverride, createDigitSlots(), onSuccess, onCancel, deadline);
        sessions.put(player.getUniqueId(), session);
        Inventory inventory = Bukkit.createInventory(new PinGuiHolder(player.getUniqueId()), SIZE,
                plugin.getRawStringMessage(titlePath(mode), false));
        render(inventory, session, player);
        player.openInventory(inventory);
        startUpdater(player);
        plugin.updateAuthBossBar(player);
        plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-open");
    }

    private String titlePath(Mode mode) {
        return switch (mode) {
            case LOGIN -> "messages.pin-gui-title-login";
            case SETUP -> "messages.pin-gui-title-setup";
            case PREVIEW -> "messages.pin-gui-title-preview";
            case VERIFY_PASSWORD_CREATE -> "messages.pin-gui-title-password-create";
        };
    }

    private void render(Inventory inventory, Session session, Player player) {
        Theme theme = Theme.resolve(plugin, session.themeOverride());
        ItemStack filler = session.hasError()
                ? namedItem(guiMaterial("items.error-material", Material.RED_STAINED_GLASS_PANE), "messages.pin-gui-error-digit")
                : namedItem(guiMaterial("items.filler-material", Material.BLACK_STAINED_GLASS_PANE), "messages.pin-gui-filler");
        for (int i = 0; i < inventory.getSize(); i++) {
            inventory.setItem(i, filler);
        }

        for (Map.Entry<Integer, Integer> entry : session.digitSlots().entrySet()) {
            inventory.setItem(entry.getValue(), headItem(theme.digits().get(entry.getKey()), "messages.pin-gui-digit", Map.of("digit", String.valueOf(entry.getKey()))));
        }

        if (session.input().length() > PIN_LENGTH) {
            session.trim(PIN_LENGTH);
        }
        for (int i = 0; i < DISPLAY_SLOTS.length; i++) {
            boolean filled = i < session.input().length();
            if (session.hasError()) {
                inventory.setItem(DISPLAY_SLOTS[i], namedItem(guiMaterial("items.error-material", Material.RED_STAINED_GLASS_PANE), "messages.pin-gui-error-digit"));
            } else if (!filled) {
                inventory.setItem(DISPLAY_SLOTS[i], namedItem(guiMaterial("items.empty-digit-material", Material.GRAY_STAINED_GLASS_PANE), "messages.pin-gui-empty-digit"));
            } else if (plugin.getPinGuiBoolean("hide-input", true)) {
                inventory.setItem(DISPLAY_SLOTS[i], headItem(theme.secret(), "messages.pin-gui-filled-digit", Map.of()));
            } else {
                int digit = Character.digit(session.input().charAt(i), 10);
                inventory.setItem(DISPLAY_SLOTS[i], headItem(theme.digits().get(digit), "messages.pin-gui-visible-digit", Map.of("digit", String.valueOf(digit))));
            }
        }

        boolean confirmActive = session.input().length() == PIN_LENGTH && !session.isSubmitting() && !session.hasError();
        if (confirmActive) {
            inventory.setItem(CONFIRM_SLOT, headItem(theme.confirm(), "messages.pin-gui-confirm", Map.of()));
        } else if (session.hasError()) {
            inventory.setItem(CONFIRM_SLOT, namedItem(guiMaterial("items.confirm-error-material", Material.RED_STAINED_GLASS_PANE), "messages.pin-gui-confirm-error"));
        } else {
            inventory.setItem(CONFIRM_SLOT, namedItem(guiMaterial("items.confirm-disabled-material", Material.GRAY_DYE), "messages.pin-gui-confirm-disabled"));
        }
        inventory.setItem(BACKSPACE_SLOT, headItem(theme.backspace(), "messages.pin-gui-backspace", Map.of()));
        inventory.setItem(CLEAR_SLOT, headItem(theme.clear(), "messages.pin-gui-clear", Map.of()));
        inventory.setItem(EXIT_SLOT, headItem(theme.exit(), "messages.pin-gui-exit", Map.of()));
        renderStatusRow(inventory, theme, session, player);

    }

    private Map<Integer, Integer> createDigitSlots() {
        Map<Integer, Integer> slots = new HashMap<>(DIGIT_SLOTS);
        if (!plugin.getPinGuiBoolean("randomize-numbers", false)) {
            return slots;
        }

        List<Integer> slotValues = new ArrayList<>(DIGIT_SLOTS.values());
        Collections.shuffle(slotValues);
        Map<Integer, Integer> randomized = new HashMap<>();
        for (int digit = 0; digit <= 9; digit++) {
            randomized.put(digit, slotValues.get(digit));
        }
        return randomized;
    }

    private void renderStatusRow(Inventory inventory, Theme theme, Session session, Player player) {
        inventory.setItem(ATTEMPT_LABEL_SLOT, headItem(theme.attemptLabel(), "messages.pin-gui-attempt-label", Map.of()));
        inventory.setItem(ATTEMPT_COLON_SLOT, headItem(theme.colon(), "messages.pin-gui-colon", Map.of()));

        int maxAttempts = Math.min(99, plugin.getPinWrongMaxAttempts());
        int usedAttempts = switch (session.mode()) {
            case LOGIN -> plugin.getWrongPinAttempts().getOrDefault(player.getUniqueId(), 0);
            case VERIFY_PASSWORD_CREATE -> session.failedAttempts();
            default -> 0;
        };
        int attempts = Math.max(0, Math.min(99, maxAttempts - usedAttempts));
        renderLeftNumber(inventory, theme, attempts, ATTEMPT_VALUE_START_SLOT, 2, "messages.pin-gui-attempt-value");

        int seconds = session.mode() == Mode.VERIFY_PASSWORD_CREATE
                ? session.remainingSeconds()
                : (int) Math.max(0, Math.min(999, plugin.getAuthTimeoutRemainingSeconds(player)));
        renderRightNumber(inventory, theme, seconds, TIME_VALUE_END_SLOT, 3, "messages.pin-gui-time-value");
    }

    private void renderLeftNumber(Inventory inventory, Theme theme, int value, int startSlot, int maxDigits, String messagePath) {
        String text = String.valueOf(Math.max(0, Math.min(value, maxDigits == 2 ? 99 : 999)));
        for (int i = 0; i < text.length(); i++) {
            int digit = Character.digit(text.charAt(i), 10);
            inventory.setItem(startSlot + i, headItem(theme.statusDigits().get(digit), messagePath, Map.of("value", text, "digit", String.valueOf(digit))));
        }
    }

    private void renderRightNumber(Inventory inventory, Theme theme, int value, int endSlot, int maxDigits, String messagePath) {
        String text = String.valueOf(Math.max(0, Math.min(value, maxDigits == 3 ? 999 : 99)));
        int startSlot = endSlot - text.length() + 1;
        for (int i = 0; i < text.length(); i++) {
            int digit = Character.digit(text.charAt(i), 10);
            inventory.setItem(startSlot + i, headItem(theme.statusDigits().get(digit), messagePath, Map.of("value", text, "digit", String.valueOf(digit))));
        }
    }

    private void startUpdater(Player player) {
        UUID uuid = player.getUniqueId();
        BukkitTask previous = updateTasks.remove(uuid);
        if (previous != null) {
            previous.cancel();
        }

        updateTasks.put(uuid, Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            Session session = sessions.get(uuid);
            if (!player.isOnline() || session == null) {
                closeSession(uuid);
                return;
            }
            if (session.mode() == Mode.VERIFY_PASSWORD_CREATE) {
                if (!plugin.isAuthenticated(player)) {
                    cancelPasswordCreationVerification(player, session, false, true);
                    return;
                }
                if (session.remainingSeconds() <= 0) {
                    cancelPasswordCreationVerification(player, session, true, true);
                    return;
                }
            } else if (plugin.isAuthenticated(player)) {
                closeSession(uuid);
                return;
            }
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof PinGuiHolder holder
                    && holder.uuid().equals(uuid)) {
                render(player.getOpenInventory().getTopInventory(), session, player);
            }
        }, 20L, plugin.getPinGuiInt("behavior.update-interval-ticks", 20, 5, 200)));
    }

    private void closeSession(UUID uuid) {
        sessions.remove(uuid);
        BukkitTask task = updateTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    private ItemStack namedItem(Material material, String messagePath) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMiniMessage().deserialize(plugin.getFormattedMessageString(messagePath, false)));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack headItem(String value, String messagePath, Map<String, String> placeholders) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof SkullMeta skullMeta) {
            CustomHeadUtil.applyTexture(skullMeta, value);
            skullMeta.displayName(plugin.getMiniMessage().deserialize(
                    applyPlaceholders(plugin.getFormattedMessageString(messagePath, false), placeholders)
            ));
            item.setItemMeta(skullMeta);
            return item;
        }
        return namedItem(guiMaterial("items.head-fallback-material", Material.STONE_BUTTON), messagePath);
    }

    private String applyPlaceholders(String text, Map<String, String> placeholders) {
        String result = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return result;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof PinGuiHolder holder)) return;
        if (!holder.uuid().equals(player.getUniqueId())) return;

        event.setCancelled(true);
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(event.getView().getTopInventory())) return;

        Session session = sessions.get(player.getUniqueId());
        if (session == null) return;

        int slot = event.getRawSlot();
        for (Map.Entry<Integer, Integer> entry : session.digitSlots().entrySet()) {
            if (entry.getValue() == slot) {
                appendDigit(player, event.getView().getTopInventory(), session, entry.getKey());
                return;
            }
        }

        if (slot == BACKSPACE_SLOT) {
            session.backspace();
            render(event.getView().getTopInventory(), session, player);
            return;
        }
        if (slot == CLEAR_SLOT) {
            session.clear();
            render(event.getView().getTopInventory(), session, player);
            return;
        }
        if (slot == EXIT_SLOT) {
            if (session.mode() == Mode.VERIFY_PASSWORD_CREATE) {
                cancelPasswordCreationVerification(player, session, false, true);
                return;
            }
            if (session.mode() == Mode.PREVIEW) {
                intentionalClose.add(player.getUniqueId());
                closeSession(player.getUniqueId());
                closeAttempts.remove(player.getUniqueId());
                player.closeInventory();
                plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-close");
                return;
            }
            if (plugin.getPinGuiBoolean("behavior.kick-on-exit", true)) {
                kickFromGui(player);
                return;
            }
            intentionalClose.add(player.getUniqueId());
            closeSession(player.getUniqueId());
            closeAttempts.remove(player.getUniqueId());
            player.closeInventory();
            plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-close");
            return;
        }
        if (slot == CONFIRM_SLOT) {
            confirm(player, event.getView().getTopInventory(), session);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof PinGuiHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof PinGuiHolder)) return;

        UUID uuid = player.getUniqueId();
        if (intentionalClose.remove(uuid)) return;
        Session session = sessions.get(uuid);
        if (session != null && session.mode() == Mode.VERIFY_PASSWORD_CREATE) {
            closeSession(uuid);
            closeAttempts.remove(uuid);
            inventoryHandler.restore(player);
            runLaterIfOnline(player, session.onCancel());
            return;
        }
        if ((session != null && session.mode() == Mode.PREVIEW)
                || plugin.isAuthenticated(player)
                || !plugin.getUnauthenticatedPlayers().contains(uuid)) {
            closeSession(uuid);
            return;
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline() && !plugin.isAuthenticated(player) && plugin.getUnauthenticatedPlayers().contains(uuid)) {
                int attempts = closeAttempts.getOrDefault(uuid, 0) + 1;
                closeAttempts.put(uuid, attempts);
                int maxCloses = plugin.getPinGuiInt("behavior.close-spam-max-attempts", 5, 1, 20);
                if (attempts >= maxCloses) {
                    intentionalClose.add(uuid);
                    closeSession(uuid);
                    closeAttempts.remove(uuid);
                    plugin.restorePreviousLocation(player);
                    plugin.restoreAuthInventory(player);
                    plugin.hideAuthBossBar(player);
                    player.kickPlayer(plugin.getRawStringMessage("messages.pin-gui-close-spam-kick", true));
                    return;
                }
                if (plugin.getPinGuiBoolean("behavior.reopen-on-close", true)) {
                    openForCurrentState(player);
                }
            }
        });
    }

    private void appendDigit(Player player, Inventory inventory, Session session, int digit) {
        if (session.isSubmitting() || session.hasError()) return;
        if (session.input().length() >= PIN_LENGTH) return;
        session.append(digit);
        render(inventory, session, player);
        plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-click");
    }

    private void confirm(Player player, Inventory inventory, Session session) {
        if (session.isSubmitting() || session.hasError()) return;
        if (session.input().length() != PIN_LENGTH) {
            plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-disabled-confirm");
            render(inventory, session, player);
            return;
        }

        String pin = session.input();
        if (session.mode() == Mode.SETUP) {
            AethelGuard.PinPolicyResult policy = plugin.validatePinPolicy(pin);
            if (!policy.valid()) {
                plugin.sendMessage(player, policy.messagePath(), true, policy.placeholders());
                plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-disabled-confirm");
                return;
            }
        }

        if (session.mode() == Mode.PREVIEW) {
            session.clear();
            render(inventory, session, player);
            plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-confirm");
            return;
        }

        if (session.mode() == Mode.VERIFY_PASSWORD_CREATE) {
            verifyPasswordCreationPin(player, inventory, session, pin);
            return;
        }

        session.setSubmitting(true);
        render(inventory, session, player);
        plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-confirm");

        if (session.mode() == Mode.LOGIN) {
            pinCommand.submitPinLogin(player, pin, true);
        } else {
            pinCommand.submitSetPin(player, pin, true);
        }
    }

    private void verifyPasswordCreationPin(Player player, Inventory inventory, Session session, String pin) {
        session.setSubmitting(true);
        render(inventory, session, player);
        plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-confirm");
        UUID uuid = player.getUniqueId();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String hash = plugin.getPinHash(uuid);
            boolean valid = plugin.isUsableBcryptHash(hash) && org.mindrot.jbcrypt.BCrypt.checkpw(pin, hash);
            Bukkit.getScheduler().runTask(plugin, () -> {
                Session current = sessions.get(uuid);
                if (current != session || !player.isOnline()) return;
                if (valid) {
                    Runnable success = session.onSuccess();
                    intentionalClose.add(uuid);
                    closeSession(uuid);
                    closeAttempts.remove(uuid);
                    inventoryHandler.restore(player);
                    player.closeInventory();
                    plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-success");
                    runLaterIfOnline(player, success);
                    return;
                }

                session.incrementFailedAttempts();
                int maxAttempts = Math.min(99, plugin.getPinWrongMaxAttempts());
                if (session.failedAttempts() >= maxAttempts) {
                    plugin.sendMessage(player, "messages.password-create-pin-attempts-exhausted", true);
                    cancelPasswordCreationVerification(player, session, false, true);
                    return;
                }
                plugin.sendMessage(player, "messages.password-create-pin-invalid", true,
                        Map.of("remaining", String.valueOf(maxAttempts - session.failedAttempts())));
                plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-wrong");
                showError(player);
            });
        });
    }

    private void cancelPasswordCreationVerification(Player player, Session session,
                                                    boolean timedOut, boolean closeInventory) {
        UUID uuid = player.getUniqueId();
        if (sessions.get(uuid) != session) return;
        Runnable cancel = session.onCancel();
        if (closeInventory) intentionalClose.add(uuid);
        closeSession(uuid);
        closeAttempts.remove(uuid);
        inventoryHandler.restore(player);
        if (closeInventory) player.closeInventory();
        if (timedOut) {
            plugin.sendMessage(player, "messages.password-create-pin-timeout", true);
        }
        runLaterIfOnline(player, cancel);
    }

    private void runLaterIfOnline(Player player, Runnable action) {
        if (action == null) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) action.run();
        });
    }

    private void kickFromGui(Player player) {
        UUID uuid = player.getUniqueId();
        intentionalClose.add(uuid);
        closeSession(uuid);
        closeAttempts.remove(uuid);
        plugin.playConfiguredSound(player, "auth-settings.sounds.pin-gui-close");
        plugin.restorePreviousLocation(player);
        plugin.restoreAuthInventory(player);
        plugin.hideAuthBossBar(player);
        player.kickPlayer(plugin.getRawStringMessage("messages.pin-gui-exit-kick", true));
    }

    private enum Mode {
        LOGIN,
        SETUP,
        PREVIEW,
        VERIFY_PASSWORD_CREATE
    }

    private static final class Session {
        private final Mode mode;
        private final String themeOverride;
        private final Map<Integer, Integer> digitSlots;
        private final Runnable onSuccess;
        private final Runnable onCancel;
        private final long deadline;
        private final StringBuilder input = new StringBuilder();
        private boolean submitting;
        private long errorUntil;
        private int failedAttempts;

        private Session(Mode mode, String themeOverride, Map<Integer, Integer> digitSlots,
                        Runnable onSuccess, Runnable onCancel, long deadline) {
            this.mode = mode;
            this.themeOverride = themeOverride;
            this.digitSlots = digitSlots;
            this.onSuccess = onSuccess;
            this.onCancel = onCancel;
            this.deadline = deadline;
        }

        private Mode mode() {
            return mode;
        }

        private String themeOverride() {
            return themeOverride;
        }

        private Map<Integer, Integer> digitSlots() {
            return digitSlots;
        }

        private Runnable onSuccess() {
            return onSuccess;
        }

        private Runnable onCancel() {
            return onCancel;
        }

        private int remainingSeconds() {
            if (deadline <= 0L) return 0;
            return (int) Math.max(0L, Math.min(999L,
                    (long) Math.ceil((deadline - System.currentTimeMillis()) / 1000.0)));
        }

        private int failedAttempts() {
            return failedAttempts;
        }

        private void incrementFailedAttempts() {
            failedAttempts++;
        }

        private String input() {
            return input.toString();
        }

        private boolean isSubmitting() {
            return submitting;
        }

        private void setSubmitting(boolean submitting) {
            this.submitting = submitting;
        }

        private boolean hasError() {
            return errorUntil > System.currentTimeMillis();
        }

        private void fail(long durationMillis) {
            this.errorUntil = System.currentTimeMillis() + durationMillis;
            this.submitting = false;
        }

        private void clearError() {
            this.errorUntil = 0L;
        }

        private void append(int digit) {
            input.append(digit);
        }

        private void backspace() {
            if (!input.isEmpty()) {
                input.deleteCharAt(input.length() - 1);
            }
        }

        private void clear() {
            input.setLength(0);
        }

        private void trim(int maxLength) {
            if (input.length() > maxLength) {
                input.setLength(maxLength);
            }
        }
    }

    private record PinGuiHolder(UUID uuid) implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private Material guiMaterial(String path, Material fallback) {
        return plugin.getPinGuiMaterial(path, fallback);
    }

    private record Theme(Map<Integer, String> digits, Map<Integer, String> statusDigits, String secret, String confirm,
                         String backspace, String clear, String exit, String attemptLabel, String colon) {
        private static Theme resolve(AethelGuard plugin, String override) {
            boolean special = plugin.getPinGuiBoolean("use-special-buttons", false);
            FontManager.PinFont font = plugin.getFontManager().resolvePinFont(override, special);
            return new Theme(
                    font.digits(),
                    font.statusDigits(),
                    font.secret(),
                    font.actions().getOrDefault("confirm", ""),
                    font.actions().getOrDefault("backspace", ""),
                    font.actions().getOrDefault("clear", ""),
                    font.actions().getOrDefault("exit", ""),
                    font.attemptLabel(),
                    font.colon()
            );
        }


    }
}


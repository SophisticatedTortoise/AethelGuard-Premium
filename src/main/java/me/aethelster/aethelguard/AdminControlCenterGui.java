package me.aethelster.aethelguard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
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
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AdminControlCenterGui implements Listener {
    private static final int SIZE = 54;
    private static final int PLAYER_SEARCH_SLOT = 10;
    private static final int PLAYER_PROFILE_SLOT = 12;
    private static final int SESSIONS_SLOT = 14;
    private static final int CREDENTIALS_SLOT = 16;
    private static final int CENTER_SLOT = 22;
    private static final int LINKED_ACCOUNTS_SLOT = 28;
    private static final int DIAGNOSTICS_SLOT = 30;
    private static final int NOTIFICATIONS_SLOT = 32;
    private static final int SETTINGS_SLOT = 34;
    private static final int REFRESH_SLOT = 48;
    private static final int CLOSE_SLOT = 50;

    private final AethelGuard plugin;
    private final PlayerGuiInventoryHandler inventoryHandler;
    private final Map<UUID, BukkitTask> refreshTasks = new HashMap<>();
    private final java.util.Set<UUID> handoffs = new java.util.HashSet<>();
    private PlayerSearchGui playerSearchGui;

    public AdminControlCenterGui(AethelGuard plugin, PlayerGuiInventoryHandler inventoryHandler) {
        this.plugin = plugin;
        this.inventoryHandler = inventoryHandler;
    }

    public void setPlayerSearchGui(PlayerSearchGui playerSearchGui) {
        this.playerSearchGui = playerSearchGui;
    }

    public void open(Player player) {
        open(player, false);
    }

    public void openFromGuiHandoff(Player player) {
        open(player, true);
    }

    private void open(Player player, boolean allowAlreadyHidden) {
        if (!player.hasPermission("aethelguard.admin")) {
            plugin.sendMessage(player, "messages.admin-no-permission", true);
            return;
        }
        if (!plugin.getGuiConfig().getBoolean("admin-control-center.enabled", true)) {
            plugin.sendMessage(player, "messages.admin-control-center-disabled", true);
            return;
        }
        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.admin-control-center-auth-required", true);
            return;
        }

        if (inventoryHandler.isHidden(player) && !allowAlreadyHidden) {
            player.closeInventory();
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) open(player);
            });
            return;
        }
        if (plugin.getGuiConfig().getBoolean("admin-control-center.inventory-hiding.enabled", true)
                && !inventoryHandler.hide(player)) {
            plugin.sendMessage(player, "messages.admin-control-center-inventory-hide-error", true);
            return;
        }

        Inventory inventory = Bukkit.createInventory(
                new AdminHolder(player.getUniqueId()),
                SIZE,
                message("messages.admin-control-center-title")
        );
        render(inventory, player);
        player.openInventory(inventory);
        plugin.playConfiguredSound(player, "sounds.admin-control-center-open");
    }

    public void closeAll() {
        for (BukkitTask task : refreshTasks.values()) task.cancel();
        refreshTasks.clear();
        handoffs.clear();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof AdminHolder) {
                player.closeInventory();
                inventoryHandler.restore(player);
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof AdminHolder holder)) return;
        if (!holder.uuid().equals(player.getUniqueId())) return;

        event.setCancelled(true);
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        int slot = event.getRawSlot();
        plugin.playConfiguredSound(player, "sounds.admin-control-center-click");
        switch (slot) {
            case PLAYER_SEARCH_SLOT -> {
                if (playerSearchGui == null) {
                    comingSoon(player, "v0.2.2-runic");
                } else {
                    handoffs.add(player.getUniqueId());
                    playerSearchGui.open(player);
                }
            }
            case PLAYER_PROFILE_SLOT -> {
                if (playerSearchGui == null) {
                    comingSoon(player, "v0.2.2-runic");
                } else {
                    handoffs.add(player.getUniqueId());
                    playerSearchGui.open(player);
                }
            }
            case SESSIONS_SLOT -> {
                if (playerSearchGui == null) {
                    comingSoon(player, "v0.2.2-runic");
                } else {
                    handoffs.add(player.getUniqueId());
                    playerSearchGui.open(player);
                }
            }
            case CREDENTIALS_SLOT -> {
                if (playerSearchGui == null) {
                    comingSoon(player, "v0.2.2-runic");
                } else {
                    handoffs.add(player.getUniqueId());
                    playerSearchGui.open(player);
                }
            }
            case LINKED_ACCOUNTS_SLOT -> {
                if (playerSearchGui == null) {
                    comingSoon(player, "v0.2.2-runic");
                } else {
                    handoffs.add(player.getUniqueId());
                    playerSearchGui.open(player);
                }
            }
            case DIAGNOSTICS_SLOT, NOTIFICATIONS_SLOT -> comingSoon(player, "v0.2.9-runic");
            case SETTINGS_SLOT -> sendGuiMessage(player,
                    "messages.admin-control-center-settings-info", true);
            case REFRESH_SLOT -> refresh(player, event.getView().getTopInventory());
            case CLOSE_SLOT -> player.closeInventory();
            default -> { }
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AdminHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof AdminHolder holder)) return;
        if (!holder.uuid().equals(player.getUniqueId())) return;

        cancelRefresh(player.getUniqueId());
        if (handoffs.remove(player.getUniqueId())) return;
        inventoryHandler.restore(player);
        plugin.playConfiguredSound(player, "sounds.admin-control-center-close");
    }

    private void render(Inventory inventory, Player player) {
        fill(inventory);
        inventory.setItem(PLAYER_SEARCH_SLOT, item(
                material("player-search-material", Material.COMPASS),
                "messages.admin-control-center-player-search-name",
                List.of(line("messages.admin-control-center-player-search-lore", Map.of()))
        ));
        inventory.setItem(PLAYER_PROFILE_SLOT, item(
                material("player-profile-material", Material.PLAYER_HEAD),
                "messages.admin-control-center-player-profile-name",
                List.of(line("messages.admin-control-center-player-profile-lore", Map.of()))
        ));
        inventory.setItem(SESSIONS_SLOT, item(
                material("sessions-material", Material.CLOCK),
                "messages.admin-control-center-sessions-name",
                List.of(line("messages.admin-control-center-sessions-lore", Map.of()))
        ));
        inventory.setItem(CREDENTIALS_SLOT, item(
                material("credentials-material", Material.NAME_TAG),
                "messages.admin-control-center-credentials-name",
                List.of(line("messages.admin-control-center-credentials-lore", Map.of()))
        ));
        inventory.setItem(CENTER_SLOT, item(
                material("center-material", Material.SHIELD),
                "messages.admin-control-center-center-name",
                List.of(
                        line("messages.admin-control-center-center-version",
                                Map.of("version", plugin.getDescription().getVersion())),
                        line("messages.admin-control-center-center-online",
                                Map.of("count", String.valueOf(plugin.getServer().getOnlinePlayers().size()))),
                        line("messages.admin-control-center-center-sessions",
                                Map.of("count", String.valueOf(plugin.getAuthSessionSummaries().size())))
                )
        ));
        inventory.setItem(LINKED_ACCOUNTS_SLOT, item(
                material("linked-accounts-material", Material.RECOVERY_COMPASS),
                "messages.admin-control-center-linked-accounts-name",
                List.of(line("messages.admin-control-center-linked-accounts-lore", Map.of()))
        ));
        inventory.setItem(DIAGNOSTICS_SLOT, item(
                material("diagnostics-material", Material.COMPARATOR),
                "messages.admin-control-center-diagnostics-name",
                List.of(line("messages.admin-control-center-diagnostics-lore", Map.of()))
        ));
        inventory.setItem(NOTIFICATIONS_SLOT, item(
                material("notifications-material", Material.BELL),
                "messages.admin-control-center-notifications-name",
                List.of(line("messages.admin-control-center-notifications-lore", Map.of()))
        ));
        inventory.setItem(SETTINGS_SLOT, item(
                material("settings-material", Material.REPEATER),
                "messages.admin-control-center-settings-name",
                List.of(line("messages.admin-control-center-settings-lore", Map.of()))
        ));
        inventory.setItem(REFRESH_SLOT, item(
                material("refresh-material", Material.SUNFLOWER),
                "messages.admin-control-center-refresh-name",
                List.of(line("messages.admin-control-center-refresh-lore", Map.of()))
        ));
        inventory.setItem(CLOSE_SLOT, item(
                material("close-material", Material.BARRIER),
                "messages.admin-control-center-close-name",
                List.of(line("messages.admin-control-center-close-lore", Map.of()))
        ));
    }

    private void refresh(Player player, Inventory inventory) {
        render(inventory, player);
        plugin.playConfiguredSound(player, "sounds.admin-control-center-refresh");
        if (!plugin.getGuiConfig().getBoolean("admin-control-center.refresh-feedback.enabled", true)) return;

        ItemStack filler = fillerItem();
        ItemStack feedback = item(
                feedbackMaterial(),
                "messages.admin-control-center-refresh-feedback-name",
                List.of(line("messages.admin-control-center-refresh-feedback-lore", Map.of()))
        );
        Map<Integer, ItemStack> original = new HashMap<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current != null && current.isSimilar(filler)) {
                original.put(slot, current.clone());
                inventory.setItem(slot, feedback);
            }
        }
        if (original.isEmpty()) return;

        cancelRefresh(player.getUniqueId());
        double seconds = Math.max(0.1, Math.min(10.0, plugin.getGuiConfig().getDouble(
                "admin-control-center.refresh-feedback.duration-seconds", 1.0)));
        long ticks = Math.max(1L, Math.round(seconds * 20.0));
        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            refreshTasks.remove(player.getUniqueId());
            if (!player.isOnline() || !player.getOpenInventory().getTopInventory().equals(inventory)) return;
            for (Map.Entry<Integer, ItemStack> entry : original.entrySet()) {
                ItemStack current = inventory.getItem(entry.getKey());
                if (current != null && current.isSimilar(feedback)) {
                    inventory.setItem(entry.getKey(), entry.getValue());
                }
            }
        }, ticks);
        refreshTasks.put(player.getUniqueId(), task);
    }

    private void comingSoon(Player player, String version) {
        sendGuiMessage(player, "messages.admin-control-center-coming-soon", true,
                Map.of("version", version));
    }

    private void sendGuiMessage(Player player, String messagePath, boolean addPrefix) {
        sendGuiMessage(player, messagePath, addPrefix, Map.of());
    }

    private void sendGuiMessage(Player player, String messagePath, boolean addPrefix,
                                Map<String, String> placeholders) {
        boolean shown = showErrorFeedback(player, messagePath, placeholders);
        if (!shown || !plugin.getGuiConfig().getBoolean(
                "admin-control-center.error-feedback.suppress-chat-when-shown", true)) {
            plugin.sendMessage(player, messagePath, addPrefix, placeholders);
        }
    }

    private boolean showErrorFeedback(Player player, String messagePath, Map<String, String> placeholders) {
        if (!plugin.getGuiConfig().getBoolean("admin-control-center.error-feedback.enabled", true)) {
            return false;
        }
        Inventory inventory = player.getOpenInventory().getTopInventory();
        if (!(inventory.getHolder() instanceof AdminHolder holder)
                || !holder.uuid().equals(player.getUniqueId())) {
            return false;
        }

        ItemStack filler = fillerItem();
        ItemStack feedback = customNamedItem(
                feedbackMaterial("admin-control-center.error-feedback.fill-material",
                        Material.RED_STAINED_GLASS_PANE),
                errorFeedbackName(messagePath, placeholders),
                List.of()
        );
        Map<Integer, ItemStack> original = new HashMap<>();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack current = inventory.getItem(slot);
            if (current != null && current.isSimilar(filler)) {
                original.put(slot, current.clone());
                inventory.setItem(slot, feedback);
            }
        }
        if (original.isEmpty()) return false;

        cancelRefresh(player.getUniqueId());
        double seconds = Math.max(0.1, Math.min(10.0, plugin.getGuiConfig().getDouble(
                "admin-control-center.error-feedback.duration-seconds", 2.0)));
        long ticks = Math.max(1L, Math.round(seconds * 20.0));
        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            refreshTasks.remove(player.getUniqueId());
            if (!player.isOnline() || !player.getOpenInventory().getTopInventory().equals(inventory)) return;
            for (Map.Entry<Integer, ItemStack> entry : original.entrySet()) {
                ItemStack current = inventory.getItem(entry.getKey());
                if (current != null && current.isSimilar(feedback)) {
                    inventory.setItem(entry.getKey(), entry.getValue());
                }
            }
        }, ticks);
        refreshTasks.put(player.getUniqueId(), task);
        return true;
    }

    private Component errorFeedbackName(String messagePath, Map<String, String> placeholders) {
        String mode = plugin.getGuiConfig().getString(
                "admin-control-center.error-feedback.mode", "MESSAGE");
        if (mode != null && mode.equalsIgnoreCase("CUSTOM")) {
            return component(plugin.getGuiConfig().getString(
                    "admin-control-center.error-feedback.custom-title",
                    "<red>Action unavailable"), Map.of());
        }
        return line(messagePath, placeholders);
    }

    private void fill(Inventory inventory) {
        ItemStack filler = fillerItem();
        for (int slot = 0; slot < inventory.getSize(); slot++) inventory.setItem(slot, filler);
    }

    private ItemStack fillerItem() {
        return item(
                material("filler-material", Material.BLACK_STAINED_GLASS_PANE),
                "messages.admin-control-center-filler",
                List.of()
        );
    }

    private ItemStack item(Material material, String namePath, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(message(namePath));
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }

    private Material material(String path, Material fallback) {
        String configured = plugin.getGuiConfig().getString(
                "admin-control-center.items." + path, fallback.name());
        if (configured == null || configured.isBlank()) return fallback;
        try {
            Material material = Material.valueOf(configured.toUpperCase(java.util.Locale.ROOT));
            return material.isItem() ? material : fallback;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private Material feedbackMaterial() {
        return feedbackMaterial("admin-control-center.refresh-feedback.fill-material",
                Material.LIME_STAINED_GLASS_PANE);
    }

    private Material feedbackMaterial(String path, Material fallback) {
        String configured = plugin.getGuiConfig().getString(
                path, fallback.name());
        if (configured == null || configured.isBlank()) return fallback;
        try {
            Material material = Material.valueOf(configured.toUpperCase(java.util.Locale.ROOT));
            return material.isItem() ? material : fallback;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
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

    private Component message(String path) {
        return component(plugin.getFormattedMessageString(path, false), Map.of());
    }

    private Component line(String path, Map<String, String> placeholders) {
        return component(plugin.getFormattedMessageString(path, false), placeholders);
    }

    private Component component(String text, Map<String, String> placeholders) {
        String processed = text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            processed = processed.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return plugin.getMiniMessage().deserialize(processed).decoration(TextDecoration.ITALIC, false);
    }

    private void cancelRefresh(UUID uuid) {
        BukkitTask task = refreshTasks.remove(uuid);
        if (task != null) task.cancel();
    }

    private record AdminHolder(UUID uuid) implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }
}

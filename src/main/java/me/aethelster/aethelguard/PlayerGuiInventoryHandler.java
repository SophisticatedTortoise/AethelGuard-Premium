package me.aethelster.aethelguard;

import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class PlayerGuiInventoryHandler implements Listener {
    private final AethelGuard plugin;
    private final Map<UUID, Snapshot> activeSnapshots = new HashMap<>();
    private final File snapshotFolder;

    public PlayerGuiInventoryHandler(AethelGuard plugin) {
        this.plugin = plugin;
        this.snapshotFolder = new File(plugin.getDataFolder(), "gui-inventory-snapshots");
    }

    public boolean hide(Player player) {
        UUID uuid = player.getUniqueId();
        if (activeSnapshots.containsKey(uuid)) return true;

        Snapshot snapshot = capture(player);
        if (!saveSnapshot(player, snapshot, "PREPARED")) {
            plugin.logWarning(
                    player.getName() + " icin GUI inventory snapshot'i yazilamadi; inventory gizlenmedi.",
                    "Could not write the GUI inventory snapshot for " + player.getName() + "; inventory was not hidden."
            );
            return false;
        }

        activeSnapshots.put(uuid, snapshot);
        clearVisibleInventory(player);
        if (!saveSnapshot(player, snapshot, "HIDDEN")) {
            plugin.logWarning(
                    player.getName() + " icin GUI inventory snapshot durumu guncellenemedi; bellek snapshot'i korunuyor.",
                    "Could not update the GUI inventory snapshot state for " + player.getName() + "; the memory snapshot is preserved."
            );
        }
        return true;
    }

    public void restore(Player player) {
        Snapshot snapshot = activeSnapshots.remove(player.getUniqueId());
        if (snapshot == null) return;

        PlayerInventory inventory = player.getInventory();
        if (!matchesSnapshot(player, snapshot)) {
            List<ItemStack> receivedWhileHidden = collectVisibleItems(player);
            applySnapshot(player, snapshot);
            mergeItems(player, receivedWhileHidden);
        } else {
            inventory.setHeldItemSlot(clampHeldSlot(snapshot.heldSlot()));
            player.updateInventory();
        }
        deleteSnapshotFile(player.getUniqueId());
    }

    public void restoreAll() {
        for (UUID uuid : List.copyOf(activeSnapshots.keySet())) {
            Player player = plugin.getServer().getPlayer(uuid);
            if (player != null && player.isOnline()) {
                restore(player);
            }
        }
    }

    public boolean isHidden(Player player) {
        return activeSnapshots.containsKey(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        restore(event.getPlayer());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!snapshotFile(player.getUniqueId()).exists()) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    return;
                }
                if (!plugin.isAuthenticated(player)) return;
                recoverSnapshot(player);
                cancel();
            }
        }.runTaskTimer(plugin, 1L, 20L);
    }

    private Snapshot capture(Player player) {
        PlayerInventory inventory = player.getInventory();
        return new Snapshot(
                cloneItems(inventory.getStorageContents()),
                cloneItems(inventory.getArmorContents()),
                cloneItems(inventory.getExtraContents()),
                cloneItem(player.getItemOnCursor()),
                inventory.getHeldItemSlot()
        );
    }

    private void clearVisibleInventory(Player player) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setArmorContents(new ItemStack[inventory.getArmorContents().length]);
        inventory.setExtraContents(new ItemStack[inventory.getExtraContents().length]);
        player.setItemOnCursor(new ItemStack(Material.AIR));
        player.updateInventory();
    }

    private void applySnapshot(Player player, Snapshot snapshot) {
        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setStorageContents(cloneItems(snapshot.storage()));
        inventory.setArmorContents(cloneItems(snapshot.armor()));
        inventory.setExtraContents(cloneItems(snapshot.extra()));
        player.setItemOnCursor(snapshot.cursor() == null
                ? new ItemStack(Material.AIR)
                : snapshot.cursor().clone());
        inventory.setHeldItemSlot(clampHeldSlot(snapshot.heldSlot()));
        player.updateInventory();
    }

    private List<ItemStack> collectVisibleItems(Player player) {
        List<ItemStack> items = new ArrayList<>();
        addItems(items, player.getInventory().getStorageContents());
        addItems(items, player.getInventory().getArmorContents());
        addItems(items, player.getInventory().getExtraContents());
        ItemStack cursor = player.getItemOnCursor();
        if (isPresent(cursor)) items.add(cursor.clone());
        return items;
    }

    private void mergeItems(Player player, List<ItemStack> items) {
        for (ItemStack item : items) {
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(item.clone());
            for (ItemStack leftover : leftovers.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        }
        player.updateInventory();
    }

    private void addItems(List<ItemStack> target, ItemStack[] contents) {
        for (ItemStack item : contents) {
            if (isPresent(item)) target.add(item.clone());
        }
    }

    private void recoverSnapshot(Player player) {
        if (activeSnapshots.containsKey(player.getUniqueId())) return;
        File file = snapshotFile(player.getUniqueId());
        if (!file.exists()) return;

        Snapshot snapshot = loadSnapshot(file);
        if (snapshot == null || !isCompatible(player, snapshot)) {
            quarantineSnapshot(file, "invalid");
            plugin.logWarning(
                    player.getName() + " icin bozuk GUI inventory snapshot'i karantinaya alindi.",
                    "An invalid GUI inventory snapshot for " + player.getName() + " was quarantined."
            );
            return;
        }

        if (matchesSnapshot(player, snapshot)) {
            deleteSnapshotFile(player.getUniqueId());
            return;
        }
        if (isVisibleInventoryEmpty(player)) {
            applySnapshot(player, snapshot);
            deleteSnapshotFile(player.getUniqueId());
            plugin.logWarning(
                    player.getName() + " icin bekleyen GUI inventory snapshot'i guvenli sekilde geri yuklendi.",
                    "A pending GUI inventory snapshot for " + player.getName() + " was restored safely."
            );
            return;
        }

        quarantineSnapshot(file, "conflict");
        plugin.logWarning(
                player.getName() + " icin GUI inventory snapshot cakismasi bulundu; mevcut inventory ezilmedi ve snapshot karantinaya alindi.",
                "A GUI inventory snapshot conflict was found for " + player.getName() + "; the current inventory was preserved and the snapshot was quarantined."
        );
    }

    private boolean saveSnapshot(Player player, Snapshot snapshot, String state) {
        if (!snapshotFolder.exists() && !snapshotFolder.mkdirs()) return false;

        File target = snapshotFile(player.getUniqueId());
        File temporary = new File(snapshotFolder, player.getUniqueId() + ".tmp");
        FileConfiguration config = new YamlConfiguration();
        config.set("uuid", player.getUniqueId().toString());
        config.set("username", player.getName());
        config.set("state", state);
        config.set("created-at", System.currentTimeMillis());
        config.set("snapshot.storage-size", snapshot.storage().length);
        config.set("snapshot.armor-size", snapshot.armor().length);
        config.set("snapshot.extra-size", snapshot.extra().length);
        writeItems(config, "snapshot.storage", snapshot.storage());
        writeItems(config, "snapshot.armor", snapshot.armor());
        writeItems(config, "snapshot.extra", snapshot.extra());
        config.set("snapshot.cursor", snapshot.cursor());
        config.set("snapshot.held-slot", snapshot.heldSlot());
        try {
            config.save(temporary);
            try {
                Files.move(temporary.toPath(), target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            if (temporary.exists()) temporary.delete();
        }
    }

    private Snapshot loadSnapshot(File file) {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        int storageSize = Math.max(0, config.getInt("snapshot.storage-size", 36));
        int armorSize = Math.max(0, config.getInt("snapshot.armor-size", 4));
        int extraSize = Math.max(0, config.getInt("snapshot.extra-size", 1));
        if (storageSize > 54 || armorSize > 8 || extraSize > 8) return null;
        return new Snapshot(
                readItems(config, "snapshot.storage", storageSize),
                readItems(config, "snapshot.armor", armorSize),
                readItems(config, "snapshot.extra", extraSize),
                cloneItem(config.getItemStack("snapshot.cursor")),
                config.getInt("snapshot.held-slot", 0)
        );
    }

    private void writeItems(FileConfiguration config, String path, ItemStack[] items) {
        for (int slot = 0; slot < items.length; slot++) {
            if (isPresent(items[slot])) config.set(path + "." + slot, items[slot].clone());
        }
    }

    private ItemStack[] readItems(FileConfiguration config, String path, int size) {
        ItemStack[] items = new ItemStack[size];
        for (int slot = 0; slot < size; slot++) {
            items[slot] = cloneItem(config.getItemStack(path + "." + slot));
        }
        return items;
    }

    private boolean matchesSnapshot(Player player, Snapshot snapshot) {
        PlayerInventory inventory = player.getInventory();
        return sameItems(inventory.getStorageContents(), snapshot.storage())
                && sameItems(inventory.getArmorContents(), snapshot.armor())
                && sameItems(inventory.getExtraContents(), snapshot.extra())
                && sameItem(player.getItemOnCursor(), snapshot.cursor());
    }

    private boolean isVisibleInventoryEmpty(Player player) {
        return allEmpty(player.getInventory().getStorageContents())
                && allEmpty(player.getInventory().getArmorContents())
                && allEmpty(player.getInventory().getExtraContents())
                && !isPresent(player.getItemOnCursor());
    }

    private boolean isCompatible(Player player, Snapshot snapshot) {
        PlayerInventory inventory = player.getInventory();
        return snapshot.storage().length == inventory.getStorageContents().length
                && snapshot.armor().length == inventory.getArmorContents().length
                && snapshot.extra().length == inventory.getExtraContents().length;
    }

    private boolean sameItems(ItemStack[] first, ItemStack[] second) {
        if (first.length != second.length) return false;
        for (int slot = 0; slot < first.length; slot++) {
            if (!sameItem(first[slot], second[slot])) return false;
        }
        return true;
    }

    private boolean sameItem(ItemStack first, ItemStack second) {
        boolean firstPresent = isPresent(first);
        boolean secondPresent = isPresent(second);
        if (!firstPresent || !secondPresent) return firstPresent == secondPresent;
        return first.getAmount() == second.getAmount() && first.isSimilar(second);
    }

    private boolean allEmpty(ItemStack[] items) {
        for (ItemStack item : items) {
            if (isPresent(item)) return false;
        }
        return true;
    }

    private boolean isPresent(ItemStack item) {
        return item != null && item.getType() != Material.AIR && item.getAmount() > 0;
    }

    private ItemStack[] cloneItems(ItemStack[] items) {
        ItemStack[] cloned = new ItemStack[items.length];
        for (int slot = 0; slot < items.length; slot++) {
            cloned[slot] = cloneItem(items[slot]);
        }
        return cloned;
    }

    private ItemStack cloneItem(ItemStack item) {
        return isPresent(item) ? item.clone() : null;
    }

    private int clampHeldSlot(int slot) {
        return Math.max(0, Math.min(8, slot));
    }

    private File snapshotFile(UUID uuid) {
        return new File(snapshotFolder, uuid + ".yml");
    }

    private void deleteSnapshotFile(UUID uuid) {
        File file = snapshotFile(uuid);
        if (file.exists() && !file.delete()) {
            plugin.logWarning(
                    "Geri yuklenen GUI inventory snapshot dosyasi silinemedi: " + file.getName(),
                    "Could not delete the restored GUI inventory snapshot file: " + file.getName()
            );
        }
    }

    private void quarantineSnapshot(File file, String reason) {
        File quarantine = new File(snapshotFolder,
                file.getName().replace(".yml", "-" + reason + "-" + System.currentTimeMillis() + ".yml"));
        try {
            Files.move(file.toPath(), quarantine.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    private record Snapshot(ItemStack[] storage, ItemStack[] armor, ItemStack[] extra,
                            ItemStack cursor, int heldSlot) {
    }
}

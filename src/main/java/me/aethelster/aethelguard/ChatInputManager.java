package me.aethelster.aethelguard;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class ChatInputManager implements Listener {
    private final Aethelguard plugin;
    private final Map<UUID, ChatInputSession> sessions = new HashMap<>();

    public ChatInputManager(Aethelguard plugin) {
        this.plugin = plugin;
    }

    public boolean hasSession(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    public boolean shouldHideIncomingChat(Player player) {
        ChatInputSession session = sessions.get(player.getUniqueId());
        return session != null && session.hideIncomingChat();
    }

    public boolean start(Player player, ChatInputOptions options) {
        if (hasSession(player)) {
            plugin.sendMessage(player, "messages.chat-input-already-active", true);
            return false;
        }

        int clearLines = Math.max(0, options.clearChatLines());
        for (int i = 0; i < clearLines; i++) {
            player.sendMessage("");
        }

        BukkitTask timeoutTask = null;
        if (options.timeoutSeconds() > 0) {
            timeoutTask = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                ChatInputSession removed = sessions.remove(player.getUniqueId());
                if (removed == null || !player.isOnline()) return;
                plugin.sendMessage(player, removed.timeoutMessagePath(), true);
                removed.onTimeout().run();
            }, options.timeoutSeconds() * 20L);
        }

        sessions.put(player.getUniqueId(), new ChatInputSession(
                normalize(options.cancelWords()),
                options.hideIncomingChat(),
                options.blockCommands(),
                options.timeoutMessagePath(),
                options.commandBlockedMessagePath(),
                options.onInput(),
                options.onCancel(),
                options.onTimeout(),
                timeoutTask
        ));
        options.prompt().run();
        return true;
    }

    public boolean handleChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        ChatInputSession session = sessions.get(player.getUniqueId());
        if (session == null) return false;

        event.setCancelled(true);
        String message = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        plugin.getServer().getScheduler().runTask(plugin, () -> handleInput(player, message));
        return true;
    }

    public void cancel(Player player, boolean sendMessage) {
        ChatInputSession session = sessions.remove(player.getUniqueId());
        if (session == null) return;
        if (session.timeoutTask() != null) {
            session.timeoutTask().cancel();
        }
        if (sendMessage && player.isOnline()) {
            plugin.sendMessage(player, "messages.chat-input-cancelled", true);
        }
        session.onCancel().run();
    }

    public void complete(Player player) {
        ChatInputSession session = sessions.remove(player.getUniqueId());
        if (session != null && session.timeoutTask() != null) {
            session.timeoutTask().cancel();
        }
    }

    public void cancelAll() {
        for (UUID uuid : Set.copyOf(sessions.keySet())) {
            Player player = plugin.getServer().getPlayer(uuid);
            if (player != null) {
                complete(player);
            } else {
                ChatInputSession session = sessions.remove(uuid);
                if (session != null && session.timeoutTask() != null) {
                    session.timeoutTask().cancel();
                }
            }
        }
    }

    private void handleInput(Player player, String message) {
        ChatInputSession session = sessions.get(player.getUniqueId());
        if (session == null || !player.isOnline()) return;

        if (session.cancelWords().contains(message.toLowerCase(Locale.ROOT))) {
            cancel(player, true);
            return;
        }

        session.onInput().accept(message);
    }

    private Set<String> normalize(Set<String> words) {
        Set<String> normalized = new HashSet<>();
        for (String word : words) {
            if (word != null && !word.isBlank()) {
                normalized.add(word.trim().toLowerCase(Locale.ROOT));
            }
        }
        return normalized;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        ChatInputSession session = sessions.get(event.getPlayer().getUniqueId());
        if (session == null || !session.blockCommands()) return;

        event.setCancelled(true);
        plugin.sendMessage(event.getPlayer(), session.commandBlockedMessagePath(), true);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        ChatInputSession session = sessions.remove(event.getPlayer().getUniqueId());
        if (session != null && session.timeoutTask() != null) {
            session.timeoutTask().cancel();
        }
    }

    public record ChatInputOptions(
            Runnable prompt,
            Set<String> cancelWords,
            int clearChatLines,
            int timeoutSeconds,
            boolean hideIncomingChat,
            boolean blockCommands,
            String timeoutMessagePath,
            String commandBlockedMessagePath,
            Consumer<String> onInput,
            Runnable onCancel,
            Runnable onTimeout
    ) {
    }

    private record ChatInputSession(
            Set<String> cancelWords,
            boolean hideIncomingChat,
            boolean blockCommands,
            String timeoutMessagePath,
            String commandBlockedMessagePath,
            Consumer<String> onInput,
            Runnable onCancel,
            Runnable onTimeout,
            BukkitTask timeoutTask
    ) {
    }
}

package me.aethelster.aethelguard;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.mindrot.jbcrypt.BCrypt;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.logging.Filter;
import java.util.logging.Handler;
import java.util.logging.LogManager;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AethelGuard extends JavaPlugin {
    private static final int AUTH_LOCKOUT_KICK_CYCLES = 2;
    private static final int PIN_LENGTH = 4;
    private static final String URL_AMP_SENTINEL = "\u0007URL_AMP\u0007";
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>'\"]+");

    private DatabaseManager databaseManager;
    private final Map<UUID, Location> previousLocations = new HashMap<>();
    private final Set<UUID> unauthenticatedPlayers = new HashSet<>();
    private final Map<UUID, Integer> wrongPasswordAttempts = new HashMap<>();
    private final Map<UUID, Integer> wrongPinAttempts = new HashMap<>();
    private final Map<UUID, Integer> authFailureKickCycles = new HashMap<>();
    private final Map<UUID, Long> temporaryAuthLockouts = new HashMap<>();
    private final Set<UUID> loggedInPlayers = new HashSet<>();
    private final Map<UUID, AuthSession> authSessions = new HashMap<>();
    private final Map<UUID, CaptchaChallenge> captchaChallenges = new HashMap<>();
    private final Set<UUID> captchaVerifiedPlayers = new HashSet<>();
    private final Map<UUID, Long> captchaCooldowns = new HashMap<>();
    private final Set<UUID> pendingTwoFactorPlayers = new HashSet<>();
    private final Map<UUID, String> pendingTwoFactorSetups = new HashMap<>();
    private final Map<UUID, SecurityQuestion> pendingSecurityQuestions = new HashMap<>();
    private final Set<UUID> registrationSecurityQuestionPlayers = new HashSet<>();
    private final Set<UUID> loginSecurityQuestionPlayers = new HashSet<>();
    private final Set<UUID> twoFactorSecurityQuestionPlayers = new HashSet<>();
    private final Map<UUID, AuthInventorySnapshot> authInventories = new HashMap<>();
    private final Map<UUID, BossBar> authBossBars = new HashMap<>();
    private final Map<UUID, Long> authTimeoutDeadlines = new HashMap<>();
    private final Map<UUID, Boolean> extraCaptchaPlayers = new HashMap<>();
    private final Map<String, Deque<Long>> ipSuccessLogins = new HashMap<>();
    private final Map<String, VpnCheckResult> vpnCheckCache = new HashMap<>();
    private final Set<String> pendingVpnChecks = new HashSet<>();
    private final HttpClient vpnHttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final SecureRandom random = new SecureRandom();
    private static final Map<String, String> COLOR_MAP = Map.ofEntries(
            Map.entry("&0", "<black>"),
            Map.entry("&1", "<dark_blue>"),
            Map.entry("&2", "<dark_green>"),
            Map.entry("&3", "<dark_aqua>"),
            Map.entry("&4", "<dark_red>"),
            Map.entry("&5", "<dark_purple>"),
            Map.entry("&6", "<gold>"),
            Map.entry("&7", "<gray>"),
            Map.entry("&8", "<dark_gray>"),
            Map.entry("&9", "<blue>"),
            Map.entry("&a", "<green>"),
            Map.entry("&b", "<aqua>"),
            Map.entry("&c", "<red>"),
            Map.entry("&d", "<light_purple>"),
            Map.entry("&e", "<yellow>"),
            Map.entry("&f", "<white>"),
            Map.entry("&l", "<bold>"),
            Map.entry("&n", "<underlined>"),
            Map.entry("&o", "<italic>"),
            Map.entry("&k", "<obfuscated>"),
            Map.entry("&r", "<reset>")
    );

    private FileConfiguration langConfig = null;
    private File langFile = null;
    private FileConfiguration guiConfig = null;
    private File guiFile = null;
    private FileConfiguration soundsConfig = null;
    private File soundsFile = null;
    private FileConfiguration fontsConfig = null;
    private File fontsFile = null;
    private FontManager fontManager;
    private PinGui pinGui;
    private PlayerSettingsGui playerSettingsGui;
    private AdminControlCenterGui adminControlCenterGui;
    private PlayerSearchGui playerSearchGui;
    private PlayerGuiInventoryHandler playerGuiInventoryHandler;
    private ChatInputManager chatInputManager;
    private AuthListener authListener;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final String consolePrefix = "§5[AethelGuard] §8» ";


    public Set<UUID> getLoggedInPlayers() {
        return this.loggedInPlayers;
    }

    private boolean isTurkishConsole() {
        return getConfig().getString("console-language", "en")
                .equalsIgnoreCase("tr");
    }

    public Location getVoidLocation(Player player) {
        double x = getConfig().getDouble("auth-settings.void-zone.x", 0.0);
        double y = getConfig().getDouble("auth-settings.void-zone.y", 1000.0);
        double z = getConfig().getDouble("auth-settings.void-zone.z", 0.0);
        World world = player.getWorld();

        if (!getConfig().getBoolean("auth-settings.void-zone.use-player-world", true)) {
            String worldName = getConfig().getString("auth-settings.void-zone.world", "");
            if (worldName != null && !worldName.isBlank()) {
                World configuredWorld = getServer().getWorld(worldName);
                if (configuredWorld != null) {
                    world = configuredWorld;
                }
            }
        }

        return new Location(world, x, y, z);
    }

    public void applyAuthEffects(Player player) {
        if (getConfig().getBoolean("auth-settings.apply-blindness", true)) {
            int duration = getConfig().getInt("auth-settings.effects.blindness-duration-ticks", 999999);
            int amplifier = getConfig().getInt("auth-settings.effects.blindness-amplifier", 1);
            player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, duration, amplifier, false, false));
        }

        if (getConfig().getBoolean("auth-settings.effects.lock-player-time", true)) {
            long lockedTime = getConfig().getLong("auth-settings.effects.locked-time", 18000L);
            player.setPlayerTime(lockedTime, false);
        }
    }

    public void clearAuthEffects(Player player) {
        player.removePotionEffect(PotionEffectType.BLINDNESS);
        if (getConfig().getBoolean("auth-settings.effects.lock-player-time", true)) {
            player.resetPlayerTime();
        }
    }

    public void playConfiguredSound(Player player, String path) {
        String soundPath = resolveSoundPath(path);
        if (!getSoundsConfig().getBoolean("sounds.enabled", true)) return;
        if (!getSoundsConfig().getBoolean(soundPath + ".enabled", true)) return;

        String soundName = getSoundsConfig().getString(soundPath + ".sound", "");
        if (soundName == null || soundName.isBlank()) return;

        try {
            Sound sound = findSound(soundName);
            if (sound == null) {
                logWarning("Invalid sound config: " + soundName, "Invalid sound config: " + soundName);
                return;
            }
            float volume = (float) getSoundsConfig().getDouble(soundPath + ".volume", 1.0);
            float pitch = (float) getSoundsConfig().getDouble(soundPath + ".pitch", 1.0);
            int repeatTimes = Math.max(1, getSoundsConfig().getInt(soundPath + ".repeat-times", 1));
            long repeatInterval = Math.max(1L, getSoundsConfig().getLong(soundPath + ".repeat-interval-ticks", 4L));

            for (int i = 0; i < repeatTimes; i++) {
                long delay = i * repeatInterval;
                getServer().getScheduler().runTaskLater(this, () -> {
                    if (player.isOnline()) {
                        player.playSound(player.getLocation(), sound, volume, pitch);
                    }
                }, delay);
            }
        } catch (IllegalArgumentException ignored) {
            logWarning("Geçersiz ses ayarı: " + soundName, "Invalid sound config: " + soundName);
        }
    }

    private String resolveSoundPath(String path) {
        if (path == null || path.isBlank()) {
            return "sounds.login-success";
        }
        if (path.startsWith("auth-settings.sounds.")) {
            return "sounds." + path.substring("auth-settings.sounds.".length());
        }
        if (path.equals("auth-settings.captcha.success-sound")) {
            return "sounds.captcha-success";
        }
        if (path.startsWith("sounds.")) {
            return path;
        }
        return "sounds." + path;
    }

    private Sound findSound(String soundName) {
        soundName = switch (soundName.toUpperCase(Locale.ROOT)) {
            case "ENTITY_ENDER_DRAGON_GROWL" -> "entity.ender_dragon.growl";
            case "ENTITY_PLAYER_LEVELUP" -> "entity.player.levelup";
            case "ENTITY_ITEM_BREAK" -> "entity.item.break";
            default -> soundName;
        };

        String normalized = soundName.toLowerCase(Locale.ROOT).replace('_', '.');
        NamespacedKey key = normalized.contains(":")
                ? NamespacedKey.fromString(normalized)
                : NamespacedKey.minecraft(normalized);

        if (key != null) {
            Sound sound = Registry.SOUNDS.get(key);
            if (sound != null) return sound;
        }

        try {
            return Sound.valueOf(soundName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public String getAuthTableName() {
        String tableName = getConfig().getString("database.table-name", "aethelguard_auth");
        if (tableName == null || !tableName.matches("[A-Za-z0-9_]+")) {
            logWarning("Geçersiz tablo adı ayarı. Varsayılan tablo kullanılıyor.",
                    "Invalid database table name config. Using default table.");
            return "aethelguard_auth";
        }
        return tableName;
    }

    public File getLocalUsersFolder() {
        return new File(getDataFolder(), getSafeFolderName("storage.local-users-folder", "users"));
    }

    private String getSafeFolderName(String path, String fallback) {
        String folderName = getConfig().getString(path, fallback);
        if (folderName == null || folderName.isBlank() || folderName.contains("..") || folderName.contains("/") || folderName.contains("\\")) {
            logWarning("Geçersiz klasör ayarı: " + path + ". Varsayılan klasör kullanılıyor.",
                    "Invalid folder config: " + path + ". Using default folder.");
            return fallback;
        }
        return folderName;
    }

    private boolean sameBlock(Location a, Location b) {
        return a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }

    public boolean isVoidLocation(Player player, Location location) {
        if (location == null) return false;
        Location voidLoc = getVoidLocation(player);
        return location.getWorld() != null
                && voidLoc.getWorld() != null
                && location.getWorld().equals(voidLoc.getWorld())
                && sameBlock(location, voidLoc);
    }

    public void rememberPreviousLocation(Player player) {
        Location currentLocation = player.getLocation();
        if (!isVoidLocation(player, currentLocation)) {
            previousLocations.put(player.getUniqueId(), currentLocation);
        }
    }

    public Location getRestoreLocation(Player player) {
        Location prevLoc = previousLocations.get(player.getUniqueId());
        if (prevLoc == null || isVoidLocation(player, prevLoc)) {
            return player.getWorld().getSpawnLocation();
        }
        return prevLoc;
    }

    public void restorePreviousLocation(Player player) {
        player.teleport(getRestoreLocation(player));
    }

    public void clearPlayerChat(Player player) {
        if (!getConfig().getBoolean("auth-settings.clear-chat-on-auth", true)) return;

        for (int i = 0; i < 100; i++) {
            player.sendMessage("");
        }
    }

    public void hideInventoryForAuth(Player player) {
        UUID uuid = player.getUniqueId();
        if (authInventories.containsKey(uuid)) return;

        PlayerInventory inventory = player.getInventory();
        authInventories.put(uuid, new AuthInventorySnapshot(
                cloneItems(inventory.getStorageContents()),
                cloneItems(inventory.getArmorContents()),
                cloneItems(inventory.getExtraContents())
        ));

        inventory.clear();
        inventory.setArmorContents(new ItemStack[4]);
        inventory.setExtraContents(new ItemStack[inventory.getExtraContents().length]);
        player.updateInventory();
    }

    public void restoreAuthInventory(Player player) {
        AuthInventorySnapshot snapshot = authInventories.remove(player.getUniqueId());
        if (snapshot == null) return;

        PlayerInventory inventory = player.getInventory();
        inventory.clear();
        inventory.setStorageContents(cloneItems(snapshot.storage()));
        inventory.setArmorContents(cloneItems(snapshot.armor()));
        inventory.setExtraContents(cloneItems(snapshot.extra()));
        player.updateInventory();
    }

    public void discardAuthInventory(Player player) {
        authInventories.remove(player.getUniqueId());
    }

    private ItemStack[] cloneItems(ItemStack[] items) {
        ItemStack[] cloned = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            cloned[i] = items[i] == null ? null : items[i].clone();
        }
        return cloned;
    }

    public void updateAuthBossBar(Player player) {
        if (isAuthenticated(player) || !unauthenticatedPlayers.contains(player.getUniqueId())) {
            hideAuthBossBar(player);
            return;
        }

        if (!getConfig().getBoolean("auth-settings.bossbar.enabled", true)) {
            hideAuthBossBar(player);
            return;
        }

        BossBar bossBar = authBossBars.computeIfAbsent(player.getUniqueId(), uuid -> {
            BossBar created = getServer().createBossBar("", getBossBarColor(), getBossBarStyle());
            created.addPlayer(player);
            return created;
        });

        if (!bossBar.getPlayers().contains(player)) {
            bossBar.addPlayer(player);
        }

        bossBar.setColor(getBossBarColor());
        bossBar.setStyle(getBossBarStyle());
        bossBar.setProgress(Math.max(0.0, Math.min(1.0, getConfig().getDouble("auth-settings.bossbar.progress", 1.0))));
        String bossBarPath = getAuthBossBarMessagePath(player);
        if (bossBarPath.equals("messages.bossbar-pin-gui")) {
            bossBar.setTitle(getRawStringMessage(bossBarPath, false));
        } else {
            bossBar.setTitle(getRawStringMessage(bossBarPath, false,
                    Map.of("seconds", String.valueOf(getAuthTimeoutRemainingSeconds(player)))));
        }
        bossBar.setVisible(true);
    }

    public void hideAuthBossBar(Player player) {
        BossBar bossBar = authBossBars.remove(player.getUniqueId());
        if (bossBar == null) return;
        bossBar.removePlayer(player);
        bossBar.setVisible(false);
    }

    private String getAuthBossBarMessagePath(Player player) {
        if (isCaptchaRequired(player)) {
            return "messages.bossbar-captcha";
        }
        if (isRegistrationSecurityQuestionPending(player)) {
            return "messages.bossbar-security-question";
        }
        if (isWaitingTwoFactor(player)) {
            return "messages.bossbar-two-factor";
        }
        if (isAccountRegistered(player.getUniqueId())) {
            return shouldUsePinLogin(player.getUniqueId())
                    ? (isPinGuiOpen(player) ? "messages.bossbar-pin-gui" : "messages.bossbar-pin")
                    : "messages.bossbar-login";
        }
        return shouldUsePinRegistration()
                ? (isPinGuiOpen(player) ? "messages.bossbar-pin-gui" : "messages.bossbar-setpin")
                : "messages.bossbar-register";
    }

    private BarColor getBossBarColor() {
        try {
            return BarColor.valueOf(getConfig().getString("auth-settings.bossbar.color", "YELLOW").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return BarColor.YELLOW;
        }
    }

    private BarStyle getBossBarStyle() {
        try {
            return BarStyle.valueOf(getConfig().getString("auth-settings.bossbar.style", "SOLID").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return BarStyle.SOLID;
        }
    }

    public void completeLogin(Player player,  boolean sendMessage) {
        UUID uuid = player.getUniqueId();
        unauthenticatedPlayers.remove(uuid);
        loggedInPlayers.add(uuid);
        wrongPasswordAttempts.remove(uuid);
        wrongPinAttempts.remove(uuid);
        clearTemporaryAuthLockout(uuid);
        clearAuthTimeout(uuid);
        recordAdaptiveSuccessfulAuth(player);
        clearCaptchaState(uuid);
        clearTwoFactorState(uuid);
        clearRegistrationSecurityQuestion(uuid);
        loginSecurityQuestionPlayers.remove(uuid);
        twoFactorSecurityQuestionPlayers.remove(uuid);
        hideAuthBossBar(player);

        clearAuthEffects(player);

        restorePreviousLocation(player);
        previousLocations.remove(uuid);
        restoreAuthInventory(player);
        clearPlayerChat(player);

        if (sendMessage) {
            sendMessage(player, "messages.login-success", true);
        }
    }

    private void installConsoleLogFilter() {
        Filter connectionLogFilter = new Filter() {
            @Override
            public boolean isLoggable(LogRecord record) {
                if (!getConfig().getBoolean("console-logging.suppress-server-connection-logs", true)) {
                    return true;
                }

                String msg = getLogText(record).toLowerCase(Locale.ROOT);
                return !isSuppressedConnectionLog(msg);
            }
        };

        Logger rootLogger = Logger.getLogger("");
        rootLogger.setFilter(connectionLogFilter);
        for (Handler handler : rootLogger.getHandlers()) {
            handler.setFilter(connectionLogFilter);
        }

        Enumeration<String> loggerNames = LogManager.getLogManager().getLoggerNames();
        while (loggerNames.hasMoreElements()) {
            Logger logger = LogManager.getLogManager().getLogger(loggerNames.nextElement());
            if (logger != null) {
                logger.setFilter(connectionLogFilter);
            }
        }

        installLog4jConnectionFilter();
    }

    private void installLog4jConnectionFilter() {
        try {
            org.apache.logging.log4j.core.Logger rootLogger =
                    (org.apache.logging.log4j.core.Logger) org.apache.logging.log4j.LogManager.getRootLogger();

            rootLogger.addFilter(new org.apache.logging.log4j.core.filter.AbstractFilter() {
                @Override
                public Result filter(org.apache.logging.log4j.core.LogEvent event) {
                    if (!getConfig().getBoolean("console-logging.suppress-server-connection-logs", true)) {
                        return Result.NEUTRAL;
                    }

                    String message = event.getMessage() == null
                            ? ""
                            : event.getMessage().getFormattedMessage().toLowerCase(Locale.ROOT);

                    return isSuppressedConnectionLog(message) ? Result.DENY : Result.NEUTRAL;
                }
            });
        } catch (Throwable ignored) {
            logWarning("Log4j bağlantı log filtresi kurulamadı.",
                    "Could not install Log4j connection log filter.");
        }
    }

    private String getLogText(LogRecord record) {
        StringBuilder text = new StringBuilder();
        if (record.getMessage() != null) {
            text.append(record.getMessage());
        }

        Object[] parameters = record.getParameters();
        if (parameters != null) {
            for (Object parameter : parameters) {
                text.append(' ').append(parameter);
            }
        }

        return text.toString();
    }

    private boolean isSuppressedConnectionLog(String message) {
        return message.contains("logged in with entity id")
                || message.contains("uuid of player")
                || message.contains("lost connection")
                || message.contains("joined the game")
                || message.contains("left the game")
                || message.contains("issued server command");
    }



    @Override
    public void onEnable() {
        installConsoleLogFilter();
        migrateLegacyDataFolderName();

        boolean isFirstRun = !getDataFolder().exists();
        saveDefaultConfig();
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        saveDefaultGuiFile();
        saveDefaultSoundsFile();
        saveDefaultFontsFile();
        reloadGuiConfig();
        reloadSoundsConfig();
        reloadFontsConfig();

        validateConfig();
        validateGuiConfig();
        validateSoundsConfig();
        fontManager = new FontManager(this);
        fontManager.reload();

        if (isFirstRun) {
            logConfigInfo(
                    "[!] AethelGuard ilk kez kuruldu! Lutfen config.yml, gui.yml, sounds.yml ve fonts.yml ayarlarini kontrol edip sunucuyu tekrar baslatin.",
                    "[!] AethelGuard installed for the first time! Please check config.yml, gui.yml, sounds.yml and fonts.yml, then restart."
            );
        }

        logInfo("AethelGuard çekirdek altyapısı kuruluyor...", "Initializing AethelGuard core infrastructure...");

        saveDefaultLangFiles();
        saveDefaultSecurityQuestionFiles();
        reloadLangConfig();
        ensureStatusStorage();

        reconnectDatabase();

        AuthCommand authCommand = new AuthCommand(this);
        PinCommand pinCommand = new PinCommand(this);
        PlayerPasswordCommand playerPasswordCommand = new PlayerPasswordCommand(this);
        TwoFactorCommand twoFactorCommand = new TwoFactorCommand(this);
        playerGuiInventoryHandler = new PlayerGuiInventoryHandler(this);
        pinGui = new PinGui(this, pinCommand, playerGuiInventoryHandler);
        chatInputManager = new ChatInputManager(this);
        playerSettingsGui = new PlayerSettingsGui(
                this, playerPasswordCommand, pinCommand, twoFactorCommand, playerGuiInventoryHandler);
        adminControlCenterGui = new AdminControlCenterGui(this, playerGuiInventoryHandler);
        playerSearchGui = new PlayerSearchGui(this, playerGuiInventoryHandler, adminControlCenterGui);
        adminControlCenterGui.setPlayerSearchGui(playerSearchGui);
        AdminCommand adminCommand = new AdminCommand(this, adminControlCenterGui);

        getCommand("register").setExecutor(authCommand);
        getCommand("login").setExecutor(authCommand);
        getCommand("pin").setExecutor(pinCommand);
        getCommand("setpin").setExecutor(pinCommand);
        getCommand("changepin").setExecutor(pinCommand);
        getCommand("authmode").setExecutor(pinCommand);
        getCommand("authmode").setTabCompleter(CommandCompletions.firstArgument(List.of("status", "password", "pin")));
        getCommand("accountsecurity").setExecutor(playerSettingsGui);
        getCommand("changepassword").setExecutor(playerPasswordCommand);
        getCommand("captcha").setExecutor(new CaptchaCommand(this));
        getCommand("twofactor").setExecutor(twoFactorCommand);
        getCommand("twofactor").setTabCompleter(CommandCompletions.firstArgument(List.of("status", "setup", "confirm", "disable")));
        getCommand("securityquestion").setExecutor(new SecurityQuestionCommand(this));
        getCommand("securityquestion").setTabCompleter(CommandCompletions.firstArgument(List.of("status", "setup", "change", "answer")));
        getCommand("backupcodes").setExecutor(new BackupCodesCommand(this));
        getCommand("backupcodes").setTabCompleter(CommandCompletions.firstArgument(List.of("generate")));
        getCommand("recoverymethod").setExecutor(new RecoveryMethodCommand(this));
        getCommand("recoverymethod").setTabCompleter(CommandCompletions.firstArgument(List.of("status", "question", "backup-code")));
        getCommand("recover").setExecutor(new RecoverCommand(this));
        getCommand("recover").setTabCompleter(CommandCompletions.firstArgument(List.of("question", "code", "backup-code")));
        getCommand("aethelguard").setExecutor(adminCommand);
        getCommand("aethelguard").setTabCompleter(adminCommand);
        authListener = new AuthListener(this);
        getServer().getPluginManager().registerEvents(authListener, this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(chatInputManager, this);
        getServer().getPluginManager().registerEvents(pinGui, this);
        getServer().getPluginManager().registerEvents(playerGuiInventoryHandler, this);
        getServer().getPluginManager().registerEvents(playerSettingsGui, this);
        getServer().getPluginManager().registerEvents(adminControlCenterGui, this);
        getServer().getPluginManager().registerEvents(playerSearchGui, this);

        reauthOnlinePlayersAfterReload();

        logInfo("AethelGuard başarıyla aktif edildi.", "AethelGuard successfully enabled.");
    }

    private void migrateLegacyDataFolderName() {
        File dataFolder = getDataFolder();
        File parentFolder = dataFolder.getParentFile();
        if (parentFolder == null || dataFolder.exists()) {
            return;
        }

        File legacyFolder = new File(parentFolder, "Aethel" + "guard");
        if (!legacyFolder.exists() || !legacyFolder.isDirectory()) {
            return;
        }

        try {
            Files.move(legacyFolder.toPath(), dataFolder.toPath());
            getLogger().info("Migrated legacy AethelGuard data folder casing.");
        } catch (IOException e) {
            getLogger().warning("Could not migrate legacy AethelGuard data folder casing. Existing files were not overwritten.");
            e.printStackTrace();
        }
    }

    @Override
    public void onDisable() {
        logInfo("AethelGuard sistemleri kapatılıyor...", "Safely shutting down AethelGuard systems...");
        if (chatInputManager != null) {
            chatInputManager.cancelAll();
        }
        if (playerSettingsGui != null) {
            playerSettingsGui.closeAll();
        }
        if (playerSearchGui != null) {
            playerSearchGui.closeAll();
        }
        if (adminControlCenterGui != null) {
            adminControlCenterGui.closeAll();
        }
        if (pinGui != null) {
            pinGui.closePasswordCreationVerifications();
        }
        if (playerGuiInventoryHandler != null) {
            playerGuiInventoryHandler.restoreAll();
        }
        for (UUID uuid : unauthenticatedPlayers) {
            Player player = getServer().getPlayer(uuid);
            if (player != null) {
                clearAuthEffects(player);
                restorePreviousLocation(player);
                restoreAuthInventory(player);
                hideAuthBossBar(player);
            }
        }
        if (databaseManager != null) databaseManager.close();
    }

    public boolean reloadPluginSettings() {
        try {
            backupConfigAndMessagesBeforeReload();
            if (playerSettingsGui != null) {
                playerSettingsGui.closeAll();
            }
            if (playerSearchGui != null) {
                playerSearchGui.closeAll();
            }
            if (adminControlCenterGui != null) {
                adminControlCenterGui.closeAll();
            }
            if (pinGui != null) {
                pinGui.closePasswordCreationVerifications();
            }
            if (chatInputManager != null) {
                chatInputManager.cancelAll();
            }
            reloadConfig();
            reloadGuiConfig();
            reloadSoundsConfig();
            reloadFontsConfig();
            validateConfig();
            validateGuiConfig();
            validateSoundsConfig();
            if (fontManager == null) {
                fontManager = new FontManager(this);
            }
            fontManager.reload();
            saveDefaultLangFiles();
            saveDefaultSecurityQuestionFiles();
            reloadLangConfig();
            ensureStatusStorage();
            reconnectDatabase();
            refreshOnlineAccountSnapshots();
            reauthOnlinePlayersAfterReload();

            logInfo("AethelGuard ayarları yeniden yüklendi.", "AethelGuard settings reloaded.");
            return true;
        } catch (Exception e) {
            logWarning("Ayarlar yeniden yüklenirken hata oluştu.", "An error occurred while reloading settings.");
            e.printStackTrace();
            return false;
        }
    }

    private void reauthOnlinePlayersAfterReload() {
        if (!getConfig().getBoolean("auth-settings.reload.reauth-online-players", true)) {
            return;
        }

        boolean tpVoid = getConfig().getBoolean("auth-settings.teleport-to-void", true);
        for (Player onlinePlayer : getServer().getOnlinePlayers()) {
            UUID uuid = onlinePlayer.getUniqueId();
            loggedInPlayers.remove(uuid);
            authSessions.remove(uuid);
            wrongPasswordAttempts.remove(uuid);
            wrongPinAttempts.remove(uuid);
            clearCaptchaState(uuid);
            clearTwoFactorState(uuid);
            clearRegistrationSecurityQuestion(uuid);
            unauthenticatedPlayers.add(uuid);
            rememberPreviousLocation(onlinePlayer);
            hideInventoryForAuth(onlinePlayer);

            if (tpVoid) {
                onlinePlayer.teleport(getVoidLocation(onlinePlayer));
            }

            applyAuthEffects(onlinePlayer);
            startCaptcha(onlinePlayer);
            updateAuthBossBar(onlinePlayer);
            if (authListener != null) {
                authListener.startAuthPrompts(onlinePlayer);
                authListener.startAuthTimeout(onlinePlayer);
            }
            sendMessage(onlinePlayer, "messages.plugin-reloaded-auth", true);
        }
    }

    private void reconnectDatabase() {
        if (databaseManager != null) {
            databaseManager.close();
        }

        this.databaseManager = new DatabaseManager(this);

        if (getConfig().getBoolean("database.enabled", false)) {
            logInfo("Veritabanı modu aktif, bağlantı kuruluyor...", "Database mode enabled, connecting...");
            String host = getConfig().getString("database.host");
            int port = getConfig().getInt("database.port");
            String db = getConfig().getString("database.database");
            String user = getConfig().getString("database.username");
            String pass = getConfig().getString("database.password");
            this.databaseManager.connect(host, port, db, user, pass);
        } else {
            logInfo("Veritabanı kapalı, dosya tabanlı (local) modda çalışılıyor.", "Database disabled, running in local file mode.");
        }
    }

    private void refreshOnlineAccountSnapshots() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (isAuthenticated(player)) {
                updateAccountSnapshot(player, false);
            }
        }
    }

    private void saveDefaultGuiFile() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        File file = new File(getDataFolder(), "gui.yml");
        if (!file.exists()) {
            saveResource("gui.yml", false);
        }
    }

    private void reloadGuiConfig() {
        guiFile = new File(getDataFolder(), "gui.yml");
        if (!guiFile.exists()) {
            saveDefaultGuiFile();
        }
        guiConfig = YamlConfiguration.loadConfiguration(guiFile);
    }

    public FileConfiguration getGuiConfig() {
        if (guiConfig == null) {
            reloadGuiConfig();
        }
        return guiConfig;
    }

    private void saveDefaultFontsFile() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        File file = new File(getDataFolder(), "fonts.yml");
        if (!file.exists()) {
            saveResource("fonts.yml", false);
        }
    }

    private void reloadFontsConfig() {
        fontsFile = new File(getDataFolder(), "fonts.yml");
        if (!fontsFile.exists()) {
            saveDefaultFontsFile();
        }
        fontsConfig = YamlConfiguration.loadConfiguration(fontsFile);
    }

    public FileConfiguration getFontsConfig() {
        if (fontsConfig == null) {
            reloadFontsConfig();
        }
        return fontsConfig;
    }

    public void saveFontsConfig() {
        try {
            getFontsConfig().save(fontsFile);
            syncFontsConfigLayout();
        } catch (IOException e) {
            logWarning("fonts.yml kaydedilemedi.", "Could not save fonts.yml.");
            e.printStackTrace();
        }
    }

    public boolean syncFontsConfigLayout() {
        return syncConfigFileLayout("fonts.yml", getFontsConfig(), this::reloadFontsConfig);
    }

    public FontManager getFontManager() {
        if (fontManager == null) {
            fontManager = new FontManager(this);
            fontManager.reload();
        }
        return fontManager;
    }

    public boolean reloadFontsOnly() {
        try {
            saveDefaultFontsFile();
            reloadFontsConfig();
            getFontManager().reload();
            logInfo("AethelGuard font ayarlari yeniden yuklendi.", "AethelGuard font settings reloaded.");
            return true;
        } catch (Exception e) {
            logWarning("Font ayarlari yeniden yuklenirken hata olustu.", "An error occurred while reloading font settings.");
            e.printStackTrace();
            return false;
        }
    }

    public boolean isPinGuiEnabled() {
        return getGuiConfig().getBoolean("pin-gui.enabled", false);
    }

    public String getPinGuiTheme() {
        String fontTheme = getFontsConfig().getString("pin.active-font", "");
        if (fontTheme != null && !fontTheme.isBlank()) {
            return fontTheme;
        }
        return getGuiConfig().getString("pin-gui.theme", "quartz");
    }

    public boolean getPinGuiBoolean(String path, boolean fallback) {
        return getGuiConfig().getBoolean("pin-gui." + path, fallback);
    }

    public int getPinGuiInt(String path, int fallback, int min, int max) {
        int value = getGuiConfig().getInt("pin-gui." + path, fallback);
        return Math.max(min, Math.min(max, value));
    }

    public Material getPinGuiMaterial(String path, Material fallback) {
        String materialName = getGuiConfig().getString("pin-gui." + path, fallback.name());
        if (materialName == null || materialName.isBlank()) {
            return fallback;
        }
        try {
            Material material = Material.valueOf(materialName.toUpperCase(Locale.ROOT));
            return material.isItem() ? material : fallback;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private boolean migratePinGuiConfigToGuiFile() {
        boolean changed = false;
        boolean guiChanged = false;
        Map<String, String> migratedKeys = Map.of(
                "enabled", "enabled",
                "theme", "theme",
                "use-special-buttons", "use-special-buttons",
                "hide-input", "hide-input",
                "randomize-numbers", "randomize-numbers"
        );

        for (Map.Entry<String, String> entry : migratedKeys.entrySet()) {
            String legacyPath = "auth-settings.pin.gui." + entry.getKey();
            String misplacedPath = "pin-gui." + entry.getKey();
            String newPath = "pin-gui." + entry.getValue();
            if (getConfig().isSet(legacyPath)) {
                getGuiConfig().set(newPath, getConfig().get(legacyPath));
                getConfig().set(legacyPath, null);
                changed = true;
                guiChanged = true;
            }
            if (getConfig().isSet(misplacedPath)) {
                getGuiConfig().set(newPath, getConfig().get(misplacedPath));
                getConfig().set(misplacedPath, null);
                changed = true;
                guiChanged = true;
            }
        }

        if (migrateConfigSectionToGui("pin-gui.behavior", "pin-gui.behavior")) {
            changed = true;
            guiChanged = true;
        }
        if (migrateConfigSectionToGui("pin-gui.items", "pin-gui.items")) {
            changed = true;
            guiChanged = true;
        }
        if (migrateConfigSectionToGui("auth-settings.pin.gui.behavior", "pin-gui.behavior")) {
            changed = true;
            guiChanged = true;
        }
        if (migrateConfigSectionToGui("auth-settings.pin.gui.items", "pin-gui.items")) {
            changed = true;
            guiChanged = true;
        }

        if (getConfig().isSet("auth-settings.pin.gui")) {
            getConfig().set("auth-settings.pin.gui", null);
            changed = true;
        }
        if (getConfig().isSet("pin-gui")) {
            getConfig().set("pin-gui", null);
            changed = true;
        }
        if (guiChanged) {
            saveGuiConfig();
            logConfigInfo(
                    "PIN GUI ayarlari gui.yml dosyasina tasindi.",
                    "PIN GUI settings were moved to gui.yml."
            );
        }
        return changed;
    }

    private boolean migrateConfigSectionToGui(String oldSectionPath, String newSectionPath) {
        ConfigurationSection section = getConfig().getConfigurationSection(oldSectionPath);
        if (section == null) return false;
        boolean changed = false;
        for (String key : section.getKeys(false)) {
            String oldPath = oldSectionPath + "." + key;
            String newPath = newSectionPath + "." + key;
            if (section.isConfigurationSection(key)) {
                changed = migrateConfigSectionToGui(oldPath, newPath) || changed;
            } else {
                getGuiConfig().set(newPath, getConfig().get(oldPath));
                changed = true;
            }
        }
        return changed;
    }

    private void validateGuiConfig() {
        boolean changed = false;
        List<String> addedGuiKeys = new ArrayList<>();
        Map<String, Object> defaults = Map.ofEntries(
                Map.entry("pin-gui.enabled", false),
                Map.entry("pin-gui.theme", "quartz"),
                Map.entry("pin-gui.use-special-buttons", false),
                Map.entry("pin-gui.hide-input", true),
                Map.entry("pin-gui.randomize-numbers", false),
                Map.entry("pin-gui.behavior.update-interval-ticks", 20),
                Map.entry("pin-gui.behavior.error-display-ticks", 100),
                Map.entry("pin-gui.behavior.close-spam-max-attempts", 5),
                Map.entry("pin-gui.behavior.kick-on-exit", true),
                Map.entry("pin-gui.behavior.reopen-on-close", true),
                Map.entry("pin-gui.items.filler-material", "BLACK_STAINED_GLASS_PANE"),
                Map.entry("pin-gui.items.error-material", "RED_STAINED_GLASS_PANE"),
                Map.entry("pin-gui.items.empty-digit-material", "GRAY_STAINED_GLASS_PANE"),
                Map.entry("pin-gui.items.confirm-disabled-material", "GRAY_DYE"),
                Map.entry("pin-gui.items.confirm-error-material", "RED_STAINED_GLASS_PANE"),
                Map.entry("pin-gui.items.head-fallback-material", "STONE_BUTTON"),
                Map.entry("player-settings.enabled", true),
                Map.entry("player-settings.inventory-hiding.enabled", true),
                Map.entry("player-settings.items.filler-material", "BLACK_STAINED_GLASS_PANE"),
                Map.entry("player-settings.items.password-material", "NAME_TAG"),
                Map.entry("player-settings.items.auth-mode-material", "COMPASS"),
                Map.entry("player-settings.items.pin-material", "TRIPWIRE_HOOK"),
                Map.entry("player-settings.items.two-factor-material", "ENDER_EYE"),
                Map.entry("player-settings.items.security-question-material", "WRITABLE_BOOK"),
                Map.entry("player-settings.items.recovery-material", "TOTEM_OF_UNDYING"),
                Map.entry("player-settings.items.backup-codes-material", "PAPER"),
                Map.entry("player-settings.items.session-material", "CLOCK"),
                Map.entry("player-settings.items.account-info-material", "BOOK"),
                Map.entry("player-settings.items.refresh-material", "SUNFLOWER"),
                Map.entry("player-settings.items.close-material", "BARRIER"),
                Map.entry("player-settings.items.back-material", "ARROW"),
                Map.entry("player-settings.items.available-material", "LIME_DYE"),
                Map.entry("player-settings.items.unavailable-material", "RED_DYE"),
                Map.entry("player-settings.items.info-security-material", "SHIELD"),
                Map.entry("player-settings.items.info-activity-material", "CLOCK"),
                Map.entry("player-settings.items.info-storage-material", "CHEST"),
                Map.entry("player-settings.items.password-status-material", "NAME_TAG"),
                Map.entry("player-settings.items.password-security-material", "SHIELD"),
                Map.entry("player-settings.items.password-change-material", "WRITABLE_BOOK"),
                Map.entry("player-settings.items.password-create-material", "LIME_DYE"),
                Map.entry("player-settings.items.password-hint-material", "LANTERN"),
                Map.entry("player-settings.items.pin-status-material", "TRIPWIRE_HOOK"),
                Map.entry("player-settings.items.pin-create-material", "LIME_DYE"),
                Map.entry("player-settings.items.pin-change-material", "WRITABLE_BOOK"),
                Map.entry("player-settings.items.pin-mode-material", "COMPASS"),
                Map.entry("player-settings.items.pin-reset-material", "RECOVERY_COMPASS"),
                Map.entry("player-settings.items.pin-info-material", "LANTERN"),
                Map.entry("player-settings.items.two-factor-status-enabled-material", "ENDER_EYE"),
                Map.entry("player-settings.items.two-factor-status-disabled-material", "ENDER_PEARL"),
                Map.entry("player-settings.items.two-factor-enable-material", "LIME_DYE"),
                Map.entry("player-settings.items.two-factor-disable-material", "RED_DYE"),
                Map.entry("player-settings.items.two-factor-security-material", "SHIELD"),
                Map.entry("player-settings.items.recovery-status-material", "RECOVERY_COMPASS"),
                Map.entry("player-settings.items.recovery-question-material", "WRITABLE_BOOK"),
                Map.entry("player-settings.items.recovery-method-material", "TOTEM_OF_UNDYING"),
                Map.entry("player-settings.items.recovery-backup-codes-material", "PAPER"),
                Map.entry("player-settings.items.recovery-info-material", "SHIELD"),
                Map.entry("player-settings.items.session-status-material", "CLOCK"),
                Map.entry("player-settings.items.session-auto-login-enabled-material", "LIME_DYE"),
                Map.entry("player-settings.items.session-auto-login-disabled-material", "GRAY_DYE"),
                Map.entry("player-settings.items.session-active-material", "ENDER_EYE"),
                Map.entry("player-settings.items.session-inactive-material", "ENDER_PEARL"),
                Map.entry("player-settings.items.session-revoke-material", "REDSTONE"),
                Map.entry("player-settings.items.confirm-warning-material", "REDSTONE_TORCH"),
                Map.entry("player-settings.items.confirm-material", "LIME_DYE"),
                Map.entry("player-settings.items.cancel-material", "RED_DYE"),
                Map.entry("player-settings.refresh-feedback.main.enabled", true),
                Map.entry("player-settings.refresh-feedback.main.fill-material", "LIME_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.main.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.account-menu.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.account-menu.fill-material", "LIGHT_BLUE_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.account-menu.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.auth-mode.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.auth-mode.fill-material", "LIGHT_BLUE_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.auth-mode.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.account-info.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.account-info.fill-material", "WHITE_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.account-info.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.password-management.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.password-management.fill-material", "YELLOW_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.password-management.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.pin-management.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.pin-management.fill-material", "YELLOW_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.pin-management.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.two-factor.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.two-factor.fill-material", "PURPLE_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.two-factor.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.recovery-management.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.recovery-management.fill-material", "LIME_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.recovery-management.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.recovery-method.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.recovery-method.fill-material", "ORANGE_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.recovery-method.duration-seconds", 1.0),
                Map.entry("player-settings.refresh-feedback.guis.session-management.enabled", false),
                Map.entry("player-settings.refresh-feedback.guis.session-management.fill-material", "CYAN_STAINED_GLASS_PANE"),
                Map.entry("player-settings.refresh-feedback.guis.session-management.duration-seconds", 1.0),
                Map.entry("player-settings.error-feedback.enabled", true),
                Map.entry("player-settings.error-feedback.suppress-chat-when-shown", true),
                Map.entry("player-settings.error-feedback.fill-material", "RED_STAINED_GLASS_PANE"),
                Map.entry("player-settings.error-feedback.duration-seconds", 2.0),
                Map.entry("player-settings.error-feedback.mode", "MESSAGE"),
                Map.entry("player-settings.error-feedback.custom-title", "<red>Action unavailable"),
                Map.entry("player-settings.password-input.clear-chat-lines", 80),
                Map.entry("player-settings.password-input.timeout-seconds", 60),
                Map.entry("player-settings.password-input.hide-incoming-chat", true),
                Map.entry("player-settings.password-input.block-commands", true),
                Map.entry("player-settings.password-input.cancel-words", List.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri")),
                Map.entry("player-settings.two-factor-input.clear-chat-lines", 80),
                Map.entry("player-settings.two-factor-input.timeout-seconds", 60),
                Map.entry("player-settings.two-factor-input.hide-incoming-chat", true),
                Map.entry("player-settings.two-factor-input.block-commands", true),
                Map.entry("player-settings.two-factor-input.cancel-words", List.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri")),
                Map.entry("player-settings.recovery-input.clear-chat-lines", 80),
                Map.entry("player-settings.recovery-input.timeout-seconds", 60),
                Map.entry("player-settings.recovery-input.hide-incoming-chat", true),
                Map.entry("player-settings.recovery-input.block-commands", true),
                Map.entry("player-settings.recovery-input.cancel-words", List.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri")),
                Map.entry("admin-control-center.enabled", true),
                Map.entry("admin-control-center.inventory-hiding.enabled", true),
                Map.entry("admin-control-center.items.filler-material", "BLACK_STAINED_GLASS_PANE"),
                Map.entry("admin-control-center.items.player-search-material", "COMPASS"),
                Map.entry("admin-control-center.items.player-profile-material", "PLAYER_HEAD"),
                Map.entry("admin-control-center.items.sessions-material", "CLOCK"),
                Map.entry("admin-control-center.items.credentials-material", "NAME_TAG"),
                Map.entry("admin-control-center.items.center-material", "SHIELD"),
                Map.entry("admin-control-center.items.linked-accounts-material", "RECOVERY_COMPASS"),
                Map.entry("admin-control-center.items.diagnostics-material", "COMPARATOR"),
                Map.entry("admin-control-center.items.notifications-material", "BELL"),
                Map.entry("admin-control-center.items.settings-material", "REPEATER"),
                Map.entry("admin-control-center.items.back-material", "ARROW"),
                Map.entry("admin-control-center.items.refresh-material", "SUNFLOWER"),
                Map.entry("admin-control-center.items.close-material", "BARRIER"),
                Map.entry("admin-control-center.player-search.live-search-min-characters", 3),
                Map.entry("admin-control-center.player-search.max-input-length", 16),
                Map.entry("admin-control-center.player-search.live-result-limit", 9),
                Map.entry("admin-control-center.player-search.results-page-size", 27),
                Map.entry("admin-control-center.player-search.max-results", 180),
                Map.entry("admin-control-center.player-search.include-bukkit-offline-cache", true),
                Map.entry("admin-control-center.player-search.max-offline-cache-scan", 1000),
                Map.entry("admin-control-center.player-search.items.info-material", "WRITABLE_BOOK"),
                Map.entry("admin-control-center.player-search.items.keyboard-key-material", "LIGHT_BLUE_STAINED_GLASS_PANE"),
                Map.entry("admin-control-center.player-search.items.waiting-material", "GRAY_DYE"),
                Map.entry("admin-control-center.player-search.items.no-results-material", "BARRIER"),
                Map.entry("admin-control-center.player-search.items.back-material", "ARROW"),
                Map.entry("admin-control-center.player-search.items.delete-material", "REDSTONE_TORCH"),
                Map.entry("admin-control-center.player-search.items.clear-material", "RED_DYE"),
                Map.entry("admin-control-center.player-search.items.search-material", "COMPASS"),
                Map.entry("admin-control-center.player-search.items.chat-search-material", "OAK_SIGN"),
                Map.entry("admin-control-center.player-search.items.previous-material", "ARROW"),
                Map.entry("admin-control-center.player-search.items.next-material", "SPECTRAL_ARROW"),
                Map.entry("admin-control-center.player-search.items.refresh-material", "SUNFLOWER"),
                Map.entry("admin-control-center.player-search.items.close-material", "BARRIER"),
                Map.entry("admin-control-center.player-search.items.auth-status-material", "SHIELD"),
                Map.entry("admin-control-center.player-search.items.auth-login-material", "LIME_DYE"),
                Map.entry("admin-control-center.player-search.items.auth-password-material", "NAME_TAG"),
                Map.entry("admin-control-center.player-search.items.auth-pin-material", "TRIPWIRE_HOOK"),
                Map.entry("admin-control-center.player-search.items.auth-two-factor-material", "ENDER_EYE"),
                Map.entry("admin-control-center.player-search.items.auth-recovery-material", "TOTEM_OF_UNDYING"),
                Map.entry("admin-control-center.player-search.items.auth-session-material", "CLOCK"),
                Map.entry("admin-control-center.player-search.items.auth-activity-material", "COMPARATOR"),
                Map.entry("admin-control-center.player-search.items.session-material", "CLOCK"),
                Map.entry("admin-control-center.player-search.items.session-system-material", "CLOCK"),
                Map.entry("admin-control-center.player-search.items.session-active-material", "ENDER_EYE"),
                Map.entry("admin-control-center.player-search.items.session-inactive-material", "ENDER_PEARL"),
                Map.entry("admin-control-center.player-search.items.session-target-material", "PLAYER_HEAD"),
                Map.entry("admin-control-center.player-search.items.session-info-material", "BOOK"),
                Map.entry("admin-control-center.player-search.items.session-clear-material", "REDSTONE"),
                Map.entry("admin-control-center.player-search.items.session-unlogin-material", "CRIMSON_DOOR"),
                Map.entry("admin-control-center.player-search.items.session-confirm-material", "LIME_DYE"),
                Map.entry("admin-control-center.player-search.items.session-cancel-material", "RED_DYE"),
                Map.entry("admin-control-center.player-search.items.credentials-material", "NAME_TAG"),
                Map.entry("admin-control-center.player-search.items.credential-password-material", "NAME_TAG"),
                Map.entry("admin-control-center.player-search.items.credential-pin-material", "TRIPWIRE_HOOK"),
                Map.entry("admin-control-center.player-search.items.credential-auth-mode-material", "COMPARATOR"),
                Map.entry("admin-control-center.player-search.items.credential-info-material", "BOOK"),
                Map.entry("admin-control-center.player-search.items.credential-change-password-material", "WRITABLE_BOOK"),
                Map.entry("admin-control-center.player-search.items.credential-set-pin-material", "REDSTONE_TORCH"),
                Map.entry("admin-control-center.player-search.items.credential-reset-pin-material", "REDSTONE"),
                Map.entry("admin-control-center.player-search.items.credential-confirm-material", "LIME_DYE"),
                Map.entry("admin-control-center.player-search.items.credential-cancel-material", "RED_DYE"),
                Map.entry("admin-control-center.player-search.items.security-material", "ENDER_EYE"),
                Map.entry("admin-control-center.player-search.items.security-two-factor-material", "ENDER_EYE"),
                Map.entry("admin-control-center.player-search.items.security-recovery-material", "TOTEM_OF_UNDYING"),
                Map.entry("admin-control-center.player-search.items.security-question-material", "WRITABLE_BOOK"),
                Map.entry("admin-control-center.player-search.items.security-info-material", "BOOK"),
                Map.entry("admin-control-center.player-search.items.security-reset-two-factor-material", "REDSTONE"),
                Map.entry("admin-control-center.player-search.items.security-reset-question-material", "RED_DYE"),
                Map.entry("admin-control-center.player-search.items.security-backup-codes-material", "PAPER"),
                Map.entry("admin-control-center.player-search.items.security-confirm-material", "LIME_DYE"),
                Map.entry("admin-control-center.player-search.items.security-cancel-material", "RED_DYE"),
                Map.entry("admin-control-center.player-search.items.unregister-material", "REDSTONE"),
                Map.entry("admin-control-center.player-search.items.unregister-account-material", "PLAYER_HEAD"),
                Map.entry("admin-control-center.player-search.items.unregister-security-material", "SHIELD"),
                Map.entry("admin-control-center.player-search.items.unregister-danger-material", "TNT"),
                Map.entry("admin-control-center.player-search.items.unregister-action-material", "REDSTONE_BLOCK"),
                Map.entry("admin-control-center.player-search.items.unregister-confirm-material", "LIME_DYE"),
                Map.entry("admin-control-center.player-search.items.unregister-cancel-material", "RED_DYE"),
                Map.entry("admin-control-center.player-search.items.linked-material", "RECOVERY_COMPASS"),
                Map.entry("admin-control-center.player-search.items.linked-ip-material", "COMPASS"),
                Map.entry("admin-control-center.player-search.items.linked-summary-material", "WRITABLE_BOOK"),
                Map.entry("admin-control-center.player-search.items.linked-risk-material", "REDSTONE_TORCH"),
                Map.entry("admin-control-center.player-search.items.linked-list-material", "PLAYER_HEAD"),
                Map.entry("admin-control-center.player-search.items.linked-account-material", "PLAYER_HEAD"),
                Map.entry("admin-control-center.player-search.items.linked-empty-material", "BARRIER"),
                Map.entry("admin-control-center.player-search.items.diagnostics-material", "COMPARATOR"),
                Map.entry("admin-control-center.player-search.chat-input.enabled", true),
                Map.entry("admin-control-center.player-search.chat-input.clear-chat-lines", 40),
                Map.entry("admin-control-center.player-search.chat-input.timeout-seconds", 45),
                Map.entry("admin-control-center.player-search.chat-input.hide-incoming-chat", true),
                Map.entry("admin-control-center.player-search.chat-input.block-commands", true),
                Map.entry("admin-control-center.player-search.chat-input.cancel-words", List.of("cancel", "exit", "back", "iptal", "çıkış", "cikis", "geri dön", "geri don", "geri")),
                Map.entry("admin-control-center.refresh-feedback.enabled", true),
                Map.entry("admin-control-center.refresh-feedback.fill-material", "LIME_STAINED_GLASS_PANE"),
                Map.entry("admin-control-center.refresh-feedback.duration-seconds", 1.0),
                Map.entry("admin-control-center.error-feedback.enabled", true),
                Map.entry("admin-control-center.error-feedback.suppress-chat-when-shown", true),
                Map.entry("admin-control-center.error-feedback.fill-material", "RED_STAINED_GLASS_PANE"),
                Map.entry("admin-control-center.error-feedback.duration-seconds", 2.0),
                Map.entry("admin-control-center.error-feedback.mode", "MESSAGE"),
                Map.entry("admin-control-center.error-feedback.custom-title", "<red>Action unavailable")
        );

        for (Map.Entry<String, Object> entry : defaults.entrySet()) {
            if (!getGuiConfig().isSet(entry.getKey())) {
                getGuiConfig().set(entry.getKey(), entry.getValue());
                addedGuiKeys.add(entry.getKey());
                changed = true;
            }
        }

        List<String> disabledRefreshFeedbackKeys = new ArrayList<>();
        if (getGuiConfig().getBoolean("player-settings.refresh-feedback.main.enabled", true)) {
            for (String path : List.of(
                    "player-settings.refresh-feedback.guis.account-menu.enabled",
                    "player-settings.refresh-feedback.guis.auth-mode.enabled",
                    "player-settings.refresh-feedback.guis.account-info.enabled",
                    "player-settings.refresh-feedback.guis.password-management.enabled",
                    "player-settings.refresh-feedback.guis.pin-management.enabled",
                    "player-settings.refresh-feedback.guis.two-factor.enabled",
                    "player-settings.refresh-feedback.guis.recovery-management.enabled",
                    "player-settings.refresh-feedback.guis.recovery-method.enabled",
                    "player-settings.refresh-feedback.guis.session-management.enabled")) {
                if (getGuiConfig().getBoolean(path, false)) {
                    getGuiConfig().set(path, false);
                    disabledRefreshFeedbackKeys.add(path);
                    changed = true;
                }
            }
        }

        if (changed) {
            saveGuiConfig();
        }
        if (!addedGuiKeys.isEmpty()) {
            logMissingSettingAdditions("gui.yml", addedGuiKeys);
        }
        if (!disabledRefreshFeedbackKeys.isEmpty()) {
            Map<String, String> placeholders = Map.of(
                    "count", String.valueOf(disabledRefreshFeedbackKeys.size()),
                    "keys", String.join(", ", disabledRefreshFeedbackKeys)
            );
            logWarning(
                    getLocalizedConsoleMessage("tr", "messages.console-refresh-feedback-child-toggles-disabled", placeholders),
                    getLocalizedConsoleMessage("en", "messages.console-refresh-feedback-child-toggles-disabled", placeholders)
            );
        }
        syncConfigFileLayout("gui.yml", getGuiConfig(), this::reloadGuiConfig);
    }

    private void saveGuiConfig() {
        try {
            getGuiConfig().save(guiFile);
        } catch (IOException e) {
            logWarning("gui.yml kaydedilemedi.", "Could not save gui.yml.");
            e.printStackTrace();
        }
    }

    private void saveDefaultSoundsFile() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        File file = new File(getDataFolder(), "sounds.yml");
        if (!file.exists()) {
            saveResource("sounds.yml", false);
        }
    }

    private void reloadSoundsConfig() {
        soundsFile = new File(getDataFolder(), "sounds.yml");
        if (!soundsFile.exists()) {
            saveDefaultSoundsFile();
        }
        soundsConfig = YamlConfiguration.loadConfiguration(soundsFile);
    }

    public FileConfiguration getSoundsConfig() {
        if (soundsConfig == null) {
            reloadSoundsConfig();
        }
        return soundsConfig;
    }

    private boolean migrateSoundsConfigToSoundsFile() {
        boolean changed = false;
        boolean soundsChanged = false;

        if (getConfig().isSet("auth-settings.sounds.enabled")) {
            getSoundsConfig().set("sounds.enabled", getConfig().get("auth-settings.sounds.enabled"));
            getConfig().set("auth-settings.sounds.enabled", null);
            changed = true;
            soundsChanged = true;
        }

        Map<String, String> migratedSections = Map.ofEntries(
                Map.entry("auth-settings.sounds.register-success", "sounds.register-success"),
                Map.entry("auth-settings.sounds.login-success", "sounds.login-success"),
                Map.entry("auth-settings.sounds.two-factor-success", "sounds.two-factor-success"),
                Map.entry("auth-settings.sounds.wrong-password", "sounds.wrong-password"),
                Map.entry("auth-settings.sounds.pin-gui-click", "sounds.pin-gui-click"),
                Map.entry("auth-settings.sounds.pin-gui-confirm", "sounds.pin-gui-confirm"),
                Map.entry("auth-settings.sounds.pin-gui-open", "sounds.pin-gui-open"),
                Map.entry("auth-settings.sounds.pin-gui-close", "sounds.pin-gui-close"),
                Map.entry("auth-settings.sounds.pin-gui-wrong", "sounds.pin-gui-wrong"),
                Map.entry("auth-settings.sounds.pin-gui-disabled-confirm", "sounds.pin-gui-disabled-confirm"),
                Map.entry("auth-settings.sounds.pin-gui-success", "sounds.pin-gui-success"),
                Map.entry("auth-settings.captcha.success-sound", "sounds.captcha-success")
        );
        List<String> soundKeys = List.of("enabled", "sound", "volume", "pitch", "repeat-times", "repeat-interval-ticks");

        for (Map.Entry<String, String> entry : migratedSections.entrySet()) {
            String oldSection = entry.getKey();
            String newSection = entry.getValue();
            boolean sectionChanged = false;
            for (String key : soundKeys) {
                String oldPath = oldSection + "." + key;
                String newPath = newSection + "." + key;
                if (getConfig().isSet(oldPath)) {
                    getSoundsConfig().set(newPath, getConfig().get(oldPath));
                    sectionChanged = true;
                    soundsChanged = true;
                }
            }
            if (sectionChanged || getConfig().isSet(oldSection)) {
                getConfig().set(oldSection, null);
                changed = true;
            }
        }

        if (getConfig().isSet("auth-settings.sounds")) {
            getConfig().set("auth-settings.sounds", null);
            changed = true;
        }
        if (soundsChanged) {
            saveSoundsConfig();
            logConfigInfo(
                    "Ses ayarlari sounds.yml dosyasina tasindi.",
                    "Sound settings were moved to sounds.yml."
            );
        }
        return changed;
    }

    private void validateSoundsConfig() {
        boolean changed = false;
        List<String> addedSoundKeys = new ArrayList<>();
        Map<String, Object> defaults = Map.ofEntries(
                Map.entry("sounds.enabled", true),
                Map.entry("sounds.register-success.enabled", true),
                Map.entry("sounds.register-success.sound", "entity.ender_dragon.growl"),
                Map.entry("sounds.register-success.volume", 1.0),
                Map.entry("sounds.register-success.pitch", 1.0),
                Map.entry("sounds.register-success.repeat-times", 2),
                Map.entry("sounds.register-success.repeat-interval-ticks", 6),
                Map.entry("sounds.login-success.enabled", true),
                Map.entry("sounds.login-success.sound", "entity.player.levelup"),
                Map.entry("sounds.login-success.volume", 1.0),
                Map.entry("sounds.login-success.pitch", 1.0),
                Map.entry("sounds.login-success.repeat-times", 2),
                Map.entry("sounds.login-success.repeat-interval-ticks", 6),
                Map.entry("sounds.two-factor-success.enabled", true),
                Map.entry("sounds.two-factor-success.sound", "entity.player.levelup"),
                Map.entry("sounds.two-factor-success.volume", 1.0),
                Map.entry("sounds.two-factor-success.pitch", 1.35),
                Map.entry("sounds.two-factor-success.repeat-times", 2),
                Map.entry("sounds.two-factor-success.repeat-interval-ticks", 5),
                Map.entry("sounds.wrong-password.enabled", true),
                Map.entry("sounds.wrong-password.sound", "entity.item.break"),
                Map.entry("sounds.wrong-password.volume", 1.0),
                Map.entry("sounds.wrong-password.pitch", 1.0),
                Map.entry("sounds.wrong-password.repeat-times", 1),
                Map.entry("sounds.wrong-password.repeat-interval-ticks", 4),
                Map.entry("sounds.pin-gui-click.enabled", true),
                Map.entry("sounds.pin-gui-click.sound", "ui.button.click"),
                Map.entry("sounds.pin-gui-click.volume", 0.6),
                Map.entry("sounds.pin-gui-click.pitch", 1.2),
                Map.entry("sounds.pin-gui-click.repeat-times", 1),
                Map.entry("sounds.pin-gui-click.repeat-interval-ticks", 1),
                Map.entry("sounds.pin-gui-confirm.enabled", true),
                Map.entry("sounds.pin-gui-confirm.sound", "entity.experience_orb.pickup"),
                Map.entry("sounds.pin-gui-confirm.volume", 0.8),
                Map.entry("sounds.pin-gui-confirm.pitch", 1.4),
                Map.entry("sounds.pin-gui-confirm.repeat-times", 1),
                Map.entry("sounds.pin-gui-confirm.repeat-interval-ticks", 1),
                Map.entry("sounds.pin-gui-open.enabled", true),
                Map.entry("sounds.pin-gui-open.sound", "block.note_block.pling"),
                Map.entry("sounds.pin-gui-open.volume", 0.5),
                Map.entry("sounds.pin-gui-open.pitch", 1.4),
                Map.entry("sounds.pin-gui-open.repeat-times", 1),
                Map.entry("sounds.pin-gui-open.repeat-interval-ticks", 1),
                Map.entry("sounds.pin-gui-close.enabled", true),
                Map.entry("sounds.pin-gui-close.sound", "block.chest.close"),
                Map.entry("sounds.pin-gui-close.volume", 0.5),
                Map.entry("sounds.pin-gui-close.pitch", 1.0),
                Map.entry("sounds.pin-gui-close.repeat-times", 1),
                Map.entry("sounds.pin-gui-close.repeat-interval-ticks", 1),
                Map.entry("sounds.pin-gui-wrong.enabled", true),
                Map.entry("sounds.pin-gui-wrong.sound", "entity.villager.no"),
                Map.entry("sounds.pin-gui-wrong.volume", 1.0),
                Map.entry("sounds.pin-gui-wrong.pitch", 0.9),
                Map.entry("sounds.pin-gui-wrong.repeat-times", 1),
                Map.entry("sounds.pin-gui-wrong.repeat-interval-ticks", 1),
                Map.entry("sounds.pin-gui-disabled-confirm.enabled", true),
                Map.entry("sounds.pin-gui-disabled-confirm.sound", "entity.villager.no"),
                Map.entry("sounds.pin-gui-disabled-confirm.volume", 0.8),
                Map.entry("sounds.pin-gui-disabled-confirm.pitch", 0.7),
                Map.entry("sounds.pin-gui-disabled-confirm.repeat-times", 1),
                Map.entry("sounds.pin-gui-disabled-confirm.repeat-interval-ticks", 1),
                Map.entry("sounds.pin-gui-success.enabled", true),
                Map.entry("sounds.pin-gui-success.sound", "entity.player.levelup"),
                Map.entry("sounds.pin-gui-success.volume", 1.0),
                Map.entry("sounds.pin-gui-success.pitch", 1.1),
                Map.entry("sounds.pin-gui-success.repeat-times", 1),
                Map.entry("sounds.pin-gui-success.repeat-interval-ticks", 1),
                Map.entry("sounds.captcha-success.enabled", true),
                Map.entry("sounds.captcha-success.sound", "entity.experience_orb.pickup"),
                Map.entry("sounds.captcha-success.volume", 1.0),
                Map.entry("sounds.captcha-success.pitch", 1.4),
                Map.entry("sounds.captcha-success.repeat-times", 1),
                Map.entry("sounds.captcha-success.repeat-interval-ticks", 1),
                Map.entry("sounds.player-settings-open.enabled", true),
                Map.entry("sounds.player-settings-open.sound", "block.chest.open"),
                Map.entry("sounds.player-settings-open.volume", 0.6),
                Map.entry("sounds.player-settings-open.pitch", 1.15),
                Map.entry("sounds.player-settings-open.repeat-times", 1),
                Map.entry("sounds.player-settings-open.repeat-interval-ticks", 1),
                Map.entry("sounds.player-settings-click.enabled", true),
                Map.entry("sounds.player-settings-click.sound", "ui.button.click"),
                Map.entry("sounds.player-settings-click.volume", 0.5),
                Map.entry("sounds.player-settings-click.pitch", 1.2),
                Map.entry("sounds.player-settings-click.repeat-times", 1),
                Map.entry("sounds.player-settings-click.repeat-interval-ticks", 1),
                Map.entry("sounds.player-settings-confirm.enabled", true),
                Map.entry("sounds.player-settings-confirm.sound", "entity.experience_orb.pickup"),
                Map.entry("sounds.player-settings-confirm.volume", 0.7),
                Map.entry("sounds.player-settings-confirm.pitch", 1.4),
                Map.entry("sounds.player-settings-confirm.repeat-times", 1),
                Map.entry("sounds.player-settings-confirm.repeat-interval-ticks", 1),
                Map.entry("sounds.player-settings-refresh.enabled", true),
                Map.entry("sounds.player-settings-refresh.sound", "block.note_block.pling"),
                Map.entry("sounds.player-settings-refresh.volume", 0.6),
                Map.entry("sounds.player-settings-refresh.pitch", 1.6),
                Map.entry("sounds.player-settings-refresh.repeat-times", 1),
                Map.entry("sounds.player-settings-refresh.repeat-interval-ticks", 1),
                Map.entry("sounds.player-settings-close.enabled", true),
                Map.entry("sounds.player-settings-close.sound", "block.chest.close"),
                Map.entry("sounds.player-settings-close.volume", 0.6),
                Map.entry("sounds.player-settings-close.pitch", 1.0),
                Map.entry("sounds.player-settings-close.repeat-times", 1),
                Map.entry("sounds.player-settings-close.repeat-interval-ticks", 1),
                Map.entry("sounds.admin-control-center-open.enabled", true),
                Map.entry("sounds.admin-control-center-open.sound", "block.ender_chest.open"),
                Map.entry("sounds.admin-control-center-open.volume", 0.7),
                Map.entry("sounds.admin-control-center-open.pitch", 1.0),
                Map.entry("sounds.admin-control-center-open.repeat-times", 1),
                Map.entry("sounds.admin-control-center-open.repeat-interval-ticks", 1),
                Map.entry("sounds.admin-control-center-click.enabled", true),
                Map.entry("sounds.admin-control-center-click.sound", "ui.button.click"),
                Map.entry("sounds.admin-control-center-click.volume", 0.6),
                Map.entry("sounds.admin-control-center-click.pitch", 1.1),
                Map.entry("sounds.admin-control-center-click.repeat-times", 1),
                Map.entry("sounds.admin-control-center-click.repeat-interval-ticks", 1),
                Map.entry("sounds.admin-control-center-refresh.enabled", true),
                Map.entry("sounds.admin-control-center-refresh.sound", "block.note_block.pling"),
                Map.entry("sounds.admin-control-center-refresh.volume", 0.7),
                Map.entry("sounds.admin-control-center-refresh.pitch", 1.5),
                Map.entry("sounds.admin-control-center-refresh.repeat-times", 1),
                Map.entry("sounds.admin-control-center-refresh.repeat-interval-ticks", 1),
                Map.entry("sounds.admin-control-center-close.enabled", true),
                Map.entry("sounds.admin-control-center-close.sound", "block.ender_chest.close"),
                Map.entry("sounds.admin-control-center-close.volume", 0.7),
                Map.entry("sounds.admin-control-center-close.pitch", 1.0),
                Map.entry("sounds.admin-control-center-close.repeat-times", 1),
                Map.entry("sounds.admin-control-center-close.repeat-interval-ticks", 1),
                Map.entry("sounds.password-management-success.enabled", true),
                Map.entry("sounds.password-management-success.sound", "entity.player.levelup"),
                Map.entry("sounds.password-management-success.volume", 0.8),
                Map.entry("sounds.password-management-success.pitch", 1.2),
                Map.entry("sounds.password-management-success.repeat-times", 1),
                Map.entry("sounds.password-management-success.repeat-interval-ticks", 1)
        );

        for (Map.Entry<String, Object> entry : defaults.entrySet()) {
            if (!getSoundsConfig().isSet(entry.getKey())) {
                getSoundsConfig().set(entry.getKey(), entry.getValue());
                addedSoundKeys.add(entry.getKey());
                changed = true;
            }
        }

        if (changed) {
            saveSoundsConfig();
            logMissingSettingAdditions("sounds.yml", addedSoundKeys);
        }
        syncConfigFileLayout("sounds.yml", getSoundsConfig(), this::reloadSoundsConfig);
    }

    private void saveSoundsConfig() {
        try {
            getSoundsConfig().save(soundsFile);
        } catch (IOException e) {
            logWarning("sounds.yml kaydedilemedi.", "Could not save sounds.yml.");
            e.printStackTrace();
        }
    }

    private void backupConfigAndMessagesBeforeReload() {
        if (!getConfig().getBoolean("backups.reload.enabled", true)) return;

        try {
            File backupRoot = new File(getDataFolder(), getSafeBackupFolderName("backups.reload.folder", "backups/reload"));
            String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
            File backupFolder = new File(backupRoot, timestamp);

            int copied = 0;
            if (getConfig().getBoolean("backups.reload.include-config", true)) {
                copied += copyIfExists(new File(getDataFolder(), "config.yml"), new File(backupFolder, "config/config.yml"));
                copied += copyIfExists(new File(getDataFolder(), "gui.yml"), new File(backupFolder, "config/gui.yml"));
                copied += copyIfExists(new File(getDataFolder(), "sounds.yml"), new File(backupFolder, "config/sounds.yml"));
            }
            if (getConfig().getBoolean("backups.reload.include-messages", true)) {
                copied += copyYamlFiles(new File(getDataFolder(), "messages"), new File(backupFolder, "messages"));
            }
            if (getConfig().getBoolean("backups.reload.include-security-questions", true)) {
                copied += copyYamlFiles(new File(getDataFolder(), "security_questions"), new File(backupFolder, "security_questions"));
            }

            if (copied > 0) {
                cleanupOldReloadBackups(backupRoot);
                logConfigInfo(
                        "Reload öncesi " + copied + " dosya yedeklendi: " + backupFolder.getPath(),
                        "Backed up " + copied + " file(s) before reload: " + backupFolder.getPath()
                );
            }
        } catch (IOException e) {
            logWarning("Reload yedeği oluşturulamadı.", "Could not create reload backup.");
            e.printStackTrace();
        }
    }

    private int copyYamlFiles(File sourceFolder, File targetFolder) throws IOException {
        File[] files = sourceFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return 0;

        int copied = 0;
        for (File file : files) {
            copied += copyIfExists(file, new File(targetFolder, file.getName()));
        }
        return copied;
    }

    private int copyIfExists(File source, File target) throws IOException {
        if (!source.exists() || !source.isFile()) return 0;
        File parent = target.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        Files.copy(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        return 1;
    }

    private void cleanupOldReloadBackups(File backupRoot) {
        File[] folders = backupRoot.listFiles(File::isDirectory);
        if (folders == null) return;

        int max = Math.max(1, getConfig().getInt("backups.reload.max-backups-to-keep", 10));
        if (folders.length <= max) return;

        List<File> sorted = new ArrayList<>(List.of(folders));
        sorted.sort(Comparator.comparingLong(File::lastModified));
        for (int i = 0; i < sorted.size() - max; i++) {
            deleteRecursively(sorted.get(i));
        }
    }

    private void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        file.delete();
    }

    private String getSafeBackupFolderName(String path, String fallback) {
        String folderName = getConfig().getString(path, fallback);
        if (folderName == null || folderName.isBlank() || folderName.contains("..") || folderName.startsWith("/") || folderName.startsWith("\\")) {
            logWarning("Geçersiz yedek klasörü ayarı: " + path + ". Varsayılan klasör kullanılıyor.",
                    "Invalid backup folder config: " + path + ". Using default folder.");
            return fallback;
        }
        return folderName;
    }

    public void validateConfig() {
        boolean changed = false;
        List<String> addedConfigKeys = new ArrayList<>();

        if (!getConfig().isSet("auth-settings.captcha.kick-enabled")
                && getConfig().isSet("auth-settings.captcha.kick-on-fail")) {
            getConfig().set("auth-settings.captcha.kick-enabled",
                    getConfig().getBoolean("auth-settings.captcha.kick-on-fail", true));
            addedConfigKeys.add("auth-settings.captcha.kick-enabled");
            changed = true;
        }

        if (getConfig().isSet("auth-settings.prompts.interval-ticks")) {
            long legacyPromptInterval = getConfig().getLong("auth-settings.prompts.interval-ticks", 200L);
            if (!getConfig().isSet("auth-settings.prompts.captcha-interval-ticks")) {
                getConfig().set("auth-settings.prompts.captcha-interval-ticks", legacyPromptInterval);
                addedConfigKeys.add("auth-settings.prompts.captcha-interval-ticks");
                changed = true;
            }
            if (!getConfig().isSet("auth-settings.prompts.login-interval-ticks")) {
                getConfig().set("auth-settings.prompts.login-interval-ticks", legacyPromptInterval);
                addedConfigKeys.add("auth-settings.prompts.login-interval-ticks");
                changed = true;
            }
            if (!getConfig().isSet("auth-settings.prompts.register-interval-ticks")) {
                getConfig().set("auth-settings.prompts.register-interval-ticks", legacyPromptInterval);
                addedConfigKeys.add("auth-settings.prompts.register-interval-ticks");
                changed = true;
            }
        }

        if (migratePinGuiConfigToGuiFile()) {
            changed = true;
        }
        if (migrateSoundsConfigToSoundsFile()) {
            changed = true;
        }
        if (syncCategorizedAuthConfig()) {
            changed = true;
        }

        Map<String, Object> defaults = Map.ofEntries(
                Map.entry("console-language", "en"),
                Map.entry("console-text-mode", "ascii"),
                Map.entry("default-language", "TR"),
                Map.entry("prefix", "<yellow>[AethelGuard] </yellow>"),
                Map.entry("database.enabled", false),
                Map.entry("database.host", "localhost"),
                Map.entry("database.port", 3306),
                Map.entry("database.database", "aethelguard"),
                Map.entry("database.username", "root"),
                Map.entry("database.password", "password"),
                Map.entry("database.table-name", "aethelguard_auth"),
                Map.entry("database.use-ssl", false),
                Map.entry("database.allow-public-key-retrieval", true),
                Map.entry("database.server-timezone", "UTC"),
                Map.entry("database.pool.maximum-size", 10),
                Map.entry("database.pool.minimum-idle", 2),
                Map.entry("database.pool.connection-timeout-ms", 10000),
                Map.entry("database.pool.idle-timeout-ms", 600000),
                Map.entry("database.pool.max-lifetime-ms", 1800000),
                Map.entry("auth-settings.teleport-to-void", true),
                Map.entry("auth-settings.apply-blindness", true),
                Map.entry("auth-settings.clear-chat-on-auth", true),
                Map.entry("auth-settings.log-unauthenticated-command-attempts", true),
                Map.entry("auth-settings.reload.reauth-online-players", true),
                Map.entry("auth-settings.temporary-lockout.enabled", true),
                Map.entry("auth-settings.temporary-lockout.duration-minutes", 5),
                Map.entry("auth-settings.registration.ip-limit.enabled", true),
                Map.entry("auth-settings.registration.ip-limit.max-accounts", 2),
                Map.entry("auth-settings.registration.ip-limit.bypass-permission", "aethelguard.bypass.iplimit"),
                Map.entry("auth-settings.password-policy.enabled", true),
                Map.entry("auth-settings.password-policy.min-length", 4),
                Map.entry("auth-settings.password-policy.max-length", 64),
                Map.entry("auth-settings.password-policy.require-letter", false),
                Map.entry("auth-settings.password-policy.require-number", false),
                Map.entry("auth-settings.password-policy.block-username", true),
                Map.entry("auth-settings.password-policy.allow-turkish-characters", true),
                Map.entry("auth-settings.password-policy.allow-punctuation", true),
                Map.entry("auth-settings.password-policy.allow-non-alphabet-symbols", false),
                Map.entry("auth-settings.password-policy.blocked-words", List.of("admin", "password", "sifre", "şifre", "123456", "qwerty", "fuck", "shit", "bitch", "asshole", "bastard", "dick", "pussy", "cunt", "orospu", "amk", "aq", "siktir", "sik", "pic", "piç", "yarrak", "göt", "got")),
                Map.entry("auth-settings.pin.enabled", false),
                Map.entry("auth-settings.pin.default-auth-mode", "PASSWORD"),
                Map.entry("auth-settings.pin.allow-player-auth-mode-change", true),
                Map.entry("auth-settings.pin.invalid-hash-action", "ALLOW_PASSWORD_FALLBACK"),
                Map.entry("auth-settings.pin.allow-password-fallback-when-pin-invalid", true),
                Map.entry("auth-settings.pin.numeric-only", true),
                Map.entry("auth-settings.pin.allow-repeated-digits", false),
                Map.entry("auth-settings.pin.allow-sequential-digits", false),
                Map.entry("auth-settings.pin.block-common-pins", true),
                Map.entry("auth-settings.pin.common-pins", List.of("0000", "1111", "1234", "123456", "1212", "7777", "2580", "0852")),
                Map.entry("auth-settings.pin.wrong-pin.max-attempts", 3),
                Map.entry("auth-settings.pin.wrong-pin.kick-enabled", true),
                Map.entry("adaptive-security.enabled", true),
                Map.entry("adaptive-security.trusted-ip-captcha-bypass.enabled", true),
                Map.entry("adaptive-security.trusted-ip-captcha-bypass.window-minutes", 30),
                Map.entry("adaptive-security.trusted-ip-captcha-bypass.required-successful-logins", 3),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.enabled", true),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.manual-suspicious-ips", List.of()),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.reasons.max-accounts-per-ip", 3),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.reasons.max-current-wrong-attempts", 2),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.enabled", true),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.providers", List.of("IPWHOIS", "IPAPI")),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.min-detections", 1),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.timeout-ms", 2500),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.cache-minutes", 360),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.fail-open", true),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.check-private-ips", false),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.vpn-check.log-results", true),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.captcha-mode", "RANDOM_EXCEPT_NORMAL"),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.fixed-type", "MATH"),
                Map.entry("adaptive-security.suspicious-ip-extra-captcha.types", List.of("TEXT", "NUMERIC", "ALPHANUMERIC", "MATH")),
                Map.entry("recovery.enabled", true),
                Map.entry("recovery.offer-before-kick", true),
                Map.entry("recovery.security-questions.enabled", true),
                Map.entry("recovery.security-questions.require-after-register", true),
                Map.entry("recovery.backup-codes.enabled", true),
                Map.entry("recovery.backup-codes.count", 6),
                Map.entry("recovery.backup-codes.length", 10),
                Map.entry("security-cooldowns.enabled", true),
                Map.entry("security-cooldowns.commands.changepassword-hours", 72),
                Map.entry("security-cooldowns.commands.two-factor-setup-hours", 24),
                Map.entry("security-cooldowns.commands.two-factor-disable-hours", 72),
                Map.entry("security-cooldowns.commands.security-question-change-hours", 72),
                Map.entry("security-cooldowns.commands.recovery-method-change-hours", 72),
                Map.entry("security-cooldowns.commands.backup-code-generate-hours", 24),
                Map.entry("security-cooldowns.commands.recover-hours", 24),
                Map.entry("security-cooldowns.custom.enabled", true),
                Map.entry("security-cooldowns.custom.hours", 24),
                Map.entry("security-cooldowns.custom.commands", List.of()),
                Map.entry("auth-settings.captcha.enabled", true),
                Map.entry("auth-settings.captcha.types", List.of("MAP")),
                Map.entry("auth-settings.captcha.length", 5),
                Map.entry("auth-settings.captcha.case-sensitive", false),
                Map.entry("auth-settings.captcha.timeout-seconds", 60),
                Map.entry("auth-settings.captcha.cooldown-seconds", 2),
                Map.entry("auth-settings.captcha.max-attempts", 5),
                Map.entry("auth-settings.captcha.kick-enabled", true),
                Map.entry("auth-settings.captcha.map.give-item", true),
                Map.entry("auth-settings.captcha.map.item-name", "<yellow>Captcha"),
                Map.entry("auth-settings.two-factor.enabled", true),
                Map.entry("auth-settings.two-factor.issuer", "AethelGuard"),
                Map.entry("auth-settings.two-factor.code-window", 1),
                Map.entry("auth-settings.two-factor.timeout-ticks", 1200),
                Map.entry("auth-settings.sessions.enabled", true),
                Map.entry("auth-settings.sessions.duration-minutes", 10),
                Map.entry("auth-settings.sessions.match-ip", true),
                Map.entry("auth-settings.sessions.allow-player-control", true),
                Map.entry("auth-settings.void-zone.x", 0.0),
                Map.entry("auth-settings.void-zone.y", 1000.0),
                Map.entry("auth-settings.void-zone.z", 0.0),
                Map.entry("auth-settings.void-zone.use-player-world", true),
                Map.entry("auth-settings.void-zone.world", ""),
                Map.entry("auth-settings.effects.blindness-duration-ticks", 999999),
                Map.entry("auth-settings.effects.blindness-amplifier", 1),
                Map.entry("auth-settings.effects.lock-player-time", true),
                Map.entry("auth-settings.effects.locked-time", 18000),
                Map.entry("auth-settings.prompts.enabled", true),
                Map.entry("auth-settings.prompts.initial-delay-ticks", 20),
                Map.entry("auth-settings.prompts.captcha-repeat-enabled", true),
                Map.entry("auth-settings.prompts.captcha-interval-ticks", 200),
                Map.entry("auth-settings.prompts.login-repeat-enabled", true),
                Map.entry("auth-settings.prompts.login-interval-ticks", 200),
                Map.entry("auth-settings.prompts.register-repeat-enabled", true),
                Map.entry("auth-settings.prompts.register-interval-ticks", 200),
                Map.entry("auth-settings.prompts.pin-repeat-enabled", true),
                Map.entry("auth-settings.prompts.pin-interval-ticks", 200),
                Map.entry("auth-settings.prompts.setpin-repeat-enabled", true),
                Map.entry("auth-settings.prompts.setpin-interval-ticks", 200),
                Map.entry("auth-settings.prompts.security-question-repeat-enabled", true),
                Map.entry("auth-settings.prompts.security-question-interval-ticks", 200),
                Map.entry("auth-settings.prompts.two-factor-repeat-enabled", true),
                Map.entry("auth-settings.prompts.two-factor-interval-ticks", 200),
                Map.entry("auth-settings.bossbar.enabled", true),
                Map.entry("auth-settings.bossbar.color", "YELLOW"),
                Map.entry("auth-settings.bossbar.style", "SOLID"),
                Map.entry("auth-settings.bossbar.progress", 1.0),
                Map.entry("auth-settings.timeout.enabled", true),
                Map.entry("auth-settings.timeout.ticks", 1800),
                Map.entry("auth-settings.timeout.kick", true),
                Map.entry("auth-settings.restrictions.prevent-movement", true),
                Map.entry("auth-settings.restrictions.prevent-damage", true),
                Map.entry("auth-settings.restrictions.prevent-block-break", true),
                Map.entry("auth-settings.restrictions.prevent-block-place", true),
                Map.entry("auth-settings.restrictions.prevent-chat", true),
                Map.entry("auth-settings.restrictions.hide-chat-from-unauthenticated", true),
                Map.entry("auth-settings.commands.allowed", List.of("/login", "/giris", "/giriş", "/register", "/kayitol", "/kayit", "/kayıtol", "/pin", "/setpin", "/pinayarla", "/captcha", "/dogrula", "/doğrula", "/twofactor", "/2fa", "/authenticator", "/authy", "/recover", "/sifresifirla", "/şifresıfırla", "/kurtar")),
                Map.entry("auth-settings.wrong-password.max-attempts", 3),
                Map.entry("auth-settings.wrong-password.kick-enabled", true),
                Map.entry("console-logging.suppress-server-connection-logs", true),
                Map.entry("console-logging.log-auth-success", true),
                Map.entry("console-logging.log-auth-state-changes", true),
                Map.entry("console-logging.log-blocked-chat-attempts", true),
                Map.entry("console-logging.log-missing-setting-additions", true),
                Map.entry("console-logging.log-missing-setting-addition-details", false),
                Map.entry("console-logging.log-config-layout-corrections", true),
                Map.entry("console-logging.log-config-layout-correction-details", false),
                Map.entry("storage.local-users-folder", "users"),
                Map.entry("storage.date-format", "yyyy-MM-dd HH:mm:ss"),
                Map.entry("status.enabled", true),
                Map.entry("status.create-local-users-folder", true),
                Map.entry("status.user-index-file", "user-index.txt"),
                Map.entry("diagnostics.enabled", true),
                Map.entry("diagnostics.dump.enabled", true),
                Map.entry("diagnostics.dump.folder", "diagnostics"),
                Map.entry("diagnostics.mask-sensitive-data", true),
                Map.entry("diagnostics.include-player-ip", false),
                Map.entry("diagnostics.max-dumps-to-keep", 10),
                Map.entry("diagnostics.warn-invalid-pin-hash", true),
                Map.entry("backups.reload.enabled", true),
                Map.entry("backups.reload.folder", "backups/reload"),
                Map.entry("backups.reload.include-config", true),
                Map.entry("backups.reload.include-messages", true),
                Map.entry("backups.reload.include-security-questions", true),
                Map.entry("backups.reload.max-backups-to-keep", 10)
        );

        for (Map.Entry<String, Object> entry : defaults.entrySet()) {
            if (!getConfig().isSet(entry.getKey())) {
                logWarning("Ayarlarda eksik bulundu: " + entry.getKey() + ". Varsayılan değer atanıyor.",
                        "Missing config key: " + entry.getKey() + ". Setting default value.");
                getConfig().set(entry.getKey(), entry.getValue());
                addedConfigKeys.add(entry.getKey());
                changed = true;
            }
        }

        if (getConfig().isSet("local-logging")) {
            getConfig().set("local-logging", null);
            changed = true;
        }
        if (getConfig().isSet("auth-settings.pin.gui.filler-material")) {
            getConfig().set("auth-settings.pin.gui.filler-material", null);
            changed = true;
        }
        if (getConfig().isSet("auth-settings.two-factor.captcha-timeout-ticks")) {
            getConfig().set("auth-settings.two-factor.captcha-timeout-ticks", null);
            changed = true;
        }
        if (getConfig().isSet("auth-settings.pin.gui.max-digits")) {
            getConfig().set("auth-settings.pin.gui.max-digits", null);
            changed = true;
        }
        if (getConfig().isSet("auth-settings.pin.min-length")) {
            getConfig().set("auth-settings.pin.min-length", null);
            changed = true;
        }
        if (getConfig().isSet("auth-settings.pin.max-length")) {
            getConfig().set("auth-settings.pin.max-length", null);
            changed = true;
        }

        List<String> allowedCommands = new ArrayList<>(getConfig().getStringList("auth-settings.commands.allowed"));
        if (!allowedCommands.contains("/giriş")) {
            allowedCommands.add("/giriş");
            changed = true;
        }
        if (!allowedCommands.contains("/kayıtol")) {
            allowedCommands.add("/kayıtol");
            changed = true;
        }
        if (!allowedCommands.contains("/kayit")) {
            allowedCommands.add("/kayit");
            changed = true;
        }
        for (String command : List.of("/pin", "/setpin", "/pinayarla")) {
            if (!allowedCommands.contains(command)) {
                allowedCommands.add(command);
                changed = true;
            }
        }
        for (String command : List.of("/securityquestion", "/securityq", "/guvenliksorusu", "/güvenliksorusu")) {
            if (!allowedCommands.contains(command)) {
                allowedCommands.add(command);
                changed = true;
            }
        }
        if (changed) {
            getConfig().set("auth-settings.commands.allowed", allowedCommands);
        }

        if (syncCategorizedAuthConfig()) {
            changed = true;
        }

        String pinGuiTheme = getPinGuiTheme();
        if (pinGuiTheme != null
                && pinGuiTheme.equalsIgnoreCase("netherite")
                && !getPinGuiBoolean("use-special-buttons", false)) {
            getGuiConfig().set("pin-gui.use-special-buttons", true);
            saveGuiConfig();
            logWarning(
                    "Netherite PIN GUI temasında special tuşlar zorunludur. use-special-buttons otomatik true yapıldı.",
                    "Special buttons are required for the netherite PIN GUI theme. use-special-buttons was forced to true."
            );
        }

        if (changed) {
            saveConfig();
        }

        boolean layoutChanged = syncConfigFileLayout();
        boolean languageLayoutChanged = syncLanguageFileLayouts();

        if (changed) {
            if (!addedConfigKeys.isEmpty()) {
                logMissingSettingAdditions("config.yml", addedConfigKeys);
            } else {
                logConfigInfo(
                        "Config kontrol edildi ve gerekli temizlikler uygulandı.",
                        "Config checked and required cleanup was applied."
                );
            }
        } else if (!layoutChanged && !languageLayoutChanged) {
            logConfigInfo(
                    "Config kontrol edildi, eksik ayar bulunmadı.",
                    "Config checked, no missing settings found."
            );
        }
    }

    private boolean syncConfigFileLayout() {
        return syncConfigFileLayout("config.yml", getConfig(), this::reloadConfig);
    }

    private boolean syncCategorizedAuthConfig() {
        boolean changed = false;
        Map<String, String> paths = new LinkedHashMap<>();

        paths.put("auth-flow.teleport-to-void", "auth-settings.teleport-to-void");
        paths.put("auth-flow.apply-blindness", "auth-settings.apply-blindness");
        paths.put("auth-flow.clear-chat-on-auth", "auth-settings.clear-chat-on-auth");
        paths.put("auth-flow.log-unauthenticated-command-attempts", "auth-settings.log-unauthenticated-command-attempts");
        paths.put("auth-flow.reload.reauth-online-players", "auth-settings.reload.reauth-online-players");
        paths.put("auth-flow.temporary-lockout.enabled", "auth-settings.temporary-lockout.enabled");
        paths.put("auth-flow.temporary-lockout.duration-minutes", "auth-settings.temporary-lockout.duration-minutes");

        paths.put("registration.ip-limit.enabled", "auth-settings.registration.ip-limit.enabled");
        paths.put("registration.ip-limit.max-accounts", "auth-settings.registration.ip-limit.max-accounts");
        paths.put("registration.ip-limit.bypass-permission", "auth-settings.registration.ip-limit.bypass-permission");

        paths.put("password-policy.enabled", "auth-settings.password-policy.enabled");
        paths.put("password-policy.min-length", "auth-settings.password-policy.min-length");
        paths.put("password-policy.max-length", "auth-settings.password-policy.max-length");
        paths.put("password-policy.require-letter", "auth-settings.password-policy.require-letter");
        paths.put("password-policy.require-number", "auth-settings.password-policy.require-number");
        paths.put("password-policy.block-username", "auth-settings.password-policy.block-username");
        paths.put("password-policy.allow-turkish-characters", "auth-settings.password-policy.allow-turkish-characters");
        paths.put("password-policy.allow-punctuation", "auth-settings.password-policy.allow-punctuation");
        paths.put("password-policy.allow-non-alphabet-symbols", "auth-settings.password-policy.allow-non-alphabet-symbols");
        paths.put("password-policy.blocked-words", "auth-settings.password-policy.blocked-words");

        paths.put("pin.enabled", "auth-settings.pin.enabled");
        paths.put("pin.default-auth-mode", "auth-settings.pin.default-auth-mode");
        paths.put("pin.allow-player-auth-mode-change", "auth-settings.pin.allow-player-auth-mode-change");
        paths.put("pin.invalid-hash-action", "auth-settings.pin.invalid-hash-action");
        paths.put("pin.allow-password-fallback-when-pin-invalid", "auth-settings.pin.allow-password-fallback-when-pin-invalid");
        paths.put("pin.numeric-only", "auth-settings.pin.numeric-only");
        paths.put("pin.allow-repeated-digits", "auth-settings.pin.allow-repeated-digits");
        paths.put("pin.allow-sequential-digits", "auth-settings.pin.allow-sequential-digits");
        paths.put("pin.block-common-pins", "auth-settings.pin.block-common-pins");
        paths.put("pin.common-pins", "auth-settings.pin.common-pins");
        paths.put("pin.wrong-pin.max-attempts", "auth-settings.pin.wrong-pin.max-attempts");
        paths.put("pin.wrong-pin.kick-enabled", "auth-settings.pin.wrong-pin.kick-enabled");

        paths.put("captcha.enabled", "auth-settings.captcha.enabled");
        paths.put("captcha.types", "auth-settings.captcha.types");
        paths.put("captcha.length", "auth-settings.captcha.length");
        paths.put("captcha.minimum-length", "auth-settings.captcha.minimum-length");
        paths.put("captcha.numeric-alphabet", "auth-settings.captcha.numeric-alphabet");
        paths.put("captcha.text-alphabet", "auth-settings.captcha.text-alphabet");
        paths.put("captcha.alphanumeric-alphabet", "auth-settings.captcha.alphanumeric-alphabet");
        paths.put("captcha.map-alphabet", "auth-settings.captcha.map-alphabet");
        paths.put("captcha.empty-types-fallback", "auth-settings.captcha.empty-types-fallback");
        paths.put("captcha.math.min-number", "auth-settings.captcha.math.min-number");
        paths.put("captcha.math.max-number", "auth-settings.captcha.math.max-number");
        paths.put("captcha.math.allow-addition", "auth-settings.captcha.math.allow-addition");
        paths.put("captcha.math.allow-subtraction", "auth-settings.captcha.math.allow-subtraction");
        paths.put("captcha.case-sensitive", "auth-settings.captcha.case-sensitive");
        paths.put("captcha.timeout-seconds", "auth-settings.captcha.timeout-seconds");
        paths.put("captcha.cooldown-seconds", "auth-settings.captcha.cooldown-seconds");
        paths.put("captcha.max-attempts", "auth-settings.captcha.max-attempts");
        paths.put("captcha.kick-enabled", "auth-settings.captcha.kick-enabled");
        paths.put("captcha.map.give-item", "auth-settings.captcha.map.give-item");
        paths.put("captcha.map.item-name", "auth-settings.captcha.map.item-name");
        paths.put("captcha.map.slot", "auth-settings.captcha.map.slot");
        paths.put("captcha.map.held-slot", "auth-settings.captcha.map.held-slot");
        paths.put("captcha.map.lock-view-pitch", "auth-settings.captcha.map.lock-view-pitch");

        paths.put("two-factor.enabled", "auth-settings.two-factor.enabled");
        paths.put("two-factor.issuer", "auth-settings.two-factor.issuer");
        paths.put("two-factor.secret-length", "auth-settings.two-factor.secret-length");
        paths.put("two-factor.code-digits", "auth-settings.two-factor.code-digits");
        paths.put("two-factor.time-step-seconds", "auth-settings.two-factor.time-step-seconds");
        paths.put("two-factor.qr-size", "auth-settings.two-factor.qr-size");
        paths.put("two-factor.qr-label-format", "auth-settings.two-factor.qr-label-format");
        paths.put("two-factor.code-window", "auth-settings.two-factor.code-window");
        paths.put("two-factor.timeout-ticks", "auth-settings.two-factor.timeout-ticks");
        paths.put("two-factor.pre-login-timeout-ticks", "auth-settings.two-factor.pre-login-timeout-ticks");
        paths.put("two-factor.security-question-after-two-factor-timeout-ticks", "auth-settings.two-factor.security-question-after-two-factor-timeout-ticks");

        paths.put("sessions.enabled", "auth-settings.sessions.enabled");
        paths.put("sessions.duration-minutes", "auth-settings.sessions.duration-minutes");
        paths.put("sessions.match-ip", "auth-settings.sessions.match-ip");
        paths.put("sessions.allow-player-control", "auth-settings.sessions.allow-player-control");

        paths.put("void-zone.x", "auth-settings.void-zone.x");
        paths.put("void-zone.y", "auth-settings.void-zone.y");
        paths.put("void-zone.z", "auth-settings.void-zone.z");
        paths.put("void-zone.use-player-world", "auth-settings.void-zone.use-player-world");
        paths.put("void-zone.world", "auth-settings.void-zone.world");

        paths.put("effects.blindness-duration-ticks", "auth-settings.effects.blindness-duration-ticks");
        paths.put("effects.blindness-amplifier", "auth-settings.effects.blindness-amplifier");
        paths.put("effects.lock-player-time", "auth-settings.effects.lock-player-time");
        paths.put("effects.locked-time", "auth-settings.effects.locked-time");

        paths.put("prompts.enabled", "auth-settings.prompts.enabled");
        paths.put("prompts.initial-delay-ticks", "auth-settings.prompts.initial-delay-ticks");
        paths.put("prompts.captcha-repeat-enabled", "auth-settings.prompts.captcha-repeat-enabled");
        paths.put("prompts.captcha-interval-ticks", "auth-settings.prompts.captcha-interval-ticks");
        paths.put("prompts.login-repeat-enabled", "auth-settings.prompts.login-repeat-enabled");
        paths.put("prompts.login-interval-ticks", "auth-settings.prompts.login-interval-ticks");
        paths.put("prompts.register-repeat-enabled", "auth-settings.prompts.register-repeat-enabled");
        paths.put("prompts.register-interval-ticks", "auth-settings.prompts.register-interval-ticks");
        paths.put("prompts.pin-repeat-enabled", "auth-settings.prompts.pin-repeat-enabled");
        paths.put("prompts.pin-interval-ticks", "auth-settings.prompts.pin-interval-ticks");
        paths.put("prompts.pin-gui-repeat-enabled", "auth-settings.prompts.pin-gui-repeat-enabled");
        paths.put("prompts.pin-gui-interval-ticks", "auth-settings.prompts.pin-gui-interval-ticks");
        paths.put("prompts.pin-disabled-repeat-enabled", "auth-settings.prompts.pin-disabled-repeat-enabled");
        paths.put("prompts.pin-disabled-interval-ticks", "auth-settings.prompts.pin-disabled-interval-ticks");
        paths.put("prompts.setpin-repeat-enabled", "auth-settings.prompts.setpin-repeat-enabled");
        paths.put("prompts.setpin-interval-ticks", "auth-settings.prompts.setpin-interval-ticks");
        paths.put("prompts.security-question-repeat-enabled", "auth-settings.prompts.security-question-repeat-enabled");
        paths.put("prompts.security-question-interval-ticks", "auth-settings.prompts.security-question-interval-ticks");
        paths.put("prompts.two-factor-repeat-enabled", "auth-settings.prompts.two-factor-repeat-enabled");
        paths.put("prompts.two-factor-interval-ticks", "auth-settings.prompts.two-factor-interval-ticks");

        paths.put("bossbar.enabled", "auth-settings.bossbar.enabled");
        paths.put("bossbar.color", "auth-settings.bossbar.color");
        paths.put("bossbar.style", "auth-settings.bossbar.style");
        paths.put("bossbar.progress", "auth-settings.bossbar.progress");

        paths.put("timeout.enabled", "auth-settings.timeout.enabled");
        paths.put("timeout.ticks", "auth-settings.timeout.ticks");
        paths.put("timeout.minimum-ticks", "auth-settings.timeout.minimum-ticks");
        paths.put("timeout.retry-check-delay-ticks", "auth-settings.timeout.retry-check-delay-ticks");
        paths.put("timeout.kick", "auth-settings.timeout.kick");

        paths.put("restrictions.prevent-movement", "auth-settings.restrictions.prevent-movement");
        paths.put("restrictions.prevent-damage", "auth-settings.restrictions.prevent-damage");
        paths.put("restrictions.prevent-block-break", "auth-settings.restrictions.prevent-block-break");
        paths.put("restrictions.prevent-block-place", "auth-settings.restrictions.prevent-block-place");
        paths.put("restrictions.prevent-chat", "auth-settings.restrictions.prevent-chat");
        paths.put("restrictions.hide-chat-from-unauthenticated", "auth-settings.restrictions.hide-chat-from-unauthenticated");

        paths.put("allowed-commands.list", "auth-settings.commands.allowed");
        paths.put("wrong-password.max-attempts", "auth-settings.wrong-password.max-attempts");
        paths.put("wrong-password.kick-enabled", "auth-settings.wrong-password.kick-enabled");

        for (Map.Entry<String, String> entry : paths.entrySet()) {
            String publicPath = entry.getKey();
            String internalPath = entry.getValue();
            if (getConfig().isSet(publicPath)) {
                Object value = getConfig().get(publicPath);
                if (!Objects.equals(value, getConfig().get(internalPath))) {
                    getConfig().set(internalPath, value);
                    changed = true;
                }
            } else if (getConfig().isSet(internalPath)) {
                getConfig().set(publicPath, getConfig().get(internalPath));
                changed = true;
            }
        }

        return changed;
    }

    private boolean syncLanguageFileLayouts() {
        boolean changed = false;
        changed |= migrateLegacyBossbarCommandMessages();
        changed |= syncYamlFamilyLayouts(
                new File(getDataFolder(), "messages"),
                "messages_",
                ".yml",
                "messages_tr.yml",
                "messages_en.yml",
                this::reloadLangConfig
        );
        changed |= syncYamlFamilyLayouts(
                new File(getDataFolder(), "security_questions"),
                "security_questions_",
                ".yml",
                "security_questions_tr.yml",
                "security_questions_en.yml",
                () -> {
                }
        );
        return changed;
    }

    private boolean migrateLegacyBossbarCommandMessages() {
        Map<String, List<Map.Entry<String, String>>> migrations = Map.of(
                "messages_en.yml", List.of(
                        Map.entry(
                                "Read the code on your captcha map. Type the answer in chat or use the command shown on the bossbar.",
                                "Read the code on your captcha map and type the answer directly in chat."),
                        Map.entry(
                                "Write your answer directly in chat to save it. You can also use the command shown on the bossbar.",
                                "Write your answer directly in chat to save it."),
                        Map.entry(
                                "Type the answer in chat or use the command shown on the bossbar.",
                                "Type the answer directly in chat.")
                ),
                "messages_tr.yml", List.of(
                        Map.entry(
                                "Captcha haritasındaki kodu okuyun. Cevabı chate yazın veya bossbarda görünen komutu kullanın.",
                                "Captcha haritasındaki kodu okuyup cevabı doğrudan chate yazın."),
                        Map.entry(
                                "Kaydetmek için cevabınızı direkt chate yazın. İsterseniz bossbarda görünen komutu da kullanabilirsiniz.",
                                "Kaydetmek için cevabınızı doğrudan chate yazın."),
                        Map.entry(
                                "Cevabı chate yazın veya bossbarda görünen komutu kullanın.",
                                "Cevabı doğrudan chate yazın.")
                )
        );
        boolean changed = false;
        File directory = new File(getDataFolder(), "messages");
        for (Map.Entry<String, List<Map.Entry<String, String>>> fileMigration : migrations.entrySet()) {
            File file = new File(directory, fileMigration.getKey());
            if (!file.exists()) continue;
            try {
                String current = java.nio.file.Files.readString(file.toPath(), StandardCharsets.UTF_8);
                String migrated = current;
                for (Map.Entry<String, String> replacement : fileMigration.getValue()) {
                    migrated = migrated.replace(replacement.getKey(), replacement.getValue());
                }
                if (!migrated.equals(current)) {
                    java.nio.file.Files.writeString(file.toPath(), migrated, StandardCharsets.UTF_8);
                    changed = true;
                }
            } catch (IOException e) {
                logWarning(
                        file.getName() + " eski bossbar komut mesajlari guncellenemedi.",
                        "Could not update legacy bossbar command messages in " + file.getName() + "."
                );
            }
        }
        return changed;
    }

    private boolean syncYamlFamilyLayouts(File directory, String prefix, String suffix, String trTemplateName,
                                          String enTemplateName, Runnable afterSync) {
        if (!directory.exists()) return false;
        File[] files = directory.listFiles((dir, name) -> name.startsWith(prefix) && name.endsWith(suffix));
        if (files == null || files.length == 0) return false;

        boolean changed = false;
        Arrays.sort(files, Comparator.comparing(File::getName));
        for (File file : files) {
            String templateName = file.getName().equalsIgnoreCase(trTemplateName) ? trTemplateName : enTemplateName;
            if (syncYamlFileLayout(file, templateName)) {
                changed = true;
            }
        }

        if (changed) {
            afterSync.run();
        }
        return changed;
    }

    private boolean syncYamlFileLayout(File file, String templateName) {
        if (!file.exists()) return false;

        try (InputStream templateStream = getResource(templateName);
             InputStream configStream = getResource(templateName)) {
            if (templateStream == null || configStream == null) return false;

            FileConfiguration configuration = YamlConfiguration.loadConfiguration(file);
            FileConfiguration templateConfiguration = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(configStream, StandardCharsets.UTF_8)
            );
            List<String> templateLines = new BufferedReader(new InputStreamReader(templateStream, StandardCharsets.UTF_8))
                    .lines()
                    .toList();
            addMissingTemplateValues(configuration, templateConfiguration, templateLines);
            List<String> currentLines = java.nio.file.Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            List<String> syncedLines = renderConfigFromTemplate(templateLines, configuration);
            appendUnknownTopLevelChildren(syncedLines, configuration, templateLines, currentLines);
            String currentText = String.join(System.lineSeparator(), currentLines).trim();
            String syncedText = String.join(System.lineSeparator(), syncedLines).trim();

            if (currentText.equals(syncedText)) {
                return false;
            }

            java.nio.file.Files.write(file.toPath(), syncedLines, StandardCharsets.UTF_8);
            logConfigInfo(
                    file.getName() + " dili/soru dosyasi senkronize edildi.",
                    file.getName() + " language/question file synchronized."
            );
            return true;
        } catch (IOException e) {
            logWarning(file.getName() + " dili/soru dosyasi senkronize edilemedi.",
                    "Could not synchronize " + file.getName() + ".");
            e.printStackTrace();
            return false;
        }
    }

    private void appendUnknownTopLevelChildren(List<String> rendered, FileConfiguration configuration,
                                               List<String> templateLines, List<String> currentLines) {
        Set<String> templatePaths = new LinkedHashSet<>(extractConfigPathOrder(templateLines));
        List<String> unknownPaths = extractConfigPathOrder(currentLines).stream()
                .filter(path -> !templatePaths.contains(path))
                .filter(path -> path.indexOf('.') > 0 && path.indexOf('.') == path.lastIndexOf('.'))
                .toList();
        if (unknownPaths.isEmpty()) return;

        for (String path : unknownPaths) {
            Object value = configuration.get(path);
            if (value == null || value instanceof org.bukkit.configuration.ConfigurationSection) {
                continue;
            }

            String root = path.substring(0, path.indexOf('.'));
            String key = path.substring(path.indexOf('.') + 1);
            int insertIndex = findTopLevelSectionEnd(rendered, root);
            if (insertIndex < 0) {
                continue;
            }
            rendered.add(insertIndex, "  " + key + ": " + formatYamlValue(value));
        }
    }

    private int findTopLevelSectionEnd(List<String> lines, String root) {
        int sectionStart = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).equals(root + ":")) {
                sectionStart = i;
                break;
            }
        }
        if (sectionStart < 0) return -1;

        int end = lines.size();
        for (int i = sectionStart + 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (!line.isBlank() && countIndent(line) == 0 && !line.trim().startsWith("#")) {
                end = i;
                break;
            }
        }
        while (end > sectionStart + 1 && lines.get(end - 1).isBlank()) {
            end--;
        }
        return end;
    }

    private boolean syncConfigFileLayout(String fileName, FileConfiguration configuration, Runnable reloadAction) {
        File configFile = new File(getDataFolder(), fileName);
        if (!configFile.exists()) return false;

        try (InputStream inputStream = getResource(fileName)) {
            if (inputStream == null) return false;

            List<String> templateLines = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))
                    .lines()
                    .toList();
            List<String> currentLines = java.nio.file.Files.readAllLines(configFile.toPath(), StandardCharsets.UTF_8);
            Set<String> movedKnownKeys = findMovedKnownConfigKeys(currentLines, templateLines);
            List<String> syncedLines = renderConfigFromTemplate(templateLines, configuration);
            String currentText = String.join(System.lineSeparator(), currentLines).trim();
            String syncedText = String.join(System.lineSeparator(), syncedLines).trim();

            if (currentText.equals(syncedText)) {
                return false;
            }

            java.nio.file.Files.write(configFile.toPath(), syncedLines, StandardCharsets.UTF_8);
            reloadAction.run();

            logConfigLayoutCorrection(fileName, movedKnownKeys);
            return true;
        } catch (IOException e) {
            logWarning("Config düzeni senkronize edilemedi.", "Could not synchronize config layout.");
            e.printStackTrace();
            return false;
        }
    }

    private void logConfigLayoutCorrection(String fileName, Set<String> movedKnownKeys) {
        if (!getConfig().getBoolean("console-logging.log-config-layout-corrections", true)) {
            return;
        }

        boolean showDetails = getConfig().getBoolean(
                "console-logging.log-config-layout-correction-details", false);
        String messagePath = showDetails && !movedKnownKeys.isEmpty()
                ? "messages.console-config-layout-corrected-details"
                : "messages.console-config-layout-corrected-summary";
        Map<String, String> placeholders = Map.of(
                "file", fileName,
                "count", String.valueOf(movedKnownKeys.size()),
                "keys", String.join(", ", movedKnownKeys)
        );
        logConfigInfo(
                getLocalizedConsoleMessage("tr", messagePath, placeholders),
                getLocalizedConsoleMessage("en", messagePath, placeholders)
        );
    }

    private void logMissingSettingAdditions(String fileName, List<String> addedKeys) {
        if (addedKeys == null || addedKeys.isEmpty()) return;
        if (!getConfig().getBoolean("console-logging.log-missing-setting-additions", true)) {
            return;
        }

        boolean showDetails = getConfig().getBoolean(
                "console-logging.log-missing-setting-addition-details", false);
        String messagePath = showDetails
                ? "messages.console-missing-settings-added-details"
                : "messages.console-missing-settings-added-summary";
        Map<String, String> placeholders = Map.of(
                "file", fileName,
                "count", String.valueOf(addedKeys.size()),
                "keys", String.join(", ", addedKeys)
        );
        logConfigInfo(
                getLocalizedConsoleMessage("tr", messagePath, placeholders),
                getLocalizedConsoleMessage("en", messagePath, placeholders)
        );
    }

    private String getLocalizedConsoleMessage(String language, String path, Map<String, String> placeholders) {
        String fileName = "messages_" + language.toLowerCase(Locale.ROOT) + ".yml";
        File messageFile = new File(new File(getDataFolder(), "messages"), fileName);
        FileConfiguration localizedMessages = YamlConfiguration.loadConfiguration(messageFile);
        try (InputStream inputStream = getResource(fileName)) {
            if (inputStream != null) {
                localizedMessages.setDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(inputStream, StandardCharsets.UTF_8)));
            }
        } catch (IOException ignored) {
        }

        String rawMessage = localizedMessages.getString(path);
        if (rawMessage == null) {
            return "[Missing node: " + path + "]";
        }
        String processed = convertLegacyColors(
                applyPlaceholders(rawMessage, placeholders).replace("§", "&"));
        return PlainTextComponentSerializer.plainText().serialize(miniMessage.deserialize(processed));
    }

    private List<String> renderConfigFromTemplate(List<String> templateLines, FileConfiguration configuration) {
        List<String> rendered = new ArrayList<>();
        Deque<ConfigPathPart> stack = new ArrayDeque<>();

        for (int i = 0; i < templateLines.size(); i++) {
            String line = templateLines.get(i);
            ConfigLine configLine = parseConfigLine(line, stack);

            if (configLine == null || configLine.path().isBlank()) {
                rendered.add(line);
                continue;
            }

            Object value = configuration.get(configLine.path());
            if (value instanceof org.bukkit.configuration.ConfigurationSection) {
                rendered.add(line);
                continue;
            }

            if (value instanceof List<?> list) {
                if (list.isEmpty()) {
                    rendered.add(configLine.indentText() + configLine.key() + ": []");
                    i = skipTemplateChildBlock(templateLines, i, configLine.indent());
                    continue;
                }
                rendered.add(configLine.indentText() + configLine.key() + ":");
                for (Object item : list) {
                    rendered.add(configLine.indentText() + "  - " + formatYamlValue(item));
                }
                i = skipTemplateChildBlock(templateLines, i, configLine.indent());
                continue;
            }

            rendered.add(configLine.indentText() + configLine.key() + ": " + formatYamlValue(value));
        }

        if (!rendered.isEmpty()) {
            rendered.add("");
        }
        return rendered;
    }

    private void addMissingTemplateValues(FileConfiguration configuration, FileConfiguration templateConfiguration,
                                          List<String> templateLines) {
        for (String path : extractConfigPathOrder(templateLines)) {
            Object defaultValue = templateConfiguration.get(path);
            if (defaultValue == null || defaultValue instanceof org.bukkit.configuration.ConfigurationSection) {
                continue;
            }
            if (!configuration.isSet(path)) {
                configuration.set(path, defaultValue);
            }
        }
    }

    private int skipTemplateChildBlock(List<String> lines, int index, int parentIndent) {
        int next = index + 1;
        while (next < lines.size()) {
            String line = lines.get(next);
            if (line.isBlank() || line.trim().startsWith("#")) {
                break;
            }
            int indent = countIndent(line);
            if (indent <= parentIndent) {
                break;
            }
            next++;
        }
        return next - 1;
    }

    private Set<String> findMovedKnownConfigKeys(List<String> currentLines, List<String> templateLines) {
        List<String> templateOrder = extractConfigPathOrder(templateLines);
        List<String> currentOrder = extractConfigPathOrder(currentLines);
        Set<String> templatePaths = new LinkedHashSet<>(templateOrder);
        List<String> currentKnownOrder = currentOrder.stream()
                .filter(templatePaths::contains)
                .toList();
        List<String> expectedKnownOrder = templateOrder.stream()
                .filter(currentKnownOrder::contains)
                .toList();

        Set<String> moved = new LinkedHashSet<>();
        int count = Math.min(currentKnownOrder.size(), expectedKnownOrder.size());
        for (int i = 0; i < count; i++) {
            if (!currentKnownOrder.get(i).equals(expectedKnownOrder.get(i))) {
                moved.add(currentKnownOrder.get(i));
            }
        }
        return moved;
    }

    private List<String> extractConfigPathOrder(List<String> lines) {
        List<String> order = new ArrayList<>();
        Deque<ConfigPathPart> stack = new ArrayDeque<>();
        for (String line : lines) {
            ConfigLine configLine = parseConfigLine(line, stack);
            if (configLine != null && !configLine.path().isBlank()) {
                order.add(configLine.path());
            }
        }
        return order;
    }

    private ConfigLine parseConfigLine(String line, Deque<ConfigPathPart> stack) {
        if (line.isBlank() || line.trim().startsWith("#") || line.trim().startsWith("-")) {
            return null;
        }

        int colonIndex = line.indexOf(':');
        if (colonIndex < 0) return null;

        String key = line.substring(0, colonIndex).trim();
        if (key.isBlank() || key.contains(" ")) return null;

        int indent = countIndent(line);
        while (!stack.isEmpty() && stack.peekLast().indent() >= indent) {
            stack.removeLast();
        }
        stack.addLast(new ConfigPathPart(indent, key));

        String path = stack.stream()
                .map(ConfigPathPart::key)
                .reduce((left, right) -> left + "." + right)
                .orElse("");
        return new ConfigLine(indent, line.substring(0, indent), key, path);
    }

    private int countIndent(String line) {
        int indent = 0;
        while (indent < line.length() && line.charAt(indent) == ' ') {
            indent++;
        }
        return indent;
    }

    private String formatYamlValue(Object value) {
        if (value == null) return "null";
        if (value instanceof Boolean || value instanceof Number) {
            return String.valueOf(value);
        }
        return "\"" + String.valueOf(value)
                .replace("\\", "\\\\")
                .replace("\"", "\\\"") + "\"";
    }

    private record ConfigPathPart(int indent, String key) {
    }

    private record ConfigLine(int indent, String indentText, String key, String path) {
    }

    public void ensureStatusStorage() {
        if (getConfig().getBoolean("status.enabled", true)) {
            if (!getConfig().getBoolean("database.enabled", false)
                    && getConfig().getBoolean("status.create-local-users-folder", true)) {
                File usersFolder = getLocalUsersFolder();
                if (!usersFolder.exists()) usersFolder.mkdirs();
                rebuildUserIndex();
            }
        }
    }

    public void rebuildUserIndex() {
        if (!getConfig().getBoolean("status.enabled", true)) return;
        if (getConfig().getBoolean("database.enabled", false)) return;

        File usersFolder = getLocalUsersFolder();
        if (!usersFolder.exists()) {
            if (!getConfig().getBoolean("status.create-local-users-folder", true)) return;
            usersFolder.mkdirs();
        }

        File[] files = usersFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        List<String> lines = new ArrayList<>();
        lines.add("# AethelGuard user index");
        lines.add("# username: uuid");

        if (files != null) {
            Arrays.sort(files, Comparator.comparing(File::getName));
            for (File file : files) {
                FileConfiguration userConfig = YamlConfiguration.loadConfiguration(file);
                String username = userConfig.getString("username", "");
                String uuid = userConfig.getString("uuid", file.getName().replace(".yml", ""));
                if (!username.isBlank() && !uuid.isBlank()) {
                    lines.add(username + ": " + uuid);
                }
            }
        }

        File indexFile = new File(usersFolder, getSafeFileName("status.user-index-file", "user-index.txt"));
        try {
            java.nio.file.Files.write(indexFile.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            logWarning("Kullanıcı index dosyası yazılamadı.", "Could not write user index file.");
        }
    }

    private String getSafeFileName(String path, String fallback) {
        String fileName = getConfig().getString(path, fallback);
        if (fileName == null || fileName.isBlank() || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            logWarning("Geçersiz dosya ayarı: " + path + ". Varsayılan dosya kullanılıyor.",
                    "Invalid file config: " + path + ". Using default file.");
            return fallback;
        }
        return fileName;
    }

    public void logInfo(String tr, String en) {
        getServer().getConsoleSender().sendMessage(
                consolePrefix + "§d" + getConsoleMessage(tr, en)
        );
    }

    public void logWarning(String tr, String en) {
        getServer().getConsoleSender().sendMessage(
                consolePrefix + "§a" + getConsoleMessage(tr, en)
        );
    }

    public void logConfigInfo(String tr, String en) {
        getServer().getConsoleSender().sendMessage(
                consolePrefix + "§d" + getConsoleMessage(tr, en)
        );
    }

    public String formatDate(Date date) {
        String pattern = getConfig().getString("storage.date-format", "yyyy-MM-dd HH:mm:ss");
        if (pattern == null || pattern.isBlank()) {
            pattern = "yyyy-MM-dd HH:mm:ss";
        }
        try {
            return new SimpleDateFormat(pattern).format(date);
        } catch (IllegalArgumentException ignored) {
            return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(date);
        }
    }

    private String getConsoleMessage(String tr, String en) {
        if (!isTurkishConsole()) {
            return stripConsoleColors(en);
        }
        return getConfig().getString("console-text-mode", "ascii").equalsIgnoreCase("native")
                ? stripConsoleColors(tr)
                : stripConsoleColors(toConsoleAscii(tr));
    }

    private String stripConsoleColors(String message) {
        return message.replaceAll("(?i)[§&][0-9A-FK-ORX]", "");
    }

    private String toConsoleAscii(String message) {
        return message
                .replace('ç', 'c').replace('Ç', 'C')
                .replace('ğ', 'g').replace('Ğ', 'G')
                .replace('ı', 'i').replace('İ', 'I')
                .replace('ö', 'o').replace('Ö', 'O')
                .replace('ş', 's').replace('Ş', 'S')
                .replace('ü', 'u').replace('Ü', 'U');
    }

    public void reloadLangConfig() {
        String langCode = getConfig().getString("default-language", "TR").toLowerCase();
        langFile = new File(new File(getDataFolder(), "messages"), "messages_" + langCode + ".yml");
        langConfig = YamlConfiguration.loadConfiguration(langFile);
        try (InputStream is = getResource("messages_" + langCode + ".yml")) {
            if (is != null) langConfig.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(is, StandardCharsets.UTF_8)));
        } catch (IOException e) { e.printStackTrace(); }
    }

    public FileConfiguration getLangConfig() {
        if (langConfig == null) reloadLangConfig();
        return langConfig;
    }

    private void saveDefaultLangFiles() {
        File dir = new File(getDataFolder(), "messages");
        if (!dir.exists()) dir.mkdirs();

        for (String f : new String[]{"messages_tr.yml", "messages_en.yml"}) {
            File outFile = new File(dir, f);
            if (!outFile.exists()) {
                saveResource(f, false);
                File tempFile = new File(getDataFolder(), f);
                if (tempFile.exists())
                    tempFile.renameTo(outFile);
            }
        }
    }

    private void saveDefaultSecurityQuestionFiles() {
        File dir = new File(getDataFolder(), "security_questions");
        if (!dir.exists()) dir.mkdirs();

        for (String f : new String[]{"security_questions_tr.yml", "security_questions_en.yml"}) {
            File outFile = new File(dir, f);
            if (!outFile.exists()) {
                saveResource(f, false);
                File tempFile = new File(getDataFolder(), f);
                if (tempFile.exists()) {
                    tempFile.renameTo(outFile);
                }
            }
        }
    }

    public void sendMessage(CommandSender sender, String path, boolean prefix) {
        sendMessage(sender, path, prefix, Map.of());
    }

    public void sendMessage(CommandSender sender, String path, boolean prefix, Map<String, String> placeholders) {

        String msg = applyPlaceholders(getFormattedMessageString(path, prefix), placeholders);



        String cleanMsg = msg.replace("§", "&");


        String processed = convertLegacyColors(cleanMsg);


        sender.sendMessage(miniMessage.deserialize(processed));
    }

    public String getRawStringMessage(String path, boolean prefix) {
        return getRawStringMessage(path, prefix, Map.of());
    }

    public String getRawStringMessage(String path, boolean prefix, Map<String, String> placeholders) {
        String processed = applyPlaceholders(getFormattedMessageString(path, prefix), placeholders)
                .replace("§", "&");
        processed = convertLegacyColors(processed);
        return LegacyComponentSerializer.legacySection().serialize(miniMessage.deserialize(processed));
    }

    private String convertLegacyColors(String message) {
        String processed = protectUrlAmpersands(message);
        for (Map.Entry<String, String> entry : COLOR_MAP.entrySet()) {
            processed = processed.replace(entry.getKey(), entry.getValue());
        }
        return processed.replace(URL_AMP_SENTINEL, "&");
    }

    private String protectUrlAmpersands(String message) {
        Matcher matcher = URL_PATTERN.matcher(message);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group().replace("&", URL_AMP_SENTINEL)));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    public String getFormattedMessageString(String path, boolean prefix) {
        String msg = getLangConfig().getString(path);
        if (msg == null) return "<red>[Missing node: " + path + "]";
        return prefix ? (getConfig().getString("prefix", "<yellow>[AethelGuard] </yellow>") + msg) : msg;
    }

    private String applyPlaceholders(String message, Map<String, String> placeholders) {
        String processed = message;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            processed = processed.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
        }
        return processed;
    }

    public boolean isAccountRegistered(java.util.UUID uuid) {
        String uuidStr = uuid.toString();


        if (getConfig().getBoolean("database.enabled", false)) {
            try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
                if (conn == null) return false;

                try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT id FROM " + getAuthTableName() + " WHERE uuid = ?;")) {
                    ps.setString(1, uuidStr);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next();
                    }
                }
            } catch (java.sql.SQLException e) {
                e.printStackTrace();
                return false;
            }
        }


        return new java.io.File(getLocalUsersFolder(), uuidStr + ".yml").exists();
    }

    public AccountStatus getAccountStatus(String username) {
        return getConfig().getBoolean("database.enabled", false)
                ? getDatabaseAccountStatus(username)
                : getLocalAccountStatus(username);
    }

    public List<String> getKnownAccountNames() {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        if (!getConfig().getBoolean("database.enabled", false)) {
            File[] files = getLocalUsersFolder().listFiles((dir, name) -> name.endsWith(".yml"));
            if (files != null) {
                for (File file : files) {
                    FileConfiguration config = YamlConfiguration.loadConfiguration(file);
                    String username = config.getString("username", "");
                    if (!username.isBlank()) names.add(username);
                }
            }
            return new ArrayList<>(names);
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return List.of();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT username FROM " + getAuthTableName() + " ORDER BY username LIMIT 200;"
            )) {
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String username = rs.getString("username");
                        if (username != null && !username.isBlank()) names.add(username);
                    }
                }
            }
        } catch (SQLException ignored) {
        }
        return new ArrayList<>(names);
    }

    public List<String> getKnownAccountIps() {
        Set<String> ips = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        if (!getConfig().getBoolean("database.enabled", false)) {
            File[] files = getLocalUsersFolder().listFiles((dir, name) -> name.endsWith(".yml"));
            if (files != null) {
                for (File file : files) {
                    FileConfiguration config = YamlConfiguration.loadConfiguration(file);
                    addKnownIp(ips, config.getString("registration-ip", ""));
                    addKnownIp(ips, config.getString("last-ip", ""));
                }
            }
            return new ArrayList<>(ips);
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return List.of();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT DISTINCT registration_ip, last_ip FROM " + getAuthTableName() + " LIMIT 200;"
            )) {
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        addKnownIp(ips, rs.getString("registration_ip"));
                        addKnownIp(ips, rs.getString("last_ip"));
                    }
                }
            }
        } catch (SQLException ignored) {
        }
        return new ArrayList<>(ips);
    }

    private void addKnownIp(Set<String> ips, String ip) {
        if (ip != null && !ip.isBlank() && !ip.equalsIgnoreCase("UNKNOWN") && !ip.equals("-")) {
            ips.add(ip);
        }
    }

    public void updateAccountSnapshot(Player player, boolean incrementLoginCount) {
        String uuid = player.getUniqueId().toString();
        String now = formatDate(new Date());
        String ipAddress = player.getAddress() == null
                ? "UNKNOWN"
                : player.getAddress().getAddress().getHostAddress();
        Location location = player.getLocation();
        String worldName = location.getWorld() == null ? "UNKNOWN" : location.getWorld().getName();

        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return;

            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            config.set("uuid", uuid);
            config.set("username", player.getName());
            if (!config.contains("created-at")) {
                config.set("created-at", now);
            }
            config.set("last-login", now);
            config.set("last-ip", ipAddress);
            config.set("last-world", worldName);
            config.set("last-location.x", location.getX());
            config.set("last-location.y", location.getY());
            config.set("last-location.z", location.getZ());
            if (incrementLoginCount) {
                config.set("stats.login-count", config.getInt("stats.login-count", 0) + 1);
            }

            try {
                config.save(userFile);
                rebuildUserIndex();
            } catch (IOException e) {
                logWarning("Kullanıcı snapshot kaydı yazılamadı: " + player.getName(), "Could not write user snapshot: " + player.getName());
            }
            return;
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return;

            String loginCountSql = incrementLoginCount ? ", login_count = login_count + 1" : "";
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE " + getAuthTableName() +
                            " SET username = ?, last_ip = ?, last_world = ?, last_x = ?, last_y = ?, last_z = ?" + loginCountSql +
                            " WHERE uuid = ?;"
            )) {
                ps.setString(1, player.getName());
                ps.setString(2, ipAddress);
                ps.setString(3, worldName);
                ps.setDouble(4, location.getX());
                ps.setDouble(5, location.getY());
                ps.setDouble(6, location.getZ());
                ps.setString(7, uuid);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            logWarning("Kullanıcı snapshot kaydı veritabanına yazılamadı: " + player.getName(), "Could not write user snapshot to database: " + player.getName());
        }
    }

    private AccountStatus getLocalAccountStatus(String username) {
        File folder = getLocalUsersFolder();
        File[] files = folder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) {
            return AccountStatus.notFound(username, "Local");
        }

        for (File file : files) {
            FileConfiguration userConfig = YamlConfiguration.loadConfiguration(file);
            String storedName = userConfig.getString("username", "");
            if (!storedName.equalsIgnoreCase(username)) {
                continue;
            }

            UUID uuid = parseUuid(userConfig.getString("uuid", file.getName().replace(".yml", "")));
            return buildAccountStatus(
                    storedName,
                    uuid,
                    "Local",
                    userConfig.getString("auth-mode", "PASSWORD"),
                    userConfig.getBoolean("password.usable", true),
                    isUsableBcryptHash(userConfig.getString("pin.hash", null)),
                    userConfig.getBoolean("two-factor.enabled", false) && userConfig.getString("two-factor.secret", null) != null,
                    userConfig.getString("recovery.method", "question"),
                    userConfig.getString("security-question.answer-hash", null) != null,
                    userConfig.getStringList("backup-codes.hashes").size(),
                    userConfig.getBoolean("sessions.auto-login-enabled", true),
                    userConfig.getString("created-at", "-"),
                    userConfig.getString("last-login", "-"),
                    userConfig.getString("security.last-wrong-attempt", "-"),
                    userConfig.getString("last-ip", "-"),
                    userConfig.getString("last-world", "-"),
                    formatStoredLocation(
                            userConfig.getDouble("last-location.x", 0.0),
                            userConfig.getDouble("last-location.y", 0.0),
                            userConfig.getDouble("last-location.z", 0.0),
                            userConfig.contains("last-location.x")
                    ),
                    userConfig.getInt("security.wrong-attempts-total", 0),
                    userConfig.getInt("stats.login-count", 0)
            );
        }

        return AccountStatus.notFound(username, "Local");
    }

    private AccountStatus getDatabaseAccountStatus(String username) {
        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return AccountStatus.notFound(username, "MySQL");

            try (java.sql.PreparedStatement ps = conn.prepareStatement(
                    "SELECT uuid, username, auth_mode, password_usable, pin_hash, totp_secret, recovery_method, security_question_hash, backup_code_hashes, session_auto_login_enabled, created_at, last_login, last_wrong_attempt, last_ip, last_world, last_x, last_y, last_z, wrong_attempts_total, login_count " +
                            "FROM " + getAuthTableName() + " WHERE LOWER(username) = LOWER(?) LIMIT 1;"
            )) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return AccountStatus.notFound(username, "MySQL");
                    }

                    return buildAccountStatus(
                            rs.getString("username"),
                            parseUuid(rs.getString("uuid")),
                            "MySQL",
                            stringOrDash(rs.getString("auth_mode")),
                            rs.getBoolean("password_usable"),
                            isUsableBcryptHash(rs.getString("pin_hash")),
                            rs.getString("totp_secret") != null && !rs.getString("totp_secret").isBlank(),
                            stringOrDash(rs.getString("recovery_method")),
                            rs.getString("security_question_hash") != null && !rs.getString("security_question_hash").isBlank(),
                            countStoredBackupCodes(rs.getString("backup_code_hashes")),
                            rs.getBoolean("session_auto_login_enabled"),
                            stringOrDash(rs.getString("created_at")),
                            stringOrDash(rs.getString("last_login")),
                            stringOrDash(rs.getString("last_wrong_attempt")),
                            stringOrDash(rs.getString("last_ip")),
                            stringOrDash(rs.getString("last_world")),
                            formatStoredLocation(rs.getDouble("last_x"), rs.getDouble("last_y"), rs.getDouble("last_z"), rs.getObject("last_x") != null),
                            rs.getInt("wrong_attempts_total"),
                            rs.getInt("login_count")
                    );
                }
            }
        } catch (Exception e) {
            logWarning("Status bilgisi okunurken hata oluştu.", "Error while reading account status.");
            e.printStackTrace();
            return AccountStatus.notFound(username, "MySQL");
        }
    }

    private AccountStatus buildAccountStatus(String username, UUID uuid, String storage, String authMode, boolean passwordUsable,
                                             boolean pinSet, boolean twoFactorEnabled, String recoveryMethod,
                                             boolean securityQuestionSet, int backupCodeCount, boolean autoLoginEnabled, String createdAt,
                                             String lastLogin, String lastWrongAttempt, String lastIp,
                                             String lastWorld, String lastLocation, int totalWrongAttempts, int loginCount) {
        Player onlinePlayer = uuid == null ? getServer().getPlayerExact(username) : getServer().getPlayer(uuid);
        boolean online = onlinePlayer != null && onlinePlayer.isOnline();
        boolean authenticated = uuid != null && loggedInPlayers.contains(uuid);
        boolean waitingAuth = uuid != null && unauthenticatedPlayers.contains(uuid);
        int currentWrongAttempts = uuid == null ? 0 : wrongPasswordAttempts.getOrDefault(uuid, 0);
        int currentPinAttempts = uuid == null ? 0 : wrongPinAttempts.getOrDefault(uuid, 0);
        boolean temporaryLockout = uuid != null && isTemporarilyAuthLocked(uuid);
        String temporaryLockoutRemaining = temporaryLockout ? formatDuration(getTemporaryAuthLockoutRemainingMillis(uuid)) : "-";
        boolean activeSession = uuid != null && hasActiveAuthSession(uuid);

        return new AccountStatus(
                true,
                username,
                uuid,
                storage,
                online,
                authenticated,
                waitingAuth,
                activeSession,
                autoLoginEnabled,
                temporaryLockout,
                temporaryLockoutRemaining,
                stringOrDash(authMode).toUpperCase(Locale.ROOT),
                passwordUsable,
                pinSet,
                twoFactorEnabled,
                stringOrDash(recoveryMethod),
                securityQuestionSet,
                backupCodeCount,
                currentWrongAttempts,
                currentPinAttempts,
                totalWrongAttempts,
                loginCount,
                stringOrDash(createdAt),
                stringOrDash(lastLogin),
                stringOrDash(lastWrongAttempt),
                stringOrDash(lastIp),
                stringOrDash(lastWorld),
                stringOrDash(lastLocation)
        );
    }

    private UUID parseUuid(String value) {
        try {
            return value == null || value.isBlank() ? null : UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private String formatStoredLocation(double x, double y, double z, boolean hasLocation) {
        if (!hasLocation) return "-";
        return String.format(Locale.US, "%.2f, %.2f, %.2f", x, y, z);
    }

    private int countStoredBackupCodes(String joinedHashes) {
        if (joinedHashes == null || joinedHashes.isBlank()) return 0;
        int count = 0;
        for (String part : joinedHashes.split("\\|")) {
            if (!part.isBlank()) count++;
        }
        return count;
    }

    private String stringOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    public boolean isAuthenticated(Player p) {
        return loggedInPlayers.contains(p.getUniqueId());
    }

    public boolean isCaptchaRequired(Player player) {
        if (shouldBypassCaptchaForTrustedIp(player)) {
            return false;
        }
        return getConfig().getBoolean("auth-settings.captcha.enabled", true)
                && unauthenticatedPlayers.contains(player.getUniqueId())
                && !captchaVerifiedPlayers.contains(player.getUniqueId());
    }

    public void prepareAdaptiveSecurity(Player player) {
        if (!getConfig().getBoolean("adaptive-security.enabled", true)) {
            extraCaptchaPlayers.remove(player.getUniqueId());
            return;
        }
        boolean suspicious = isSuspiciousIp(player);
        if (suspicious) {
            extraCaptchaPlayers.put(player.getUniqueId(), true);
            sendMessage(player, "messages.adaptive-extra-captcha", true);
            if (getConfig().getBoolean("console-logging.log-auth-state-changes", true)) {
                logInfo(
                        player.getName() + " şüpheli IP nedeniyle ekstra captcha alacak.",
                        player.getName() + " will receive extra captcha due to suspicious IP."
                );
            }
        } else {
            extraCaptchaPlayers.remove(player.getUniqueId());
        }
    }

    private boolean ensureVpnCheckReady(Player player) {
        if (!isVpnCheckEnabled()) return true;

        String ip = getPlayerIp(player);
        if (ip.equals("UNKNOWN") || shouldSkipVpnCheck(ip)) return true;

        VpnCheckResult cached = getCachedVpnCheck(ip);
        if (cached != null) return true;

        if (pendingVpnChecks.add(ip)) {
            runVpnCheckAsync(ip, player.getName(), player.getUniqueId());
        }
        return false;
    }

    private boolean shouldBypassCaptchaForTrustedIp(Player player) {
        if (!getConfig().getBoolean("adaptive-security.enabled", true)) return false;
        if (!getConfig().getBoolean("adaptive-security.trusted-ip-captcha-bypass.enabled", true)) return false;
        if (isSuspiciousIp(player)) return false;

        String ip = getPlayerIp(player);
        if (ip.equals("UNKNOWN")) return false;

        long windowMillis = Math.max(1L, getConfig().getLong("adaptive-security.trusted-ip-captcha-bypass.window-minutes", 30L)) * 60_000L;
        int required = Math.max(1, getConfig().getInt("adaptive-security.trusted-ip-captcha-bypass.required-successful-logins", 3));
        Deque<Long> logins = ipSuccessLogins.get(ip);
        if (logins == null) return false;
        pruneIpLoginWindow(logins, windowMillis);
        return logins.size() >= required;
    }

    private boolean isSuspiciousIp(Player player) {
        if (!getConfig().getBoolean("adaptive-security.suspicious-ip-extra-captcha.enabled", true)) return false;

        String ip = getPlayerIp(player);
        if (getConfig().getStringList("adaptive-security.suspicious-ip-extra-captcha.manual-suspicious-ips").contains(ip)) {
            return true;
        }

        VpnCheckResult vpnResult = getCachedVpnCheck(ip);
        if (vpnResult != null && vpnResult.suspicious()) {
            return true;
        }

        int maxAccounts = getConfig().getInt("adaptive-security.suspicious-ip-extra-captcha.reasons.max-accounts-per-ip", 3);
        if (maxAccounts > 0 && countAccountsByIp(ip) >= maxAccounts) {
            return true;
        }

        int maxWrong = getConfig().getInt("adaptive-security.suspicious-ip-extra-captcha.reasons.max-current-wrong-attempts", 2);
        return maxWrong > 0 && wrongPasswordAttempts.getOrDefault(player.getUniqueId(), 0) >= maxWrong;
    }

    public void recordAdaptiveSuccessfulAuth(Player player) {
        if (!getConfig().getBoolean("adaptive-security.enabled", true)) return;
        String ip = getPlayerIp(player);
        if (ip.equals("UNKNOWN")) return;
        long windowMillis = Math.max(1L, getConfig().getLong("adaptive-security.trusted-ip-captcha-bypass.window-minutes", 30L)) * 60_000L;
        Deque<Long> logins = ipSuccessLogins.computeIfAbsent(ip, ignored -> new ArrayDeque<>());
        logins.addLast(System.currentTimeMillis());
        pruneIpLoginWindow(logins, windowMillis);
    }

    private void pruneIpLoginWindow(Deque<Long> logins, long windowMillis) {
        long cutoff = System.currentTimeMillis() - windowMillis;
        while (!logins.isEmpty() && logins.peekFirst() < cutoff) {
            logins.removeFirst();
        }
    }

    private String getPlayerIp(Player player) {
        return player.getAddress() == null ? "UNKNOWN" : player.getAddress().getAddress().getHostAddress();
    }

    public PasswordPolicyResult validatePasswordPolicy(String password, String username) {
        if (!getConfig().getBoolean("auth-settings.password-policy.enabled", true)) {
            return PasswordPolicyResult.ok();
        }

        String safePassword = password == null ? "" : password;
        int minLength = Math.max(0, getConfig().getInt("auth-settings.password-policy.min-length", 4));
        int maxLength = Math.max(minLength, getConfig().getInt("auth-settings.password-policy.max-length", 64));

        if (safePassword.length() < minLength) {
            return PasswordPolicyResult.error("messages.password-policy-too-short", Map.of("min", String.valueOf(minLength)));
        }
        if (safePassword.length() > maxLength) {
            return PasswordPolicyResult.error("messages.password-policy-too-long", Map.of("max", String.valueOf(maxLength)));
        }
        if (getConfig().getBoolean("auth-settings.password-policy.require-letter", false)
                && safePassword.chars().noneMatch(Character::isLetter)) {
            return PasswordPolicyResult.error("messages.password-policy-require-letter", Map.of());
        }
        if (getConfig().getBoolean("auth-settings.password-policy.require-number", false)
                && safePassword.chars().noneMatch(Character::isDigit)) {
            return PasswordPolicyResult.error("messages.password-policy-require-number", Map.of());
        }
        if (!getConfig().getBoolean("auth-settings.password-policy.allow-turkish-characters", true)
                && containsTurkishCharacter(safePassword)) {
            return PasswordPolicyResult.error("messages.password-policy-turkish-characters", Map.of());
        }
        if (!getConfig().getBoolean("auth-settings.password-policy.allow-punctuation", true)
                && containsPunctuation(safePassword)) {
            return PasswordPolicyResult.error("messages.password-policy-punctuation", Map.of());
        }
        if (!getConfig().getBoolean("auth-settings.password-policy.allow-non-alphabet-symbols", false)
                && containsNonAlphabetSymbol(safePassword)) {
            return PasswordPolicyResult.error("messages.password-policy-non-alphabet-symbols", Map.of());
        }
        if (getConfig().getBoolean("auth-settings.password-policy.block-username", true)
                && username != null
                && !username.isBlank()
                && safePassword.toLowerCase(Locale.ROOT).contains(username.toLowerCase(Locale.ROOT))) {
            return PasswordPolicyResult.error("messages.password-policy-contains-name", Map.of());
        }
        String normalizedPassword = normalizePolicyText(safePassword);
        for (String blockedWord : getConfig().getStringList("auth-settings.password-policy.blocked-words")) {
            String normalizedBlockedWord = normalizePolicyText(blockedWord);
            if (!normalizedBlockedWord.isBlank() && normalizedPassword.contains(normalizedBlockedWord)) {
                return PasswordPolicyResult.error("messages.password-policy-blocked-word", Map.of());
            }
        }

        return PasswordPolicyResult.ok();
    }

    private boolean containsTurkishCharacter(String value) {
        return value != null && value.matches(".*[çÇğĞıİöÖşŞüÜ].*");
    }

    private boolean containsPunctuation(String value) {
        return value != null && value.matches(".*\\p{Punct}.*");
    }

    private boolean containsNonAlphabetSymbol(String value) {
        if (value == null) return false;
        for (int i = 0; i < value.length(); ) {
            int codePoint = value.codePointAt(i);
            i += Character.charCount(codePoint);
            if (Character.isLetterOrDigit(codePoint) || Character.isWhitespace(codePoint)) {
                continue;
            }
            char[] chars = Character.toChars(codePoint);
            String character = new String(chars);
            if (character.matches("\\p{Punct}")) {
                continue;
            }
            return true;
        }
        return false;
    }

    private String normalizePolicyText(String value) {
        if (value == null) return "";
        return value.toLowerCase(Locale.ROOT)
                .replace('ç', 'c')
                .replace('ğ', 'g')
                .replace('ı', 'i')
                .replace('ö', 'o')
                .replace('ş', 's')
                .replace('ü', 'u');
    }

    private boolean isVpnCheckEnabled() {
        return getConfig().getBoolean("adaptive-security.suspicious-ip-extra-captcha.enabled", true)
                && getConfig().getBoolean("adaptive-security.suspicious-ip-extra-captcha.vpn-check.enabled", true);
    }

    private boolean shouldSkipVpnCheck(String ip) {
        if (getConfig().getBoolean("adaptive-security.suspicious-ip-extra-captcha.vpn-check.check-private-ips", false)) {
            return false;
        }
        try {
            InetAddress address = InetAddress.getByName(ip);
            return address.isAnyLocalAddress()
                    || address.isLoopbackAddress()
                    || address.isLinkLocalAddress()
                    || address.isSiteLocalAddress()
                    || address.isMulticastAddress();
        } catch (IOException ignored) {
            return true;
        }
    }

    private VpnCheckResult getCachedVpnCheck(String ip) {
        VpnCheckResult result = vpnCheckCache.get(ip);
        if (result == null) return null;
        long ttlMillis = Math.max(1L, getConfig().getLong("adaptive-security.suspicious-ip-extra-captcha.vpn-check.cache-minutes", 360L)) * 60_000L;
        if (System.currentTimeMillis() - result.checkedAt() > ttlMillis) {
            vpnCheckCache.remove(ip);
            return null;
        }
        return result;
    }

    private void runVpnCheckAsync(String ip, String playerName, UUID playerUuid) {
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            VpnCheckResult result = checkVpnProviders(ip);
            vpnCheckCache.put(ip, result);
            pendingVpnChecks.remove(ip);

            if (getConfig().getBoolean("adaptive-security.suspicious-ip-extra-captcha.vpn-check.log-results", true)) {
                logInfo(
                        playerName + " için VPN kontrolü: " + result.reason(),
                        "VPN check for " + playerName + ": " + result.reason()
                );
            }

            getServer().getScheduler().runTask(this, () -> {
                Player player = getServer().getPlayer(playerUuid);
                if (player != null && player.isOnline() && unauthenticatedPlayers.contains(playerUuid) && !captchaChallenges.containsKey(playerUuid)) {
                    startCaptcha(player);
                }
            });
        });
    }

    private VpnCheckResult checkVpnProviders(String ip) {
        List<String> providers = getConfig().getStringList("adaptive-security.suspicious-ip-extra-captcha.vpn-check.providers");
        if (providers.isEmpty()) providers = List.of("IPWHOIS", "IPAPI");

        int detections = 0;
        int checked = 0;
        List<String> reasons = new ArrayList<>();
        for (String provider : providers) {
            VpnProviderResult result = queryVpnProvider(provider, ip);
            if (!result.success()) {
                reasons.add(provider.toUpperCase(Locale.ROOT) + ":error");
                continue;
            }
            checked++;
            if (result.suspicious()) detections++;
            reasons.add(provider.toUpperCase(Locale.ROOT) + ":" + result.reason());
        }

        int minDetections = Math.max(1, getConfig().getInt("adaptive-security.suspicious-ip-extra-captcha.vpn-check.min-detections", 1));
        boolean failOpen = getConfig().getBoolean("adaptive-security.suspicious-ip-extra-captcha.vpn-check.fail-open", true);
        boolean suspicious = checked == 0 ? !failOpen : detections >= minDetections;
        return new VpnCheckResult(suspicious, System.currentTimeMillis(), String.join(", ", reasons));
    }

    private VpnProviderResult queryVpnProvider(String provider, String ip) {
        String normalized = provider == null ? "" : provider.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "IPAPI" -> queryIpApi(ip);
            case "IPWHOIS" -> queryIpWhoIs(ip);
            default -> new VpnProviderResult(false, false, "unknown-provider");
        };
    }

    private VpnProviderResult queryIpWhoIs(String ip) {
        String body = httpGet("https://ipwho.is/" + ip + "?security=1");
        if (body == null || body.isBlank() || body.contains("\"success\":false")) {
            return new VpnProviderResult(false, false, "no-response");
        }
        boolean vpn = jsonBoolean(body, "vpn");
        boolean proxy = jsonBoolean(body, "proxy");
        boolean tor = jsonBoolean(body, "tor");
        boolean hosting = jsonBoolean(body, "hosting");
        boolean suspicious = vpn || proxy || tor || hosting;
        return new VpnProviderResult(true, suspicious, suspicious ? enabledFlags(vpn, proxy, tor, hosting) : "clean");
    }

    private VpnProviderResult queryIpApi(String ip) {
        String body = httpGet("http://ip-api.com/json/" + ip + "?fields=status,message,proxy,hosting,query");
        if (body == null || body.isBlank() || !body.contains("\"status\":\"success\"")) {
            return new VpnProviderResult(false, false, "no-response");
        }
        boolean proxy = jsonBoolean(body, "proxy");
        boolean hosting = jsonBoolean(body, "hosting");
        boolean suspicious = proxy || hosting;
        return new VpnProviderResult(true, suspicious, suspicious ? enabledFlags(false, proxy, false, hosting) : "clean");
    }

    private String httpGet(String url) {
        try {
            int timeoutMs = Math.max(500, getConfig().getInt("adaptive-security.suspicious-ip-extra-captcha.vpn-check.timeout-ms", 2500));
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("User-Agent", "AethelGuard/" + getDescription().getVersion())
                    .GET()
                    .build();
            HttpResponse<String> response = vpnHttpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) return null;
            return response.body();
        } catch (Exception ignored) {
            return null;
        }
    }

    private boolean jsonBoolean(String body, String key) {
        return body.contains("\"" + key + "\":true");
    }

    private String enabledFlags(boolean vpn, boolean proxy, boolean tor, boolean hosting) {
        List<String> flags = new ArrayList<>();
        if (vpn) flags.add("vpn");
        if (proxy) flags.add("proxy");
        if (tor) flags.add("tor");
        if (hosting) flags.add("hosting");
        return String.join("+", flags);
    }

    public int countAccountsByIp(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank() || ipAddress.equalsIgnoreCase("UNKNOWN")) return 0;

        if (!getConfig().getBoolean("database.enabled", false)) {
            File[] files = getLocalUsersFolder().listFiles((dir, name) -> name.endsWith(".yml"));
            if (files == null) return 0;

            int count = 0;
            for (File file : files) {
                FileConfiguration config = YamlConfiguration.loadConfiguration(file);
                String registrationIp = config.getString("registration-ip", config.getString("last-ip", ""));
                if (ipAddress.equals(registrationIp)) count++;
            }
            return count;
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return 0;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT COUNT(*) FROM " + getAuthTableName() + " WHERE COALESCE(registration_ip, last_ip) = ?;"
            )) {
                ps.setString(1, ipAddress);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt(1);
                }
            }
        } catch (SQLException ignored) {
        }
        return 0;
    }

    public List<AccountIpEntry> getAccountsByIp(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank() || ipAddress.equalsIgnoreCase("UNKNOWN")) return List.of();

        if (!getConfig().getBoolean("database.enabled", false)) {
            File[] files = getLocalUsersFolder().listFiles((dir, name) -> name.endsWith(".yml"));
            if (files == null) return List.of();

            List<AccountIpEntry> accounts = new ArrayList<>();
            for (File file : files) {
                FileConfiguration config = YamlConfiguration.loadConfiguration(file);
                String registrationIp = config.getString("registration-ip", config.getString("last-ip", ""));
                String lastIp = config.getString("last-ip", "");
                if (!ipAddress.equals(registrationIp) && !ipAddress.equals(lastIp)) {
                    continue;
                }

                accounts.add(new AccountIpEntry(
                        config.getString("username", file.getName().replace(".yml", "")),
                        config.getString("uuid", file.getName().replace(".yml", "")),
                        stringOrDash(registrationIp),
                        stringOrDash(lastIp),
                        config.getString("created-at", "-"),
                        config.getString("last-login", "-")
                ));
            }
            return accounts;
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return List.of();
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT uuid, username, registration_ip, last_ip, created_at, last_login " +
                            "FROM " + getAuthTableName() + " WHERE registration_ip = ? OR last_ip = ? ORDER BY username;"
            )) {
                ps.setString(1, ipAddress);
                ps.setString(2, ipAddress);
                try (ResultSet rs = ps.executeQuery()) {
                    List<AccountIpEntry> accounts = new ArrayList<>();
                    while (rs.next()) {
                        accounts.add(new AccountIpEntry(
                                rs.getString("username"),
                                rs.getString("uuid"),
                                stringOrDash(rs.getString("registration_ip")),
                                stringOrDash(rs.getString("last_ip")),
                                stringOrDash(rs.getString("created_at")),
                                stringOrDash(rs.getString("last_login"))
                        ));
                    }
                    return accounts;
                }
            }
        } catch (SQLException ignored) {
        }
        return List.of();
    }

    public void startCaptcha(Player player) {
        if (!ensureVpnCheckReady(player)) {
            sendMessage(player, "messages.vpn-check-wait", true);
            updateAuthBossBar(player);
            return;
        }

        prepareAdaptiveSecurity(player);
        if (shouldBypassCaptchaForTrustedIp(player)) {
            captchaVerifiedPlayers.add(player.getUniqueId());
            extraCaptchaPlayers.remove(player.getUniqueId());
            sendMessage(player, "messages.adaptive-captcha-bypass", true);
            continueAfterCaptcha(player);
            updateAuthBossBar(player);
            return;
        }

        if (!getConfig().getBoolean("auth-settings.captcha.enabled", true)) {
            captchaVerifiedPlayers.add(player.getUniqueId());
            continueAfterCaptcha(player);
            updateAuthBossBar(player);
            return;
        }

        CaptchaChallenge challenge = createCaptchaChallenge(player);
        captchaChallenges.put(player.getUniqueId(), challenge);
        if (challenge.type().equals("MAP") && getConfig().getBoolean("auth-settings.captcha.map.give-item", true)) {
            giveCaptchaMap(player, challenge.display());
            lockCaptchaView(player);
        }
        updateAuthBossBar(player);
        sendCaptchaPrompt(player);
    }

    public void sendCaptchaPrompt(Player player) {
        CaptchaChallenge challenge = captchaChallenges.get(player.getUniqueId());
        if (challenge == null || challenge.isExpired()) {
            startCaptcha(player);
            return;
        }

        sendMessage(player, challenge.type().equals("MAP") ? "messages.captcha-map-prompt" : "messages.captcha-prompt", true, Map.of(
                "type", challenge.type(),
                "challenge", challenge.display()
        ));
    }

    public boolean verifyCaptcha(Player player, String input) {
        CaptchaChallenge challenge = captchaChallenges.get(player.getUniqueId());
        if (challenge == null || challenge.isExpired()) {
            removeCaptchaMaps(player);
            startCaptcha(player);
            sendMessage(player, "messages.captcha-expired", true);
            return false;
        }

        boolean caseSensitive = getConfig().getBoolean("auth-settings.captcha.case-sensitive", false);
        boolean valid = caseSensitive
                ? challenge.answer().equals(input)
                : challenge.answer().equalsIgnoreCase(input);

        if (valid) {
            captchaChallenges.remove(player.getUniqueId());
            captchaVerifiedPlayers.add(player.getUniqueId());
            removeCaptchaMaps(player);
            playConfiguredSound(player, "auth-settings.captcha.success-sound");
            showCaptchaSuccessPopup(player);
            continueAfterCaptcha(player);
            updateAuthBossBar(player);
            return true;
        }

        CaptchaChallenge updated = challenge.failedAttempt();
        captchaChallenges.put(player.getUniqueId(), updated);

        int maxAttempts = Math.max(1, getConfig().getInt("auth-settings.captcha.max-attempts", 5));
        if (updated.attempts() >= maxAttempts) {
            captchaChallenges.remove(player.getUniqueId());
            removeCaptchaMaps(player);
            if (isCaptchaKickEnabled()) {
                restorePreviousLocation(player);
                restoreAuthInventory(player);
                hideAuthBossBar(player);
                player.kickPlayer(getRawStringMessage("messages.captcha-kick", true, Map.of(
                        "max", String.valueOf(maxAttempts)
                )));
            } else {
                startCaptcha(player);
            }
            return false;
        }

        sendMessage(player, "messages.captcha-wrong", true, Map.of(
                "remaining", String.valueOf(maxAttempts - updated.attempts())
        ));
        return false;
    }

    private boolean isCaptchaKickEnabled() {
        if (getConfig().isSet("auth-settings.captcha.kick-enabled")) {
            return getConfig().getBoolean("auth-settings.captcha.kick-enabled", true);
        }
        return getConfig().getBoolean("auth-settings.captcha.kick-on-fail", true);
    }

    public long getCaptchaCooldownRemainingSeconds(Player player) {
        long cooldownSeconds = Math.max(0L, getConfig().getLong("auth-settings.captcha.cooldown-seconds", 2L));
        if (cooldownSeconds <= 0L) return 0L;

        long now = System.currentTimeMillis();
        long nextAllowed = captchaCooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (nextAllowed <= now) return 0L;
        return (long) Math.ceil((nextAllowed - now) / 1000.0);
    }

    public void markCaptchaCooldown(Player player) {
        long cooldownSeconds = Math.max(0L, getConfig().getLong("auth-settings.captcha.cooldown-seconds", 2L));
        if (cooldownSeconds <= 0L) return;
        captchaCooldowns.put(player.getUniqueId(), System.currentTimeMillis() + cooldownSeconds * 1000L);
    }

    private void showCaptchaSuccessPopup(Player player) {
        String subtitlePath = getPostCaptchaMessagePath(player);
        String title = getFormattedMessageString("messages.captcha-success-title", false);
        String subtitle = getFormattedMessageString(subtitlePath, false);
        player.showTitle(Title.title(
                miniMessage.deserialize(title),
                miniMessage.deserialize(subtitle),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700))
        ));
    }

    private String getPostCaptchaMessagePath(Player player) {
        if (shouldSkipPasswordLoginForTwoFactor(player)) {
            return "messages.captcha-two-factor-popup";
        }
        if (isAccountRegistered(player.getUniqueId())) {
            return shouldUsePinLogin(player.getUniqueId())
                    ? "messages.captcha-pin-popup"
                    : "messages.captcha-login-popup";
        }
        return shouldUsePinRegistration()
                ? "messages.captcha-setpin-popup"
                : "messages.captcha-register-popup";
    }

    private void continueAfterCaptcha(Player player) {
        if (shouldSkipPasswordLoginForTwoFactor(player)) {
            startTwoFactorLogin(player);
            return;
        }
        openPinGuiIfNeeded(player);
    }

    public boolean shouldSkipPasswordLoginForTwoFactor(Player player) {
        return unauthenticatedPlayers.contains(player.getUniqueId())
                && isAccountRegistered(player.getUniqueId())
                && isTwoFactorEnabled(player)
                && !isWaitingTwoFactor(player);
    }

    public boolean isWaitingTwoFactor(Player player) {
        return pendingTwoFactorPlayers.contains(player.getUniqueId());
    }

    public boolean isTwoFactorEnabled(Player player) {
        if (!getConfig().getBoolean("auth-settings.two-factor.enabled", true)) return false;
        String secret = getTwoFactorSecret(player.getUniqueId());
        return secret != null && !secret.isBlank();
    }

    public void startTwoFactorLogin(Player player) {
        pendingTwoFactorPlayers.add(player.getUniqueId());
        restartAuthTimeout(player, getTwoFactorTimeoutTicks());
        updateAuthBossBar(player);
        sendMessage(player, "messages.two-factor-login-required", true);
    }

    public long getInitialAuthTimeoutTicks(Player player) {
        if (isWaitingTwoFactor(player)) {
            return getTwoFactorTimeoutTicks();
        }
        if (shouldSkipPasswordLoginForTwoFactor(player)) {
            return Math.max(getMinimumAuthTimeoutTicks(), getConfig().getLong("auth-settings.two-factor.pre-login-timeout-ticks", 600L));
        }
        return Math.max(getMinimumAuthTimeoutTicks(), getConfig().getLong("auth-settings.timeout.ticks", 1800L));
    }

    private long getTwoFactorTimeoutTicks() {
        return Math.max(getMinimumAuthTimeoutTicks(), getConfig().getLong("auth-settings.two-factor.timeout-ticks", 1200L));
    }

    private long getMinimumAuthTimeoutTicks() {
        return Math.max(1L, getConfig().getLong("auth-settings.timeout.minimum-ticks", 20L));
    }

    private void restartAuthTimeout(Player player, long timeoutTicks) {
        if (authListener != null) {
            authListener.startAuthTimeout(player, timeoutTicks);
        } else {
            markAuthTimeout(player, timeoutTicks);
        }
    }

    public void completeTwoFactorLogin(Player player, String code) {
        String secret = getTwoFactorSecret(player.getUniqueId());
        if (secret == null || !verifyTotp(secret, code)) {
            sendMessage(player, "messages.two-factor-code-invalid", true);
            return;
        }

        pendingTwoFactorPlayers.remove(player.getUniqueId());
        wrongPasswordAttempts.remove(player.getUniqueId());
        long securityQuestionTimeout = Math.max(getMinimumAuthTimeoutTicks(),
                getConfig().getLong("auth-settings.two-factor.security-question-after-two-factor-timeout-ticks", 600L));
        if (beginMissingRegistrationSecurityQuestion(player, securityQuestionTimeout, true)) {
            return;
        }
        playConfiguredSound(player, "auth-settings.sounds.two-factor-success");
        completeLogin(player, true);
        rememberAuthSession(player);
        updateAccountSnapshot(player, true);

        if (getConfig().getBoolean("console-logging.log-auth-success", true)) {
            logInfo(
                    player.getName() + " iki aşamalı doğrulama ile giriş yaptı.",
                    player.getName() + " completed login with two-factor authentication."
            );
        }
    }

    public String createPendingTwoFactorSetup(Player player) {
        int secretLength = Math.max(16, Math.min(128, getConfig().getInt("auth-settings.two-factor.secret-length", 32)));
        String secret = randomBase32(secretLength);
        pendingTwoFactorSetups.put(player.getUniqueId(), secret);
        return secret;
    }

    public void clearPendingTwoFactorSetup(UUID uuid) {
        pendingTwoFactorSetups.remove(uuid);
    }

    public String createTwoFactorQrUrl(Player player, String secret) {
        String issuer = getConfig().getString("auth-settings.two-factor.issuer", "AethelGuard");
        if (issuer == null || issuer.isBlank()) {
            issuer = "AethelGuard";
        }
        String labelFormat = getConfig().getString("auth-settings.two-factor.qr-label-format", "{issuer}:{player}");
        if (labelFormat == null || labelFormat.isBlank()) {
            labelFormat = "{issuer}:{player}";
        }
        String label = labelFormat
                .replace("{issuer}", issuer)
                .replace("{player}", player.getName());
        String otpauth = "otpauth://totp/" + urlEncode(label)
                + "?secret=" + urlEncode(secret)
                + "&issuer=" + urlEncode(issuer)
                + "&digits=" + getTotpDigits()
                + "&period=" + Math.max(10L, Math.min(120L, getConfig().getLong("auth-settings.two-factor.time-step-seconds", 30L)));
        String size = getConfig().getString("auth-settings.two-factor.qr-size", "220x220");
        if (size == null || !size.matches("\\d{2,4}x\\d{2,4}")) {
            size = "220x220";
        }
        return "https://api.qrserver.com/v1/create-qr-code/?data=" + urlEncode(otpauth) + "&size=" + urlEncode(size);
    }

    private String urlEncode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    public boolean confirmTwoFactorSetup(Player player, String code) {
        String secret = pendingTwoFactorSetups.get(player.getUniqueId());
        if (secret == null) {
            sendMessage(player, "messages.two-factor-setup-missing", true);
            return false;
        }

        if (!verifyTotp(secret, code)) {
            sendMessage(player, "messages.two-factor-code-invalid", true);
            return false;
        }

        if (setTwoFactorSecret(player.getUniqueId(), secret)) {
            pendingTwoFactorSetups.remove(player.getUniqueId());
            markSecurityCooldown(player, "two-factor-setup");
            sendMessage(player, "messages.two-factor-enabled", true);
            return true;
        } else {
            sendMessage(player, "messages.two-factor-error", true);
            return false;
        }
    }

    public boolean disableTwoFactor(Player player, String code) {
        String secret = getTwoFactorSecret(player.getUniqueId());
        if (secret == null || secret.isBlank()) {
            sendMessage(player, "messages.two-factor-status-disabled", true);
            return false;
        }

        if (!verifyTotp(secret, code)) {
            sendMessage(player, "messages.two-factor-code-invalid", true);
            return false;
        }

        if (setTwoFactorSecret(player.getUniqueId(), null)) {
            pendingTwoFactorSetups.remove(player.getUniqueId());
            markSecurityCooldown(player, "two-factor-disable");
            sendMessage(player, "messages.two-factor-disabled", true);
            return true;
        } else {
            sendMessage(player, "messages.two-factor-error", true);
            return false;
        }
    }

    public SecurityQuestion createPendingSecurityQuestion(Player player) {
        Map<String, String> questions = loadSecurityQuestions();
        if (questions.isEmpty()) {
            String fallbackId = getConfig().getString("recovery.security-questions.fallback-id", "fallback");
            String fallbackText = getConfig().getString("recovery.security-questions.fallback-text", "What is your favorite color?");
            SecurityQuestion fallback = new SecurityQuestion(
                    fallbackId == null || fallbackId.isBlank() ? "fallback" : fallbackId,
                    fallbackText == null || fallbackText.isBlank() ? "What is your favorite color?" : fallbackText
            );
            pendingSecurityQuestions.put(player.getUniqueId(), fallback);
            return fallback;
        }

        List<Map.Entry<String, String>> entries = new ArrayList<>(questions.entrySet());
        String selectionMode = getConfig().getString("recovery.security-questions.selection-mode", "RANDOM");
        Map.Entry<String, String> selected = selectionMode != null && selectionMode.equalsIgnoreCase("FIRST")
                ? entries.get(0)
                : entries.get(random.nextInt(entries.size()));
        SecurityQuestion question = new SecurityQuestion(selected.getKey(), selected.getValue());
        pendingSecurityQuestions.put(player.getUniqueId(), question);
        return question;
    }

    public boolean confirmSecurityQuestion(Player player, String answer) {
        SecurityQuestion question = pendingSecurityQuestions.get(player.getUniqueId());
        if (question == null) return false;
        boolean saved = setSecurityQuestion(player.getUniqueId(), question, answer);
        if (saved) {
            pendingSecurityQuestions.remove(player.getUniqueId());
        }
        return saved;
    }

    public void clearPendingSecurityQuestion(UUID uuid) {
        pendingSecurityQuestions.remove(uuid);
    }

    public boolean shouldRequireSecurityQuestionAfterRegister() {
        return getConfig().getBoolean("recovery.enabled", true)
                && getConfig().getBoolean("recovery.security-questions.enabled", true)
                && getConfig().getBoolean("recovery.security-questions.require-after-register", true);
    }

    public boolean beginRegistrationSecurityQuestion(Player player) {
        if (!shouldRequireSecurityQuestionAfterRegister()) {
            return false;
        }

        beginRegistrationSecurityQuestion(player, null);
        return true;
    }

    public boolean beginMissingRegistrationSecurityQuestion(Player player, Long timeoutTicks) {
        return beginMissingRegistrationSecurityQuestion(player, timeoutTicks, false);
    }

    public boolean beginMissingRegistrationSecurityQuestion(Player player, Long timeoutTicks, boolean afterTwoFactor) {
        if (!shouldRequireSecurityQuestionAfterRegister()
                || getStoredSecurityQuestion(player.getUniqueId()) != null) {
            return false;
        }

        UUID uuid = player.getUniqueId();
        loginSecurityQuestionPlayers.add(uuid);
        if (afterTwoFactor) {
            twoFactorSecurityQuestionPlayers.add(uuid);
        }
        beginRegistrationSecurityQuestion(player, timeoutTicks);
        return true;
    }

    private void beginRegistrationSecurityQuestion(Player player, Long timeoutTicks) {
        SecurityQuestion question = createPendingSecurityQuestion(player);
        registrationSecurityQuestionPlayers.add(player.getUniqueId());
        if (timeoutTicks != null) {
            restartAuthTimeout(player, timeoutTicks);
        }
        clearPlayerChat(player);
        updateAuthBossBar(player);
        showRegistrationSecurityQuestionTitle(player);
        sendMessage(player, "messages.security-question-register-explain", true,
                Map.of("question", question.text()));
        sendMessage(player, "messages.security-question-register-answer", true);
    }

    public boolean isRegistrationSecurityQuestionPending(Player player) {
        return isRegistrationSecurityQuestionPending(player.getUniqueId());
    }

    public boolean isRegistrationSecurityQuestionPending(UUID uuid) {
        return registrationSecurityQuestionPlayers.contains(uuid);
    }

    public boolean completeRegistrationSecurityQuestion(Player player, String answer) {
        UUID uuid = player.getUniqueId();
        if (!registrationSecurityQuestionPlayers.contains(uuid)) {
            return false;
        }

        if (!confirmSecurityQuestion(player, answer)) {
            sendMessage(player, "messages.security-question-no-pending", true);
            return true;
        }

        registrationSecurityQuestionPlayers.remove(uuid);
        sendMessage(player, "messages.security-question-register-saved", true);
        if (loginSecurityQuestionPlayers.remove(uuid)) {
            finishLoginAfterSecurityQuestion(player, twoFactorSecurityQuestionPlayers.remove(uuid));
            return true;
        }
        finishRegistrationAfterSecurityQuestion(player);
        return true;
    }

    public void clearRegistrationSecurityQuestion(UUID uuid) {
        registrationSecurityQuestionPlayers.remove(uuid);
        loginSecurityQuestionPlayers.remove(uuid);
        twoFactorSecurityQuestionPlayers.remove(uuid);
        pendingSecurityQuestions.remove(uuid);
    }

    private void showRegistrationSecurityQuestionTitle(Player player) {
        String title = getFormattedMessageString("messages.security-question-register-title", false);
        String subtitle = getFormattedMessageString("messages.security-question-register-subtitle", false);
        player.showTitle(Title.title(
                miniMessage.deserialize(title),
                miniMessage.deserialize(subtitle),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700))
        ));
    }

    private void finishRegistrationAfterSecurityQuestion(Player player) {
        if (!player.isOnline()) return;

        String authMode = getAuthMode(player.getUniqueId());
        playConfiguredSound(player, authMode.equals("PIN")
                ? "auth-settings.sounds.pin-gui-success"
                : "auth-settings.sounds.register-success");
        completeLogin(player, false);
        rememberAuthSession(player);
        player.teleport(player.getWorld().getSpawnLocation());
        updateAccountSnapshot(player, true);

        if (getConfig().getBoolean("console-logging.log-auth-success", true)) {
            if (authMode.equals("PIN")) {
                logInfo(
                        player.getName() + " PIN ile başarıyla kayıt oldu.",
                        player.getName() + " registered successfully with PIN."
                );
            } else {
                logInfo(
                        player.getName() + " başarıyla kayıt oldu.",
                        player.getName() + " registered successfully."
                );
            }
        }

        sendMessage(player, authMode.equals("PIN")
                ? "messages.pin-register-success"
                : "messages.register-success", true);
    }

    private void finishLoginAfterSecurityQuestion(Player player, boolean afterTwoFactor) {
        if (!player.isOnline()) return;

        playConfiguredSound(player, afterTwoFactor
                ? "auth-settings.sounds.two-factor-success"
                : "auth-settings.sounds.login-success");
        completeLogin(player, true);
        rememberAuthSession(player);
        updateAccountSnapshot(player, true);

        if (getConfig().getBoolean("console-logging.log-auth-success", true)) {
            if (afterTwoFactor) {
                logInfo(
                        player.getName() + " iki asamali dogrulama ve guvenlik sorusu ile giris yapti.",
                        player.getName() + " completed login with two-factor authentication and a security question."
                );
            } else {
                logInfo(
                        player.getName() + " guvenlik sorusunu tamamlayarak giris yapti.",
                        player.getName() + " completed login after finishing the security question."
                );
            }
        }
    }

    public SecurityQuestion getStoredSecurityQuestion(UUID uuid) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return null;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            String id = config.getString("security-question.id");
            String text = config.getString("security-question.text");
            String hash = config.getString("security-question.answer-hash");
            return id == null || text == null || hash == null ? null : new SecurityQuestion(id, text);
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return null;
            try (PreparedStatement ps = conn.prepareStatement("SELECT security_question_id, security_question_text, security_question_hash FROM " + getAuthTableName() + " WHERE uuid = ?;")) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getString("security_question_hash") != null) {
                        return new SecurityQuestion(rs.getString("security_question_id"), rs.getString("security_question_text"));
                    }
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    public boolean verifySecurityQuestionAnswer(UUID uuid, String answer) {
        String hash = getSecurityQuestionHash(uuid);
        return hash != null && BCrypt.checkpw(normalizeRecoveryAnswer(answer), hash);
    }

    private boolean setSecurityQuestion(UUID uuid, SecurityQuestion question, String answer) {
        String hash = BCrypt.hashpw(normalizeRecoveryAnswer(answer), BCrypt.gensalt());
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return false;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            config.set("security-question.id", question.id());
            config.set("security-question.text", question.text());
            config.set("security-question.answer-hash", hash);
            try {
                config.save(userFile);
                return true;
            } catch (IOException ignored) {
                return false;
            }
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement ps = conn.prepareStatement("UPDATE " + getAuthTableName() + " SET security_question_id = ?, security_question_text = ?, security_question_hash = ? WHERE uuid = ?;")) {
                ps.setString(1, question.id());
                ps.setString(2, question.text());
                ps.setString(3, hash);
                ps.setString(4, uuid.toString());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException ignored) {
            return false;
        }
    }

    public boolean resetSecurityQuestion(UUID uuid) {
        boolean updated;
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return false;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            config.set("security-question.id", null);
            config.set("security-question.text", null);
            config.set("security-question.answer-hash", null);
            try {
                config.save(userFile);
                updated = true;
            } catch (IOException ignored) {
                updated = false;
            }
        } else {
            try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
                if (conn == null) return false;
                try (PreparedStatement ps = conn.prepareStatement("UPDATE " + getAuthTableName() + " SET security_question_id = NULL, security_question_text = NULL, security_question_hash = NULL WHERE uuid = ?;")) {
                    ps.setString(1, uuid.toString());
                    updated = ps.executeUpdate() > 0;
                }
            } catch (SQLException ignored) {
                updated = false;
            }
        }
        if (updated) {
            clearRegistrationSecurityQuestion(uuid);
        }
        return updated;
    }

    public boolean unregisterAccount(AccountStatus status) {
        if (status == null || !status.found()) return false;
        boolean deleted = getConfig().getBoolean("database.enabled", false)
                ? unregisterDatabaseAccount(status.username())
                : unregisterLocalAccount(status);
        if (deleted) {
            clearDeletedAccountState(status);
        }
        return deleted;
    }

    private boolean unregisterLocalAccount(AccountStatus status) {
        File file = null;
        if (status.uuid() != null) {
            File byUuid = new File(getLocalUsersFolder(), status.uuid() + ".yml");
            if (byUuid.exists()) {
                file = byUuid;
            }
        }
        if (file == null) {
            File[] files = getLocalUsersFolder().listFiles((dir, name) -> name.endsWith(".yml"));
            if (files != null) {
                for (File candidate : files) {
                    FileConfiguration config = YamlConfiguration.loadConfiguration(candidate);
                    if (config.getString("username", "").equalsIgnoreCase(status.username())) {
                        file = candidate;
                        break;
                    }
                }
            }
        }

        boolean deleted = file != null && file.delete();
        if (deleted) {
            rebuildUserIndex();
        }
        return deleted;
    }

    private boolean unregisterDatabaseAccount(String username) {
        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + getAuthTableName() + " WHERE LOWER(username) = LOWER(?);")) {
                ps.setString(1, username);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException ignored) {
            return false;
        }
    }

    private void clearDeletedAccountState(AccountStatus status) {
        UUID uuid = status.uuid();
        if (uuid == null) return;

        loggedInPlayers.remove(uuid);
        unauthenticatedPlayers.remove(uuid);
        wrongPasswordAttempts.remove(uuid);
        wrongPinAttempts.remove(uuid);
        clearAuthSession(uuid);
        clearCaptchaState(uuid);
        clearTwoFactorState(uuid);
        clearRegistrationSecurityQuestion(uuid);

        Player player = getServer().getPlayer(uuid);
        if (player != null) {
            closePinGui(player);
            player.kickPlayer(getRawStringMessage("messages.admin-unregister-kick", true));
        }
    }

    private String getSecurityQuestionHash(UUID uuid) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return null;
            return YamlConfiguration.loadConfiguration(userFile).getString("security-question.answer-hash");
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return null;
            try (PreparedStatement ps = conn.prepareStatement("SELECT security_question_hash FROM " + getAuthTableName() + " WHERE uuid = ?;")) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getString("security_question_hash");
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    private Map<String, String> loadSecurityQuestions() {
        String langCode = getConfig().getString("default-language", "TR").toLowerCase(Locale.ROOT);
        File dir = new File(getDataFolder(), "security_questions");
        File file = new File(dir, "security_questions_" + langCode + ".yml");
        if (!file.exists()) {
            file = new File(dir, "security_questions_en.yml");
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        Map<String, String> questions = new LinkedHashMap<>();
        org.bukkit.configuration.ConfigurationSection section = config.getConfigurationSection("questions");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                questions.put(key, section.getString(key, key));
            }
        }
        return questions;
    }

    private String normalizeRecoveryAnswer(String answer) {
        String normalized = answer == null ? "" : answer;
        if (getConfig().getBoolean("recovery.security-questions.answer-trim", true)) {
            normalized = normalized.trim();
        }
        if (getConfig().getBoolean("recovery.security-questions.answer-case-sensitive", false)) {
            return normalized;
        }
        String localeName = getConfig().getString("recovery.security-questions.answer-locale", "ROOT");
        Locale locale = localeName != null && localeName.equalsIgnoreCase("TR")
                ? Locale.forLanguageTag("tr-TR")
                : Locale.ROOT;
        return normalized.toLowerCase(locale);
    }

    public List<String> generateBackupCodes(Player player) {
        List<String> codes = new ArrayList<>();
        List<String> hashes = new ArrayList<>();
        int count = Math.max(1, getConfig().getInt("recovery.backup-codes.count", 6));
        int length = Math.max(6, getConfig().getInt("recovery.backup-codes.length", 10));
        String alphabet = getConfig().getString("recovery.backup-codes.alphabet", "ABCDEFGHJKLMNPQRSTUVWXYZ23456789");
        if (alphabet == null || alphabet.length() < 2) {
            alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        }
        boolean caseSensitive = getConfig().getBoolean("recovery.backup-codes.consume-case-sensitive", false);
        for (int i = 0; i < count; i++) {
            String code = randomString(alphabet, length);
            codes.add(code);
            String storedCode = caseSensitive ? code : code.toUpperCase(Locale.ROOT);
            hashes.add(BCrypt.hashpw(storedCode, BCrypt.gensalt()));
        }
        return setBackupCodeHashes(player.getUniqueId(), hashes) ? codes : List.of();
    }

    public boolean consumeBackupCode(UUID uuid, String code) {
        List<String> hashes = getBackupCodeHashes(uuid);
        String submitted = getConfig().getBoolean("recovery.backup-codes.consume-case-sensitive", false)
                ? code
                : code == null ? "" : code.toUpperCase(Locale.ROOT);
        for (int i = 0; i < hashes.size(); i++) {
            if (BCrypt.checkpw(submitted, hashes.get(i))) {
                hashes.remove(i);
                return setBackupCodeHashes(uuid, hashes);
            }
        }
        return false;
    }

    private List<String> getBackupCodeHashes(UUID uuid) {
        String joined = getAccountString(uuid, "backup-codes.hashes", "backup_code_hashes");
        if (joined == null || joined.isBlank()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(joined.split("\\|")));
    }

    private boolean setBackupCodeHashes(UUID uuid, List<String> hashes) {
        return setAccountString(uuid, "backup-codes.hashes", String.join("|", hashes), "backup_code_hashes");
    }

    public String getRecoveryMethod(UUID uuid) {
        String method = getAccountString(uuid, "recovery.method", "recovery_method");
        String defaultMethod = getConfig().getString("recovery.default-method", "question");
        if (defaultMethod == null || defaultMethod.isBlank()) {
            defaultMethod = "question";
        }
        return method == null || method.isBlank() ? defaultMethod : method;
    }

    public boolean setRecoveryMethod(UUID uuid, String method) {
        return setAccountString(uuid, "recovery.method", method, "recovery_method");
    }

    public boolean updateAccountPassword(UUID uuid, String hash) {
        boolean updated = setAccountString(uuid, "password.hash", hash, "password");
        if (updated) {
            setPasswordUsable(uuid, true);
        }
        return updated;
    }

    public boolean isPasswordUsable(UUID uuid) {
        String usable = getAccountString(uuid, "password.usable", "password_usable");
        return usable == null || usable.isBlank() || usable.equalsIgnoreCase("true") || usable.equals("1");
    }

    public boolean setPasswordUsable(UUID uuid, boolean usable) {
        return setAccountString(uuid, "password.usable", String.valueOf(usable), "password_usable");
    }

    public String defaultAuthMode() {
        String configured = getPinString("default-auth-mode", "PASSWORD");
        return configured != null && configured.equalsIgnoreCase("PIN") ? "PIN" : "PASSWORD";
    }

    public boolean isPinEnabled() {
        return getPinBoolean("enabled", true);
    }

    public boolean shouldUsePinRegistration() {
        return isPinEnabled() && defaultAuthMode().equals("PIN");
    }

    public boolean isPlayerAuthModeChangeAllowed() {
        return getPinBoolean("allow-player-auth-mode-change", true);
    }

    public int getPinWrongMaxAttempts() {
        return Math.max(1, getPinInt("wrong-pin.max-attempts", 3));
    }

    public boolean isPinWrongKickEnabled() {
        return getPinBoolean("wrong-pin.kick-enabled", true);
    }

    public boolean isPinNumericOnly() {
        return getPinBoolean("numeric-only", true);
    }

    public boolean isPinPasswordFallbackAllowed() {
        return getPinBoolean("allow-password-fallback-when-pin-invalid", true);
    }

    public boolean shouldUsePinLogin(UUID uuid) {
        return isPinEnabled() && getAuthMode(uuid).equals("PIN") && hasUsablePin(uuid);
    }

    public String getAuthMode(UUID uuid) {
        String mode = getAccountString(uuid, "auth-mode", "auth_mode");
        if (mode == null || mode.isBlank()) {
            mode = "PASSWORD";
        }
        return mode.equalsIgnoreCase("PIN") ? "PIN" : "PASSWORD";
    }

    public boolean setAuthMode(UUID uuid, String mode) {
        String normalized = mode != null && mode.equalsIgnoreCase("PIN") ? "PIN" : "PASSWORD";
        return setAccountString(uuid, "auth-mode", normalized, "auth_mode");
    }

    public String getPinHash(UUID uuid) {
        return getAccountString(uuid, "pin.hash", "pin_hash");
    }

    public boolean hasUsablePin(UUID uuid) {
        return isUsableBcryptHash(getPinHash(uuid));
    }

    public boolean canPasswordFallbackWhenPinInvalid(UUID uuid) {
        return isPasswordUsable(uuid)
                && getPinBoolean("allow-password-fallback-when-pin-invalid", true)
                && invalidPinHashAction().equals("ALLOW_PASSWORD_FALLBACK");
    }

    public String invalidPinHashAction() {
        String configured = getPinString("invalid-hash-action", "ALLOW_PASSWORD_FALLBACK");
        return configured != null && configured.equalsIgnoreCase("BLOCK_LOGIN") ? "BLOCK_LOGIN" : "ALLOW_PASSWORD_FALLBACK";
    }

    private String getPinString(String path, String fallback) {
        String legacyPath = "pin." + path;
        if (getConfig().isSet(legacyPath)) {
            return getConfig().getString(legacyPath, fallback);
        }
        return getConfig().getString("auth-settings.pin." + path, fallback);
    }

    private boolean getPinBoolean(String path, boolean fallback) {
        String legacyPath = "pin." + path;
        if (getConfig().isSet(legacyPath)) {
            return getConfig().getBoolean(legacyPath, fallback);
        }
        return getConfig().getBoolean("auth-settings.pin." + path, fallback);
    }

    private int getPinInt(String path, int fallback) {
        String legacyPath = "pin." + path;
        if (getConfig().isSet(legacyPath)) {
            return getConfig().getInt(legacyPath, fallback);
        }
        return getConfig().getInt("auth-settings.pin." + path, fallback);
    }

    private List<String> getPinStringList(String path) {
        String legacyPath = "pin." + path;
        if (getConfig().isSet(legacyPath)) {
            return getConfig().getStringList(legacyPath);
        }
        return getConfig().getStringList("auth-settings.pin." + path);
    }

    public boolean shouldWarnInvalidPinHash() {
        return getConfig().getBoolean("diagnostics.warn-invalid-pin-hash", true);
    }

    public boolean isUsableBcryptHash(String hash) {
        if (hash == null || hash.isBlank()) {
            return false;
        }
        try {
            BCrypt.checkpw("", hash);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }

    public boolean updateAccountPin(UUID uuid, String hash) {
        return setAccountString(uuid, "pin.hash", hash, "pin_hash");
    }

    public PinPolicyResult validatePinPolicy(String pin) {
        if (!isPinEnabled()) {
            return PinPolicyResult.error("messages.pin-disabled", Map.of());
        }

        String safePin = pin == null ? "" : pin;
        if (safePin.length() < PIN_LENGTH) {
            return PinPolicyResult.error("messages.pin-too-short", Map.of("min", String.valueOf(PIN_LENGTH)));
        }
        if (safePin.length() > PIN_LENGTH) {
            return PinPolicyResult.error("messages.pin-too-long", Map.of("max", String.valueOf(PIN_LENGTH)));
        }
        if (getPinBoolean("numeric-only", true) && !safePin.matches("\\d+")) {
            return PinPolicyResult.error("messages.pin-numeric-only", Map.of());
        }
        if (!getPinBoolean("allow-repeated-digits", false) && isRepeatedPin(safePin)) {
            return PinPolicyResult.error("messages.pin-repeated-blocked", Map.of());
        }
        if (!getPinBoolean("allow-sequential-digits", false) && isSequentialPin(safePin)) {
            return PinPolicyResult.error("messages.pin-sequential-blocked", Map.of());
        }
        if (getPinBoolean("block-common-pins", true)
                && getPinStringList("common-pins").contains(safePin)) {
            return PinPolicyResult.error("messages.pin-common-blocked", Map.of());
        }

        return PinPolicyResult.ok();
    }

    private boolean isRepeatedPin(String pin) {
        if (pin.isEmpty()) return false;
        for (int i = 1; i < pin.length(); i++) {
            if (pin.charAt(i) != pin.charAt(0)) return false;
        }
        return true;
    }

    private boolean isSequentialPin(String pin) {
        if (!pin.matches("\\d+") || pin.length() < 3) return false;
        boolean ascending = true;
        boolean descending = true;
        for (int i = 1; i < pin.length(); i++) {
            int previous = pin.charAt(i - 1) - '0';
            int current = pin.charAt(i) - '0';
            ascending &= current == previous + 1;
            descending &= current == previous - 1;
        }
        return ascending || descending;
    }

    public long getSecurityCooldownRemainingMillis(Player player, String key) {
        if (!getConfig().getBoolean("security-cooldowns.enabled", true)) return 0L;
        long hours = getConfig().getLong("security-cooldowns.commands." + key + "-hours", 0L);
        if (hours <= 0L) return 0L;
        return getCooldownRemainingMillis(player.getUniqueId(), key, hours);
    }

    public void markSecurityCooldown(Player player, String key) {
        if (!getConfig().getBoolean("security-cooldowns.enabled", true)) return;
        setCooldownTimestamp(player.getUniqueId(), key, System.currentTimeMillis());
    }

    public boolean isCustomCommandOnCooldown(Player player, String commandLine) {
        if (!getConfig().getBoolean("security-cooldowns.enabled", true)) return false;
        if (!getConfig().getBoolean("security-cooldowns.custom.enabled", true)) return false;
        String lower = commandLine.toLowerCase(Locale.ROOT);
        for (String command : getConfig().getStringList("security-cooldowns.custom.commands")) {
            String normalized = command.toLowerCase(Locale.ROOT);
            if (lower.equals(normalized) || lower.startsWith(normalized + " ")) {
                return getCooldownRemainingMillis(player.getUniqueId(), "custom-" + normalized.replace("/", ""), getConfig().getLong("security-cooldowns.custom.hours", 24L)) > 0L;
            }
        }
        return false;
    }

    public long getCustomCommandCooldownRemainingMillis(Player player, String commandLine) {
        String lower = commandLine.toLowerCase(Locale.ROOT);
        for (String command : getConfig().getStringList("security-cooldowns.custom.commands")) {
            String normalized = command.toLowerCase(Locale.ROOT);
            if (lower.equals(normalized) || lower.startsWith(normalized + " ")) {
                return getCooldownRemainingMillis(player.getUniqueId(), "custom-" + normalized.replace("/", ""), getConfig().getLong("security-cooldowns.custom.hours", 24L));
            }
        }
        return 0L;
    }

    public void markCustomCommandCooldown(Player player, String commandLine) {
        if (!getConfig().getBoolean("security-cooldowns.custom.enabled", true)) return;
        String lower = commandLine.toLowerCase(Locale.ROOT);
        for (String command : getConfig().getStringList("security-cooldowns.custom.commands")) {
            String normalized = command.toLowerCase(Locale.ROOT);
            if (lower.equals(normalized) || lower.startsWith(normalized + " ")) {
                setCooldownTimestamp(player.getUniqueId(), "custom-" + normalized.replace("/", ""), System.currentTimeMillis());
                return;
            }
        }
    }

    public String formatDuration(long millis) {
        long seconds = Math.max(1L, (long) Math.ceil(millis / 1000.0));
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long remainingSeconds = seconds % 60;
        if (hours > 0) return hours + "h " + minutes + "m";
        if (minutes > 0) return minutes + "m " + remainingSeconds + "s";
        return remainingSeconds + "s";
    }

    private long getCooldownRemainingMillis(UUID uuid, String key, long hours) {
        long lastUsed = getCooldownTimestamp(uuid, key);
        if (lastUsed <= 0L) return 0L;
        long expiresAt = lastUsed + hours * 60L * 60L * 1000L;
        return Math.max(0L, expiresAt - System.currentTimeMillis());
    }

    private long getCooldownTimestamp(UUID uuid, String key) {
        String raw = getAccountString(uuid, "security.cooldowns." + key, "security_cooldowns");
        if (raw == null) return 0L;
        if (getConfig().getBoolean("database.enabled", false)) {
            for (String part : raw.split(";")) {
                String[] pieces = part.split("=", 2);
                if (pieces.length == 2 && pieces[0].equals(key)) {
                    try {
                        return Long.parseLong(pieces[1]);
                    } catch (NumberFormatException ignored) {
                        return 0L;
                    }
                }
            }
            return 0L;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private void setCooldownTimestamp(UUID uuid, String key, long timestamp) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            setAccountString(uuid, "security.cooldowns." + key, String.valueOf(timestamp), "security_cooldowns");
            return;
        }

        String raw = getAccountString(uuid, "security.cooldowns." + key, "security_cooldowns");
        Map<String, String> values = new LinkedHashMap<>();
        if (raw != null && !raw.isBlank()) {
            for (String part : raw.split(";")) {
                String[] pieces = part.split("=", 2);
                if (pieces.length == 2) values.put(pieces[0], pieces[1]);
            }
        }
        values.put(key, String.valueOf(timestamp));
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            parts.add(entry.getKey() + "=" + entry.getValue());
        }
        setAccountString(uuid, "security.cooldowns." + key, String.join(";", parts), "security_cooldowns");
    }

    private String getAccountString(UUID uuid, String localPath, String dbColumn) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return null;
            return YamlConfiguration.loadConfiguration(userFile).getString(localPath);
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return null;
            try (PreparedStatement ps = conn.prepareStatement("SELECT " + dbColumn + " FROM " + getAuthTableName() + " WHERE uuid = ?;")) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getString(dbColumn);
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    private boolean setAccountString(UUID uuid, String localPath, String value, String dbColumn) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return false;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            config.set(localPath, value);
            try {
                config.save(userFile);
                return true;
            } catch (IOException ignored) {
                return false;
            }
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement ps = conn.prepareStatement("UPDATE " + getAuthTableName() + " SET " + dbColumn + " = ? WHERE uuid = ?;")) {
                ps.setString(1, value);
                ps.setString(2, uuid.toString());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException ignored) {
            return false;
        }
    }

    private String getTwoFactorSecret(UUID uuid) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return null;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            return config.getBoolean("two-factor.enabled", false) ? config.getString("two-factor.secret") : null;
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return null;
            try (PreparedStatement ps = conn.prepareStatement("SELECT auth_type, totp_secret FROM " + getAuthTableName() + " WHERE uuid = ?;")) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && "TOTP".equalsIgnoreCase(rs.getString("auth_type"))) {
                        return rs.getString("totp_secret");
                    }
                }
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    private boolean setTwoFactorSecret(UUID uuid, String secret) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return false;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            config.set("two-factor.enabled", secret != null);
            config.set("two-factor.secret", secret);
            try {
                config.save(userFile);
                return true;
            } catch (IOException ignored) {
                return false;
            }
        }

        try (java.sql.Connection conn = getDatabaseManager().getConnection()) {
            if (conn == null) return false;
            try (PreparedStatement ps = conn.prepareStatement("UPDATE " + getAuthTableName() + " SET auth_type = ?, totp_secret = ? WHERE uuid = ?;")) {
                ps.setString(1, secret == null ? "TEXT" : "TOTP");
                ps.setString(2, secret);
                ps.setString(3, uuid.toString());
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException ignored) {
            return false;
        }
    }

    public boolean resetTwoFactor(UUID uuid) {
        boolean updated = setTwoFactorSecret(uuid, null);
        if (updated) {
            clearTwoFactorState(uuid);
            twoFactorSecurityQuestionPlayers.remove(uuid);
        }
        return updated;
    }

    private boolean verifyTotp(String secret, String code) {
        int digits = getTotpDigits();
        if (code == null || !code.matches("\\d{" + digits + "}")) return false;
        long stepSeconds = Math.max(10L, Math.min(120L, getConfig().getLong("auth-settings.two-factor.time-step-seconds", 30L)));
        long currentStep = System.currentTimeMillis() / 1000L / stepSeconds;
        int window = Math.max(0, getConfig().getInt("auth-settings.two-factor.code-window", 1));
        for (long step = currentStep - window; step <= currentStep + window; step++) {
            String generated = generateTotp(secret, step);
            if (generated != null && generated.equals(code)) return true;
        }
        return false;
    }

    private String generateTotp(String secret, long timeStep) {
        try {
            byte[] key = decodeBase32(secret);
            byte[] data = new byte[8];
            long value = timeStep;
            for (int i = 7; i >= 0; i--) {
                data[i] = (byte) (value & 0xFF);
                value >>= 8;
            }

            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int digits = getTotpDigits();
            int modulo = (int) Math.pow(10, digits);
            return String.format(Locale.US, "%0" + digits + "d", binary % modulo);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String randomBase32(int length) {
        return randomString("ABCDEFGHIJKLMNOPQRSTUVWXYZ234567", length);
    }

    private int getTotpDigits() {
        return Math.max(6, Math.min(8, getConfig().getInt("auth-settings.two-factor.code-digits", 6)));
    }

    private byte[] decodeBase32(String value) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int buffer = 0;
        int bitsLeft = 0;
        for (char raw : value.replace("=", "").toUpperCase(Locale.ROOT).toCharArray()) {
            int val = alphabet.indexOf(raw);
            if (val < 0) continue;
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                output.write((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return output.toByteArray();
    }

    public void clearCaptchaState(UUID uuid) {
        captchaChallenges.remove(uuid);
        captchaVerifiedPlayers.remove(uuid);
        captchaCooldowns.remove(uuid);
        extraCaptchaPlayers.remove(uuid);
    }

    public void clearTwoFactorState(UUID uuid) {
        pendingTwoFactorPlayers.remove(uuid);
        pendingTwoFactorSetups.remove(uuid);
    }

    private CaptchaChallenge createCaptchaChallenge(Player player) {
        List<String> types = getCaptchaTypesForPlayer(player);
        if (types.isEmpty()) {
            types = List.of(getConfig().getString("auth-settings.captcha.empty-types-fallback", "MAP"));
        }

        String type = types.get(random.nextInt(types.size())).toUpperCase(Locale.ROOT);
        int minimumLength = Math.max(1, getConfig().getInt("auth-settings.captcha.minimum-length", 3));
        int length = Math.max(minimumLength, getConfig().getInt("auth-settings.captcha.length", 5));
        long timeoutMs = Math.max(10L, getConfig().getLong("auth-settings.captcha.timeout-seconds", 60L)) * 1000L;
        long expiresAt = System.currentTimeMillis() + timeoutMs;

        return switch (type) {
            case "NUMERIC" -> {
                String code = randomString(configuredAlphabet("auth-settings.captcha.numeric-alphabet", "0123456789"), length);
                yield new CaptchaChallenge("NUMERIC", code, code, 0, expiresAt);
            }
            case "ALPHANUMERIC" -> {
                String code = randomString(configuredAlphabet("auth-settings.captcha.alphanumeric-alphabet", "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"), length);
                yield new CaptchaChallenge("ALPHANUMERIC", code, code, 0, expiresAt);
            }
            case "MATH" -> {
                int minNumber = getConfig().getInt("auth-settings.captcha.math.min-number", 1);
                int maxNumber = getConfig().getInt("auth-settings.captcha.math.max-number", 9);
                if (maxNumber < minNumber) {
                    int swap = minNumber;
                    minNumber = maxNumber;
                    maxNumber = swap;
                }
                minNumber = Math.max(-999, minNumber);
                maxNumber = Math.min(999, maxNumber);
                int range = Math.max(1, maxNumber - minNumber + 1);
                int left = random.nextInt(range) + minNumber;
                int right = random.nextInt(range) + minNumber;
                boolean allowAddition = getConfig().getBoolean("auth-settings.captcha.math.allow-addition", true);
                boolean allowSubtraction = getConfig().getBoolean("auth-settings.captcha.math.allow-subtraction", true);
                boolean plus = !allowSubtraction || (allowAddition && random.nextBoolean());
                String question = left + (plus ? " + " : " - ") + right;
                String answer = String.valueOf(plus ? left + right : left - right);
                yield new CaptchaChallenge("MATH", question, answer, 0, expiresAt);
            }
            case "MAP" -> {
                String code = randomString(configuredAlphabet("auth-settings.captcha.map-alphabet", "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"), length);
                yield new CaptchaChallenge("MAP", code, code, 0, expiresAt);
            }
            default -> {
                String code = randomString(configuredAlphabet("auth-settings.captcha.text-alphabet", "ABCDEFGHJKLMNPQRSTUVWXYZ"), length);
                yield new CaptchaChallenge("TEXT", code, code, 0, expiresAt);
            }
        };
    }

    private String configuredAlphabet(String path, String fallback) {
        String alphabet = getConfig().getString(path, fallback);
        return alphabet == null || alphabet.length() < 2 ? fallback : alphabet;
    }

    private List<String> getCaptchaTypesForPlayer(Player player) {
        if (!extraCaptchaPlayers.getOrDefault(player.getUniqueId(), false)) {
            return getConfig().getStringList("auth-settings.captcha.types");
        }

        String mode = getConfig().getString("adaptive-security.suspicious-ip-extra-captcha.captcha-mode", "RANDOM_EXCEPT_NORMAL").toUpperCase(Locale.ROOT);
        if (mode.equals("FIXED")) {
            return List.of(getConfig().getString("adaptive-security.suspicious-ip-extra-captcha.fixed-type", "MATH"));
        }

        List<String> extraTypes = new ArrayList<>(getConfig().getStringList("adaptive-security.suspicious-ip-extra-captcha.types"));
        if (extraTypes.isEmpty()) {
            extraTypes = new ArrayList<>(List.of("TEXT", "NUMERIC", "ALPHANUMERIC", "MATH"));
        }

        if (mode.equals("RANDOM_EXCEPT_NORMAL")) {
            Set<String> normalTypes = new HashSet<>();
            for (String type : getConfig().getStringList("auth-settings.captcha.types")) {
                normalTypes.add(type.toUpperCase(Locale.ROOT));
            }
            List<String> filtered = new ArrayList<>();
            for (String type : extraTypes) {
                if (!normalTypes.contains(type.toUpperCase(Locale.ROOT))) {
                    filtered.add(type);
                }
            }
            if (!filtered.isEmpty()) {
                return filtered;
            }
        }

        return extraTypes;
    }

    private String randomString(String alphabet, int length) {
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return builder.toString();
    }

    private void giveCaptchaMap(Player player, String code) {
        removeCaptchaMaps(player);

        MapView mapView = getServer().createMap(player.getWorld());
        for (MapRenderer renderer : mapView.getRenderers()) {
            mapView.removeRenderer(renderer);
        }
        mapView.addRenderer(new CaptchaMapRenderer(code));

        ItemStack mapItem = new ItemStack(Material.FILLED_MAP);
        MapMeta meta = (MapMeta) mapItem.getItemMeta();
        if (meta != null) {
            meta.setMapView(mapView);
            meta.displayName(miniMessage.deserialize(getConfig().getString("auth-settings.captcha.map.item-name", "<yellow>Captcha")));
            meta.getPersistentDataContainer().set(captchaMapKey(), PersistentDataType.BYTE, (byte) 1);
            mapItem.setItemMeta(meta);
        }
        int slot = Math.max(0, Math.min(35, getConfig().getInt("auth-settings.captcha.map.slot", 0)));
        int heldSlot = Math.max(0, Math.min(8, getConfig().getInt("auth-settings.captcha.map.held-slot", 0)));
        player.getInventory().setItem(slot, mapItem);
        player.getInventory().setHeldItemSlot(heldSlot);
        player.updateInventory();
    }

    private void removeCaptchaMaps(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        boolean changed = false;

        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (isCaptchaMap(item)) {
                contents[i] = null;
                changed = true;
            }
        }

        if (changed) {
            player.getInventory().setContents(contents);
            player.updateInventory();
        }
    }

    public void lockCaptchaView(Player player) {
        if (!isCaptchaRequired(player)) return;
        int heldSlot = Math.max(0, Math.min(8, getConfig().getInt("auth-settings.captcha.map.held-slot", 0)));
        player.getInventory().setHeldItemSlot(heldSlot);
        Location location = player.getLocation().clone();
        double pitch = Math.max(-90.0, Math.min(90.0, getConfig().getDouble("auth-settings.captcha.map.lock-view-pitch", 90.0)));
        location.setPitch((float) pitch);
        player.teleport(location);
    }

    private boolean isCaptchaMap(ItemStack item) {
        if (item == null || item.getType() != Material.FILLED_MAP || !(item.getItemMeta() instanceof MapMeta meta)) {
            return false;
        }
        Byte marker = meta.getPersistentDataContainer().get(captchaMapKey(), PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    private NamespacedKey captchaMapKey() {
        return new NamespacedKey(this, "captcha_map");
    }

    public void rememberAuthSession(Player player) {
        if (!getConfig().getBoolean("auth-settings.sessions.enabled", true)) return;
        if (!isPlayerAutoLoginEnabled(player.getUniqueId())) {
            authSessions.remove(player.getUniqueId());
            return;
        }

        String ipAddress = player.getAddress() == null
                ? "UNKNOWN"
                : player.getAddress().getAddress().getHostAddress();
        long durationMinutes = Math.max(1L, getConfig().getLong("auth-settings.sessions.duration-minutes", 10L));
        long expiresAt = System.currentTimeMillis() + (durationMinutes * 60_000L);
        authSessions.put(player.getUniqueId(), new AuthSession(ipAddress, expiresAt));
    }

    public Map<UUID, String[]> getAuthSessionSummaries() {
        removeExpiredAuthSessions();

        Map<UUID, String[]> summaries = new LinkedHashMap<>();
        for (Map.Entry<UUID, AuthSession> entry : authSessions.entrySet()) {
            AuthSession session = entry.getValue();
            summaries.put(entry.getKey(), new String[]{
                    session.ipAddress(),
                    formatDate(new Date(session.expiresAt()))
            });
        }
        return summaries;
    }

    public boolean clearAuthSession(UUID uuid) {
        return authSessions.remove(uuid) != null;
    }

    public boolean hasActiveAuthSession(UUID uuid) {
        removeExpiredAuthSessions();
        return authSessions.containsKey(uuid);
    }

    public String getAuthSessionRemaining(UUID uuid) {
        removeExpiredAuthSessions();
        AuthSession session = authSessions.get(uuid);
        return session == null ? "-" : formatDuration(Math.max(0L, session.expiresAt() - System.currentTimeMillis()));
    }

    public boolean isPlayerAutoLoginEnabled(UUID uuid) {
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return true;
            return YamlConfiguration.loadConfiguration(userFile)
                    .getBoolean("sessions.auto-login-enabled", true);
        }
        String value = getAccountString(uuid, "sessions.auto-login-enabled", "session_auto_login_enabled");
        return value == null || value.isBlank() || value.equalsIgnoreCase("true") || value.equals("1");
    }

    public boolean setPlayerAutoLoginEnabled(UUID uuid, boolean enabled) {
        boolean updated;
        if (!getConfig().getBoolean("database.enabled", false)) {
            File userFile = new File(getLocalUsersFolder(), uuid + ".yml");
            if (!userFile.exists()) return false;
            FileConfiguration config = YamlConfiguration.loadConfiguration(userFile);
            config.set("sessions.auto-login-enabled", enabled);
            try {
                config.save(userFile);
                updated = true;
            } catch (IOException ignored) {
                updated = false;
            }
        } else {
            updated = setAccountString(uuid, "sessions.auto-login-enabled",
                    String.valueOf(enabled), "session_auto_login_enabled");
        }
        if (updated && !enabled) {
            authSessions.remove(uuid);
        }
        return updated;
    }

    public boolean canPlayerControlAutoLogin() {
        return getConfig().getBoolean("auth-settings.sessions.allow-player-control", true);
    }

    public int clearAllAuthSessions() {
        int count = authSessions.size();
        authSessions.clear();
        return count;
    }

    private void removeExpiredAuthSessions() {
        long now = System.currentTimeMillis();
        authSessions.entrySet().removeIf(entry -> entry.getValue().expiresAt() < now);
    }

    public boolean consumeValidAuthSession(Player player) {
        if (!getConfig().getBoolean("auth-settings.sessions.enabled", true)) return false;
        if (!isPlayerAutoLoginEnabled(player.getUniqueId())) {
            authSessions.remove(player.getUniqueId());
            return false;
        }

        AuthSession session = authSessions.get(player.getUniqueId());
        if (session == null) return false;

        if (session.expiresAt() < System.currentTimeMillis()) {
            authSessions.remove(player.getUniqueId());
            return false;
        }

        if (getConfig().getBoolean("auth-settings.sessions.match-ip", true)) {
            String currentIp = player.getAddress() == null
                    ? "UNKNOWN"
                    : player.getAddress().getAddress().getHostAddress();
            if (!session.ipAddress().equals(currentIp)) {
                authSessions.remove(player.getUniqueId());
                return false;
            }
        }

        loggedInPlayers.add(player.getUniqueId());
        unauthenticatedPlayers.remove(player.getUniqueId());
        wrongPasswordAttempts.remove(player.getUniqueId());
        clearAuthEffects(player);
        clearRegistrationSecurityQuestion(player.getUniqueId());
        restorePreviousLocation(player);
        previousLocations.remove(player.getUniqueId());
        restoreAuthInventory(player);
        hideAuthBossBar(player);
        recordAdaptiveSuccessfulAuth(player);
        updateAccountSnapshot(player, true);
        sendMessage(player, "messages.session-login-success", true);

        if (getConfig().getBoolean("console-logging.log-auth-success", true)) {
            logInfo(
                    player.getName() + " aktif oturum ile otomatik giriş yaptı.",
                    player.getName() + " logged in automatically with an active session."
            );
        }
        return true;
    }

    public void forceUnlogin(Player player) {
        loggedInPlayers.remove(player.getUniqueId());
        unauthenticatedPlayers.add(player.getUniqueId());
        wrongPasswordAttempts.remove(player.getUniqueId());
        authSessions.remove(player.getUniqueId());
        rememberPreviousLocation(player);
        hideInventoryForAuth(player);

        if (getConfig().getBoolean("auth-settings.teleport-to-void", true)) {
            player.teleport(getVoidLocation(player));
            sendMessage(player, "messages.secure-void-zone", true);
        }

        applyAuthEffects(player);
        startCaptcha(player);
    }

    private record AuthInventorySnapshot(ItemStack[] storage, ItemStack[] armor, ItemStack[] extra) {
    }

    public record SecurityQuestion(String id, String text) {
    }

    private record CaptchaChallenge(String type, String display, String answer, int attempts, long expiresAt) {
        private boolean isExpired() {
            return expiresAt < System.currentTimeMillis();
        }

        private CaptchaChallenge failedAttempt() {
            return new CaptchaChallenge(type, display, answer, attempts + 1, expiresAt);
        }
    }

    private static class CaptchaMapRenderer extends MapRenderer {
        private final String code;
        private boolean rendered;

        private CaptchaMapRenderer(String code) {
            this.code = code;
        }

        @Override
        public void render(MapView map, MapCanvas canvas, Player player) {
            if (rendered) return;

            BufferedImage image = new BufferedImage(128, 128, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            Random seededRandom = new Random(code.hashCode() * 31L + 17L);

            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics.setColor(new Color(238, 241, 228));
            graphics.fillRect(0, 0, 128, 128);

            for (int i = 0; i < 250; i++) {
                graphics.setColor(new Color(
                        120 + seededRandom.nextInt(120),
                        120 + seededRandom.nextInt(120),
                        120 + seededRandom.nextInt(120),
                        100 + seededRandom.nextInt(120)
                ));
                int x = seededRandom.nextInt(128);
                int y = seededRandom.nextInt(128);
                graphics.fillRect(x, y, 1 + seededRandom.nextInt(2), 1 + seededRandom.nextInt(2));
            }

            for (int i = 0; i < 11; i++) {
                graphics.setColor(new Color(
                        30 + seededRandom.nextInt(180),
                        30 + seededRandom.nextInt(180),
                        30 + seededRandom.nextInt(180)
                ));
                graphics.drawLine(
                        seededRandom.nextInt(128),
                        seededRandom.nextInt(128),
                        seededRandom.nextInt(128),
                        seededRandom.nextInt(128)
                );
            }

            graphics.setFont(new Font("Serif", Font.BOLD | Font.ITALIC, 30));
            FontMetrics metrics = graphics.getFontMetrics();
            int totalWidth = metrics.stringWidth(code);
            int startX = Math.max(8, (128 - totalWidth) / 2);

            for (int i = 0; i < code.length(); i++) {
                char character = code.charAt(i);
                int charX = startX + i * Math.max(18, totalWidth / Math.max(1, code.length()));
                int charY = 72 + seededRandom.nextInt(14) - 7;
                double angle = Math.toRadians(seededRandom.nextInt(35) - 17);

                graphics.rotate(angle, charX, charY);
                graphics.setColor(new Color(
                        20 + seededRandom.nextInt(120),
                        20 + seededRandom.nextInt(120),
                        20 + seededRandom.nextInt(120)
                ));
                graphics.drawString(String.valueOf(character), charX, charY);
                graphics.rotate(-angle, charX, charY);
            }

            graphics.dispose();

            canvas.drawImage(0, 0, image);
            rendered = true;
        }
    }

    private record AuthSession(String ipAddress, long expiresAt) {
    }

    public record AccountIpEntry(String username, String uuid, String registrationIp, String lastIp, String createdAt, String lastLogin) {
    }

    private record VpnCheckResult(boolean suspicious, long checkedAt, String reason) {
    }

    private record VpnProviderResult(boolean success, boolean suspicious, String reason) {
    }

    public record PasswordPolicyResult(boolean valid, String messagePath, Map<String, String> placeholders) {
        private static PasswordPolicyResult ok() {
            return new PasswordPolicyResult(true, "", Map.of());
        }

        private static PasswordPolicyResult error(String messagePath, Map<String, String> placeholders) {
            return new PasswordPolicyResult(false, messagePath, placeholders);
        }
    }

    public record PinPolicyResult(boolean valid, String messagePath, Map<String, String> placeholders) {
        private static PinPolicyResult ok() {
            return new PinPolicyResult(true, "", Map.of());
        }

        private static PinPolicyResult error(String messagePath, Map<String, String> placeholders) {
            return new PinPolicyResult(false, messagePath, placeholders);
        }
    }

    public MiniMessage getMiniMessage() { return miniMessage; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public ChatInputManager getChatInputManager() { return chatInputManager; }
    public Set<UUID> getUnauthenticatedPlayers() { return unauthenticatedPlayers; }
    public Map<UUID, Location> getPreviousLocations() { return previousLocations; }
    public Map<UUID, Integer> getWrongPasswordAttempts() { return wrongPasswordAttempts; }
    public Map<UUID, Integer> getWrongPinAttempts() { return wrongPinAttempts; }

    public int getCaptchaChallengeCount() {
        return captchaChallenges.size();
    }

    public int getPendingTwoFactorCount() {
        return pendingTwoFactorPlayers.size();
    }

    public boolean hasTwoFactorEnabled(UUID uuid) {
        return getTwoFactorSecret(uuid) != null;
    }

    public int getBackupCodeCount(UUID uuid) {
        return getBackupCodeHashes(uuid).size();
    }

    public boolean isTemporarilyAuthLocked(UUID uuid) {
        if (!getConfig().getBoolean("auth-settings.temporary-lockout.enabled", true)) {
            clearTemporaryAuthLockout(uuid);
            return false;
        }

        Long lockedUntil = temporaryAuthLockouts.get(uuid);
        if (lockedUntil == null) return false;

        if (lockedUntil <= System.currentTimeMillis()) {
            clearTemporaryAuthLockout(uuid);
            return false;
        }
        return true;
    }

    public long getTemporaryAuthLockoutRemainingMillis(UUID uuid) {
        if (!isTemporarilyAuthLocked(uuid)) return 0L;
        return Math.max(0L, temporaryAuthLockouts.get(uuid) - System.currentTimeMillis());
    }

    public boolean registerFailedAuthKick(UUID uuid) {
        if (!getConfig().getBoolean("auth-settings.temporary-lockout.enabled", true)) return false;

        int cycles = authFailureKickCycles.getOrDefault(uuid, 0) + 1;
        if (cycles >= AUTH_LOCKOUT_KICK_CYCLES) {
            temporaryAuthLockouts.put(uuid, System.currentTimeMillis() + getTemporaryAuthLockoutDurationMillis());
            authFailureKickCycles.put(uuid, AUTH_LOCKOUT_KICK_CYCLES);
            return true;
        }

        authFailureKickCycles.put(uuid, cycles);
        return false;
    }

    public void clearTemporaryAuthLockout(UUID uuid) {
        temporaryAuthLockouts.remove(uuid);
        authFailureKickCycles.remove(uuid);
    }

    private long getTemporaryAuthLockoutDurationMillis() {
        long minutes = Math.max(1L, getConfig().getLong("auth-settings.temporary-lockout.duration-minutes", 5L));
        return minutes * 60L * 1000L;
    }

    public void kickTemporaryAuthLocked(Player player, String messagePath) {
        restorePreviousLocation(player);
        restoreAuthInventory(player);
        hideAuthBossBar(player);
        player.kickPlayer(getRawStringMessage(messagePath, true,
                Map.of("time", formatDuration(getTemporaryAuthLockoutRemainingMillis(player.getUniqueId())))));
    }

    public long markAuthTimeout(Player player, long timeoutTicks) {
        long timeoutMillis = Math.max(1L, timeoutTicks) * 50L;
        long deadline = System.currentTimeMillis() + timeoutMillis;
        authTimeoutDeadlines.put(player.getUniqueId(), deadline);
        return deadline;
    }

    public long getAuthTimeoutRemainingSeconds(Player player) {
        Long deadline = authTimeoutDeadlines.get(player.getUniqueId());
        if (deadline == null) {
            long configuredTicks = getInitialAuthTimeoutTicks(player);
            return Math.max(0L, configuredTicks / 20L);
        }
        return Math.max(0L, (deadline - System.currentTimeMillis()) / 1000L);
    }

    public boolean isAuthTimeoutExpired(Player player) {
        Long deadline = authTimeoutDeadlines.get(player.getUniqueId());
        return deadline != null && System.currentTimeMillis() >= deadline;
    }

    public boolean isAuthTimeoutDeadline(Player player, long deadline) {
        Long current = authTimeoutDeadlines.get(player.getUniqueId());
        return current != null && current == deadline;
    }

    public void clearAuthTimeout(UUID uuid) {
        authTimeoutDeadlines.remove(uuid);
    }

    public boolean openPinGuiIfNeeded(Player player) {
        return pinGui != null && pinGui.openForCurrentState(player);
    }

    public boolean isPinGuiOpen(Player player) {
        return pinGui != null && pinGui.isOpen(player);
    }

    public void closePinGui(Player player) {
        if (pinGui != null) {
            pinGui.closeForSuccess(player);
        }
    }

    public boolean showPinGuiError(Player player) {
        return pinGui != null && pinGui.showError(player);
    }

    public boolean openPinGuiForPasswordCreation(Player player, Runnable onSuccess, Runnable onCancel) {
        return pinGui != null
                && pinGui.openPasswordCreationVerification(player, onSuccess, onCancel);
    }

    public void openPinGuiPreview(Player player, String theme) {
        if (pinGui != null) {
            pinGui.openPreview(player, theme);
        }
    }

    public List<String> getPinGuiThemes() {
        return getFontManager().pinFontNames();
    }
}

package me.aethelster.aethelguard;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FontManager {
    private static final List<String> DIGIT_KEYS = List.of("0", "1", "2", "3", "4", "5", "6", "7", "8", "9");
    private static final List<String> ACTION_KEYS = List.of("confirm", "clear", "backspace", "exit");
    private static final List<String> SEARCH_KEYS = buildSearchKeys();

    private final AethelGuard plugin;
    private final Map<String, PinFont> pinFonts = new LinkedHashMap<>();
    private final Map<String, SearchFont> searchFonts = new LinkedHashMap<>();
    private PinFont fallbackPinFont = PinFont.empty();

    public FontManager(AethelGuard plugin) {
        this.plugin = plugin;
    }

    public ReloadResult reload() {
        int imported = importTemplate();
        loadBuiltInFonts();
        int custom = loadCustomFonts();
        syncAvailableLists();
        plugin.syncFontsConfigLayout();
        return new ReloadResult(imported, custom, pinFonts.keySet(), searchFonts.keySet());
    }

    public PinFont resolvePinFont(String override, boolean useSpecialButtons) {
        String requested = normalize(override);
        if (requested.isBlank()) {
            requested = normalize(plugin.getFontsConfig().getString("pin.active-font", plugin.getPinGuiTheme()));
        }
        PinFont font = pinFonts.getOrDefault(requested, fallbackPinFont);
        if (useSpecialButtons) {
            PinFont special = pinFonts.get("__special__");
            if (special != null) {
                return font.withActions(special.actions());
            }
        }
        return font;
    }

    public String searchCharacter(String character) {
        String requested = normalize(plugin.getFontsConfig().getString("search.active-font", "monitor"));
        SearchFont font = searchFonts.get(requested);
        if (font == null) return "";
        return font.characters().getOrDefault(character, "");
    }

    public List<String> pinFontNames() {
        return pinFonts.keySet().stream()
                .filter(name -> !name.startsWith("__"))
                .toList();
    }

    public List<String> searchFontNames() {
        return searchFonts.keySet().stream().toList();
    }

    private void loadBuiltInFonts() {
        pinFonts.clear();
        searchFonts.clear();

        FileConfiguration config = loadBundledFontsConfig();
        Map<Integer, String> statusDigits = readDigitMap(config.getConfigurationSection("pin.status.digits"));
        String attemptLabel = config.getString("pin.status.attempt-label", "");
        String colon = config.getString("pin.status.colon", "");
        Map<String, String> specialActions = readStringMap(config.getConfigurationSection("pin.special-actions"), ACTION_KEYS);
        pinFonts.put("__special__", new PinFont(Map.of(), statusDigits, "", specialActions, attemptLabel, colon));

        ConfigurationSection pinSection = config.getConfigurationSection("pin.fonts");
        if (pinSection != null) {
            for (String name : pinSection.getKeys(false)) {
                ConfigurationSection section = pinSection.getConfigurationSection(name);
                PinFont font = readPinFont(section, statusDigits, specialActions, attemptLabel, colon);
                if (font.isUsable()) {
                    pinFonts.put(normalize(name), font);
                }
            }
        }
        fallbackPinFont = pinFonts.getOrDefault("quartz", pinFonts.values().stream()
                .filter(PinFont::isUsable)
                .findFirst()
                .orElse(PinFont.empty()));

        ConfigurationSection searchSection = config.getConfigurationSection("search.fonts");
        if (searchSection != null) {
            for (String name : searchSection.getKeys(false)) {
                ConfigurationSection section = searchSection.getConfigurationSection(name + ".characters");
                SearchFont font = readSearchFont(section);
                if (!font.characters().isEmpty()) {
                    searchFonts.put(normalize(name), font);
                }
            }
        }
    }

    private FileConfiguration loadBundledFontsConfig() {
        try (InputStream inputStream = plugin.getResource("builtin-fonts.yml")) {
            if (inputStream == null) {
                plugin.logWarning(
                        "Bundled font verisi bulunamadi.",
                        "Bundled font data could not be found."
                );
                return new YamlConfiguration();
            }
            return YamlConfiguration.loadConfiguration(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        } catch (IOException e) {
            plugin.logWarning(
                    "Bundled font verisi okunamadi.",
                    "Bundled font data could not be read."
            );
            e.printStackTrace();
            return new YamlConfiguration();
        }
    }

    private int loadCustomFonts() {
        File folder = new File(plugin.getDataFolder(), "custom-fonts");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.logWarning(
                    "custom-fonts klasoru olusturulamadi.",
                    "Could not create custom-fonts folder."
            );
            return 0;
        }

        int loaded = 0;
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files == null) return 0;

        for (File file : files) {
            FileConfiguration custom = YamlConfiguration.loadConfiguration(file);
            String name = normalize(custom.getString("name", stripExtension(file.getName())));
            String category = normalize(custom.getString("category", ""));
            if (!isSafeName(name)) {
                plugin.logWarning(
                        "Gecersiz custom font dosyasi atlandi: " + file.getName(),
                        "Skipped invalid custom font file: " + file.getName()
                );
                continue;
            }
            if (category.equals("pin")) {
                PinFont font = readPinFont(custom.getConfigurationSection("pin"),
                        fallbackPinFont.statusDigits(), fallbackPinFont.actions(), fallbackPinFont.attemptLabel(), fallbackPinFont.colon());
                if (font.isUsable()) {
                    pinFonts.put(name, font);
                    loaded++;
                }
            } else if (category.equals("search")) {
                SearchFont font = readSearchFont(custom.getConfigurationSection("search.characters"));
                if (!font.characters().isEmpty()) {
                    searchFonts.put(name, font);
                    loaded++;
                }
            } else {
                plugin.logWarning(
                        "Custom font kategorisi gecersiz: " + file.getName(),
                        "Invalid custom font category: " + file.getName()
                );
            }
        }
        return loaded;
    }

    private int importTemplate() {
        FileConfiguration template = plugin.getFontsConfig();
        String name = normalize(template.getString("custom-template.name", ""));
        String category = normalize(template.getString("custom-template.category", "search"));
        if (name.isBlank()) return 0;

        if (!isSafeName(name)) {
            plugin.logWarning(
                    "Font template name gecersiz, import iptal edildi: " + name,
                    "Font template name is invalid, import cancelled: " + name
            );
            return 0;
        }
        if (!category.equals("pin") && !category.equals("search")) {
            plugin.logWarning(
                    "Font template category pin veya search olmali.",
                    "Font template category must be pin or search."
            );
            return 0;
        }

        File folder = new File(plugin.getDataFolder(), "custom-fonts");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.logWarning(
                    "custom-fonts klasoru olusturulamadi.",
                    "Could not create custom-fonts folder."
            );
            return 0;
        }

        YamlConfiguration custom = new YamlConfiguration();
        custom.set("name", name);
        custom.set("category", category);

        if (category.equals("search")) {
            Map<String, String> characters = readStringMap(
                    template.getConfigurationSection("custom-template.search.characters"), SEARCH_KEYS);
            characters.entrySet().removeIf(entry -> entry.getValue().isBlank());
            if (characters.isEmpty()) {
                plugin.logWarning(
                        "Font template search karakterleri bos, import iptal edildi.",
                        "Font template search characters are empty, import cancelled."
                );
                return 0;
            }
            for (Map.Entry<String, String> entry : characters.entrySet()) {
                custom.set("search.characters." + entry.getKey(), entry.getValue());
            }
        } else {
            PinFont font = readPinFont(template.getConfigurationSection("custom-template.pin"), Map.of(), Map.of(), "", "");
            if (!font.isUsable()) {
                plugin.logWarning(
                        "Font template PIN verisi eksik, import iptal edildi.",
                        "Font template PIN data is incomplete, import cancelled."
                );
                return 0;
            }
            writePinFont(custom, "pin", font);
        }

        File target = new File(folder, name + ".yml");
        try {
            custom.save(target);
            resetTemplate();
            plugin.logConfigInfo(
                    "Custom font import edildi: " + name + " (" + category + ")",
                    "Custom font imported: " + name + " (" + category + ")"
            );
            return 1;
        } catch (IOException e) {
            plugin.logWarning(
                    "Custom font kaydedilemedi: " + name,
                    "Could not save custom font: " + name
            );
            e.printStackTrace();
            return 0;
        }
    }

    private void resetTemplate() {
        FileConfiguration config = plugin.getFontsConfig();
        config.set("custom-template.name", "");
        config.set("custom-template.category", "search");
        for (String key : SEARCH_KEYS) {
            config.set("custom-template.search.characters." + key, "");
        }
        for (String key : DIGIT_KEYS) {
            config.set("custom-template.pin.digits." + key, "");
            config.set("custom-template.pin.status.digits." + key, "");
        }
        config.set("custom-template.pin.secret", "");
        for (String key : ACTION_KEYS) {
            config.set("custom-template.pin.actions." + key, "");
        }
        config.set("custom-template.pin.status.attempt-label", "");
        config.set("custom-template.pin.status.colon", "");
        plugin.saveFontsConfig();
    }

    private void syncAvailableLists() {
        FileConfiguration config = plugin.getFontsConfig();
        List<String> pinNames = pinFontNames();
        List<String> searchNames = searchFontNames();
        boolean changed = false;
        if (!config.getStringList("pin.available-fonts").equals(pinNames)) {
            config.set("pin.available-fonts", pinNames);
            changed = true;
        }
        if (!config.getStringList("search.available-fonts").equals(searchNames)) {
            config.set("search.available-fonts", searchNames);
            changed = true;
        }
        if (changed) {
            plugin.saveFontsConfig();
        }
    }

    private PinFont readPinFont(ConfigurationSection section, Map<Integer, String> fallbackStatusDigits,
                                Map<String, String> fallbackActions, String fallbackAttemptLabel, String fallbackColon) {
        if (section == null) return PinFont.empty();
        Map<Integer, String> digits = readDigitMap(section.getConfigurationSection("digits"));
        Map<Integer, String> statusDigits = readDigitMap(section.getConfigurationSection("status.digits"));
        if (statusDigits.isEmpty()) {
            statusDigits = fallbackStatusDigits;
        }
        Map<String, String> actions = readStringMap(section.getConfigurationSection("actions"), ACTION_KEYS);
        if (actions.isEmpty()) {
            actions = fallbackActions;
        }
        String attemptLabel = section.getString("status.attempt-label", fallbackAttemptLabel);
        String colon = section.getString("status.colon", fallbackColon);
        return new PinFont(digits, statusDigits, section.getString("secret", ""), actions, attemptLabel, colon);
    }

    private SearchFont readSearchFont(ConfigurationSection section) {
        return new SearchFont(readStringMap(section, SEARCH_KEYS));
    }

    private Map<Integer, String> readDigitMap(ConfigurationSection section) {
        Map<Integer, String> result = new LinkedHashMap<>();
        if (section == null) return result;
        for (String key : DIGIT_KEYS) {
            String value = section.getString(key, "");
            if (value != null && !value.isBlank()) {
                result.put(Integer.parseInt(key), value);
            }
        }
        return result;
    }

    private Map<String, String> readStringMap(ConfigurationSection section, List<String> keys) {
        Map<String, String> result = new LinkedHashMap<>();
        if (section == null) return result;
        for (String key : keys) {
            String value = section.getString(key, "");
            if (value != null && !value.isBlank()) {
                result.put(key, value);
            }
        }
        return result;
    }

    private void writePinFont(YamlConfiguration custom, String path, PinFont font) {
        for (Map.Entry<Integer, String> entry : font.digits().entrySet()) {
            custom.set(path + ".digits." + entry.getKey(), entry.getValue());
        }
        custom.set(path + ".secret", font.secret());
        for (Map.Entry<String, String> entry : font.actions().entrySet()) {
            custom.set(path + ".actions." + entry.getKey(), entry.getValue());
        }
        custom.set(path + ".status.attempt-label", font.attemptLabel());
        custom.set(path + ".status.colon", font.colon());
        for (Map.Entry<Integer, String> entry : font.statusDigits().entrySet()) {
            custom.set(path + ".status.digits." + entry.getKey(), entry.getValue());
        }
    }

    private static List<String> buildSearchKeys() {
        List<String> keys = new ArrayList<>();
        for (char c = 'A'; c <= 'Z'; c++) keys.add(String.valueOf(c));
        for (char c = '0'; c <= '9'; c++) keys.add(String.valueOf(c));
        keys.add("_");
        return List.copyOf(keys);
    }

    private String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot <= 0 ? name : name.substring(0, dot);
    }

    private boolean isSafeName(String name) {
        return name != null && name.matches("[a-z0-9_-]{2,32}");
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public record PinFont(Map<Integer, String> digits, Map<Integer, String> statusDigits, String secret,
                          Map<String, String> actions, String attemptLabel, String colon) {
        public static PinFont empty() {
            return new PinFont(Map.of(), Map.of(), "", Map.of(), "", "");
        }

        public boolean isUsable() {
            return digits.size() == 10 && !secret.isBlank() && actions.keySet().containsAll(ACTION_KEYS);
        }

        public PinFont withActions(Map<String, String> replacementActions) {
            return new PinFont(digits, statusDigits, secret, replacementActions, attemptLabel, colon);
        }
    }

    public record SearchFont(Map<String, String> characters) {
    }

    public record ReloadResult(int importedTemplates, int customFonts, Set<String> pinFonts, Set<String> searchFonts) {
        public ReloadResult(int importedTemplates, int customFonts, Set<String> pinFonts, Set<String> searchFonts) {
            this.importedTemplates = importedTemplates;
            this.customFonts = customFonts;
            this.pinFonts = new LinkedHashSet<>(pinFonts);
            this.searchFonts = new LinkedHashSet<>(searchFonts);
        }
    }
}

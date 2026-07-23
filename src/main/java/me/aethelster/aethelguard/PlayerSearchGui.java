package me.aethelster.aethelguard;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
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
import org.bukkit.inventory.meta.SkullMeta;
import org.mindrot.jbcrypt.BCrypt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PlayerSearchGui implements Listener {
    private static final int KEYBOARD_SIZE = 54;
    private static final int PAGE_SIZE = 45;
    private static final int SELECTED_SIZE = 45;
    private static final int[] LIVE_RESULT_SLOTS = {36, 37, 38, 39, 40, 41, 42, 43, 44};
    private static final int[] PAGE_RESULT_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26
    };

    private static final int KEYBOARD_BACK_SLOT = 45;
    private static final int KEYBOARD_DELETE_SLOT = 46;
    private static final int KEYBOARD_CLEAR_SLOT = 47;
    private static final int KEYBOARD_SEARCH_SLOT = 49;
    private static final int KEYBOARD_CHAT_SLOT = 51;
    private static final int KEYBOARD_CLOSE_SLOT = 53;

    private static final int PAGE_BACK_SLOT = 36;
    private static final int PAGE_PREVIOUS_SLOT = 37;
    private static final int PAGE_REFRESH_SLOT = 40;
    private static final int PAGE_NEXT_SLOT = 43;
    private static final int PAGE_CLOSE_SLOT = 44;

    private static final int SELECTED_PLAYER_SLOT = 4;
    private static final int SELECTED_AUTH_STATUS_SLOT = 10;
    private static final int SELECTED_SESSION_SLOT = 12;
    private static final int SELECTED_CREDENTIALS_SLOT = 14;
    private static final int SELECTED_SECURITY_SLOT = 16;
    private static final int SELECTED_UNREGISTER_SLOT = 19;
    private static final int SELECTED_LINKED_SLOT = 21;
    private static final int SELECTED_DIAGNOSTICS_SLOT = 23;
    private static final int SELECTED_BACK_SLOT = 36;
    private static final int SELECTED_REFRESH_SLOT = 40;
    private static final int SELECTED_CLOSE_SLOT = 44;

    private static final int AUTH_STATUS_SIZE = 45;
    private static final int AUTH_STATUS_PLAYER_SLOT = 4;
    private static final int AUTH_STATUS_LOGIN_SLOT = 10;
    private static final int AUTH_STATUS_PASSWORD_SLOT = 12;
    private static final int AUTH_STATUS_PIN_SLOT = 14;
    private static final int AUTH_STATUS_TWO_FACTOR_SLOT = 16;
    private static final int AUTH_STATUS_RECOVERY_SLOT = 20;
    private static final int AUTH_STATUS_SESSION_SLOT = 22;
    private static final int AUTH_STATUS_ACTIVITY_SLOT = 24;
    private static final int AUTH_STATUS_BACK_SLOT = 36;
    private static final int AUTH_STATUS_REFRESH_SLOT = 40;
    private static final int AUTH_STATUS_CLOSE_SLOT = 44;

    private static final int SESSION_ACTIONS_SIZE = 45;
    private static final int SESSION_ACTION_PLAYER_SLOT = 4;
    private static final int SESSION_ACTION_SYSTEM_SLOT = 11;
    private static final int SESSION_ACTION_ACTIVE_SLOT = 13;
    private static final int SESSION_ACTION_TARGET_SLOT = 15;
    private static final int SESSION_ACTION_CLEAR_SLOT = 20;
    private static final int SESSION_ACTION_INFO_SLOT = 22;
    private static final int SESSION_ACTION_FORCE_SLOT = 24;
    private static final int SESSION_ACTION_BACK_SLOT = 36;
    private static final int SESSION_ACTION_REFRESH_SLOT = 40;
    private static final int SESSION_ACTION_CLOSE_SLOT = 44;

    private static final int SESSION_CONFIRM_SIZE = 45;
    private static final int SESSION_CONFIRM_SUMMARY_SLOT = 4;
    private static final int SESSION_CONFIRM_CANCEL_SLOT = 20;
    private static final int SESSION_CONFIRM_ACCEPT_SLOT = 24;
    private static final int SESSION_CONFIRM_BACK_SLOT = 36;
    private static final int SESSION_CONFIRM_REFRESH_SLOT = 40;
    private static final int SESSION_CONFIRM_CLOSE_SLOT = 44;

    private static final String ACTION_CLEAR_SESSION = "clear-session";
    private static final String ACTION_FORCE_UNLOGIN = "force-unlogin";

    private static final int CREDENTIAL_ACTIONS_SIZE = 45;
    private static final int CREDENTIAL_PLAYER_SLOT = 4;
    private static final int CREDENTIAL_PASSWORD_STATUS_SLOT = 11;
    private static final int CREDENTIAL_PIN_STATUS_SLOT = 13;
    private static final int CREDENTIAL_AUTH_MODE_SLOT = 15;
    private static final int CREDENTIAL_PASSWORD_ACTION_SLOT = 19;
    private static final int CREDENTIAL_SET_PIN_SLOT = 21;
    private static final int CREDENTIAL_INFO_SLOT = 22;
    private static final int CREDENTIAL_RESET_PIN_SLOT = 23;
    private static final int CREDENTIAL_BACK_SLOT = 36;
    private static final int CREDENTIAL_REFRESH_SLOT = 40;
    private static final int CREDENTIAL_CLOSE_SLOT = 44;

    private static final int CREDENTIAL_CONFIRM_SIZE = 45;
    private static final int CREDENTIAL_CONFIRM_SUMMARY_SLOT = 4;
    private static final int CREDENTIAL_CONFIRM_CANCEL_SLOT = 20;
    private static final int CREDENTIAL_CONFIRM_ACCEPT_SLOT = 24;
    private static final int CREDENTIAL_CONFIRM_BACK_SLOT = 36;
    private static final int CREDENTIAL_CONFIRM_REFRESH_SLOT = 40;
    private static final int CREDENTIAL_CONFIRM_CLOSE_SLOT = 44;

    private static final String ACTION_CHANGE_PASSWORD = "change-password";
    private static final String ACTION_SET_PIN = "set-pin";
    private static final String ACTION_RESET_PIN = "reset-pin";

    private static final int SECURITY_ACTIONS_SIZE = 45;
    private static final int SECURITY_PLAYER_SLOT = 4;
    private static final int SECURITY_TWO_FACTOR_STATUS_SLOT = 11;
    private static final int SECURITY_RECOVERY_STATUS_SLOT = 13;
    private static final int SECURITY_QUESTION_STATUS_SLOT = 15;
    private static final int SECURITY_RESET_TWO_FACTOR_SLOT = 19;
    private static final int SECURITY_RESET_QUESTION_SLOT = 21;
    private static final int SECURITY_INFO_SLOT = 22;
    private static final int SECURITY_BACKUP_CODES_SLOT = 23;
    private static final int SECURITY_BACK_SLOT = 36;
    private static final int SECURITY_REFRESH_SLOT = 40;
    private static final int SECURITY_CLOSE_SLOT = 44;

    private static final int SECURITY_CONFIRM_SIZE = 45;
    private static final int SECURITY_CONFIRM_SUMMARY_SLOT = 4;
    private static final int SECURITY_CONFIRM_CANCEL_SLOT = 20;
    private static final int SECURITY_CONFIRM_ACCEPT_SLOT = 24;
    private static final int SECURITY_CONFIRM_BACK_SLOT = 36;
    private static final int SECURITY_CONFIRM_REFRESH_SLOT = 40;
    private static final int SECURITY_CONFIRM_CLOSE_SLOT = 44;

    private static final String ACTION_RESET_TWO_FACTOR = "reset-two-factor";
    private static final String ACTION_RESET_SECURITY_QUESTION = "reset-security-question";

    private static final int UNREGISTER_ACTIONS_SIZE = 45;
    private static final int UNREGISTER_PLAYER_SLOT = 4;
    private static final int UNREGISTER_ACCOUNT_SLOT = 11;
    private static final int UNREGISTER_SECURITY_SLOT = 13;
    private static final int UNREGISTER_DANGER_SLOT = 15;
    private static final int UNREGISTER_ACTION_SLOT = 22;
    private static final int UNREGISTER_BACK_SLOT = 36;
    private static final int UNREGISTER_REFRESH_SLOT = 40;
    private static final int UNREGISTER_CLOSE_SLOT = 44;

    private static final int UNREGISTER_CONFIRM_SIZE = 45;
    private static final int UNREGISTER_CONFIRM_SUMMARY_SLOT = 4;
    private static final int UNREGISTER_CONFIRM_CANCEL_SLOT = 20;
    private static final int UNREGISTER_CONFIRM_CONTINUE_SLOT = 24;
    private static final int UNREGISTER_CONFIRM_BACK_SLOT = 36;
    private static final int UNREGISTER_CONFIRM_REFRESH_SLOT = 40;
    private static final int UNREGISTER_CONFIRM_CLOSE_SLOT = 44;

    private static final String ACTION_UNREGISTER_ACCOUNT = "unregister-account";

    private static final int LINKED_VIEW_SIZE = 45;
    private static final int LINKED_PLAYER_SLOT = 4;
    private static final int LINKED_IP_SLOT = 11;
    private static final int LINKED_SUMMARY_SLOT = 13;
    private static final int LINKED_RISK_SLOT = 15;
    private static final int LINKED_LIST_SLOT = 22;
    private static final int LINKED_BACK_SLOT = 36;
    private static final int LINKED_REFRESH_SLOT = 40;
    private static final int LINKED_CLOSE_SLOT = 44;

    private static final int LINKED_LIST_SIZE = 45;
    private static final int[] LINKED_ACCOUNT_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26
    };
    private static final int LINKED_LIST_BACK_SLOT = 36;
    private static final int LINKED_LIST_REFRESH_SLOT = 40;
    private static final int LINKED_LIST_CLOSE_SLOT = 44;

    private final AethelGuard plugin;
    private final PlayerGuiInventoryHandler inventoryHandler;
    private final AdminControlCenterGui controlCenterGui;
    private final Set<UUID> handoffs = new HashSet<>();

    public PlayerSearchGui(AethelGuard plugin, PlayerGuiInventoryHandler inventoryHandler,
                           AdminControlCenterGui controlCenterGui) {
        this.plugin = plugin;
        this.inventoryHandler = inventoryHandler;
        this.controlCenterGui = controlCenterGui;
    }

    public void open(Player player) {
        openKeyboard(player, "");
    }

    public void closeAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof SearchHolder) {
                player.closeInventory();
                inventoryHandler.restore(player);
            }
        }
        handoffs.clear();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof SearchHolder holder)) return;
        if (!holder.uuid().equals(player.getUniqueId())) return;

        event.setCancelled(true);
        if (event.getClickedInventory() == null
                || !event.getClickedInventory().equals(event.getView().getTopInventory())) {
            return;
        }

        int slot = event.getRawSlot();
        plugin.playConfiguredSound(player, "sounds.admin-control-center-click");
        switch (holder.screen()) {
            case KEYBOARD -> handleKeyboardClick(player, holder, slot);
            case RESULTS -> handleResultsClick(player, holder, slot);
            case SELECTED -> handleSelectedClick(player, holder, slot);
            case AUTH_STATUS -> handleAuthStatusClick(player, holder, slot);
            case SESSION_ACTIONS -> handleSessionActionsClick(player, holder, slot);
            case SESSION_CONFIRM -> handleSessionConfirmClick(player, holder, slot);
            case CREDENTIAL_ACTIONS -> handleCredentialActionsClick(player, holder, slot);
            case CREDENTIAL_CONFIRM -> handleCredentialConfirmClick(player, holder, slot);
            case SECURITY_ACTIONS -> handleSecurityActionsClick(player, holder, slot);
            case SECURITY_CONFIRM -> handleSecurityConfirmClick(player, holder, slot);
            case UNREGISTER_ACTIONS -> handleUnregisterActionsClick(player, holder, slot);
            case UNREGISTER_CONFIRM -> handleUnregisterConfirmClick(player, holder, slot);
            case LINKED_VIEW -> handleLinkedViewClick(player, holder, slot);
            case LINKED_LIST -> handleLinkedListClick(player, holder, slot);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof SearchHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof SearchHolder holder)) return;
        if (!holder.uuid().equals(player.getUniqueId())) return;
        if (handoffs.remove(player.getUniqueId())) return;

        inventoryHandler.restore(player);
        plugin.playConfiguredSound(player, "sounds.admin-control-center-close");
    }

    private void handleKeyboardClick(Player player, SearchHolder holder, int slot) {
        if (slot == KEYBOARD_BACK_SLOT) {
            handoff(player);
            controlCenterGui.openFromGuiHandoff(player);
            return;
        }
        if (slot == KEYBOARD_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == KEYBOARD_DELETE_SLOT) {
            String query = holder.query();
            openKeyboard(player, query.isEmpty() ? "" : query.substring(0, query.length() - 1));
            return;
        }
        if (slot == KEYBOARD_CLEAR_SLOT) {
            openKeyboard(player, "");
            return;
        }
        if (slot == KEYBOARD_SEARCH_SLOT) {
            openResultsOrWarn(player, holder.query(), 0);
            return;
        }
        if (slot == KEYBOARD_CHAT_SLOT) {
            startChatSearch(player, holder.query());
            return;
        }

        Character key = keyboardKey(slot);
        if (key != null) {
            String query = holder.query();
            int maxLength = maxInputLength();
            if (query.length() >= maxLength) {
                sendGuiMessage(player, "messages.player-search-input-max-length", true,
                        Map.of("max", String.valueOf(maxLength)));
                return;
            }
            openKeyboard(player, query + key);
            return;
        }

        int liveIndex = indexOf(LIVE_RESULT_SLOTS, slot);
        if (liveIndex >= 0) {
            List<SearchResult> results = search(holder.query());
            if (liveIndex < results.size()) {
                openSelected(player, holder.query(), 0, results.get(liveIndex));
            }
        }
    }

    private void handleResultsClick(Player player, SearchHolder holder, int slot) {
        if (slot == PAGE_BACK_SLOT) {
            openKeyboard(player, holder.query());
            return;
        }
        if (slot == PAGE_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == PAGE_REFRESH_SLOT) {
            openResultsOrWarn(player, holder.query(), holder.page());
            return;
        }
        if (slot == PAGE_PREVIOUS_SLOT) {
            if (holder.page() > 0) {
                openResultsOrWarn(player, holder.query(), holder.page() - 1);
            } else {
                sendGuiMessage(player, "messages.player-search-first-page", true);
            }
            return;
        }
        if (slot == PAGE_NEXT_SLOT) {
            List<SearchResult> results = search(holder.query());
            int maxPage = Math.max(0, (results.size() - 1) / resultsPageSize());
            if (holder.page() < maxPage) {
                openResultsOrWarn(player, holder.query(), holder.page() + 1);
            } else {
                sendGuiMessage(player, "messages.player-search-last-page", true);
            }
            return;
        }

        int resultIndex = indexOf(PAGE_RESULT_SLOTS, slot);
        if (resultIndex >= 0) {
            List<SearchResult> results = search(holder.query());
            int absoluteIndex = holder.page() * resultsPageSize() + resultIndex;
            if (absoluteIndex < results.size()) {
                openSelected(player, holder.query(), holder.page(), results.get(absoluteIndex));
            }
        }
    }

    private void handleSelectedClick(Player player, SearchHolder holder, int slot) {
        if (slot == SELECTED_BACK_SLOT) {
            openResultsOrWarn(player, holder.query(), holder.page());
            return;
        }
        if (slot == SELECTED_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == SELECTED_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSelected(player, holder.query(), holder.page(), result);
            return;
        }
        switch (slot) {
            case SELECTED_AUTH_STATUS_SLOT -> {
                SearchResult result = resolveSelected(holder);
                if (result == null) {
                    sendGuiMessage(player, "messages.player-search-selected-missing", true);
                    openKeyboard(player, holder.query());
                    return;
                }
                openAuthStatus(player, holder.query(), holder.page(), result);
            }
            case SELECTED_SESSION_SLOT -> {
                SearchResult result = resolveSelected(holder);
                if (result == null) {
                    sendGuiMessage(player, "messages.player-search-selected-missing", true);
                    openKeyboard(player, holder.query());
                    return;
                }
                openSessionActions(player, holder.query(), holder.page(), result);
            }
            case SELECTED_CREDENTIALS_SLOT -> {
                SearchResult result = resolveSelected(holder);
                if (result == null) {
                    sendGuiMessage(player, "messages.player-search-selected-missing", true);
                    openKeyboard(player, holder.query());
                    return;
                }
                openCredentialActions(player, holder.query(), holder.page(), result);
            }
            case SELECTED_SECURITY_SLOT -> {
                SearchResult result = resolveSelected(holder);
                if (result == null) {
                    sendGuiMessage(player, "messages.player-search-selected-missing", true);
                    openKeyboard(player, holder.query());
                    return;
                }
                openSecurityActions(player, holder.query(), holder.page(), result);
            }
            case SELECTED_UNREGISTER_SLOT -> {
                SearchResult result = resolveSelected(holder);
                if (result == null) {
                    sendGuiMessage(player, "messages.player-search-selected-missing", true);
                    openKeyboard(player, holder.query());
                    return;
                }
                openUnregisterActions(player, holder.query(), holder.page(), result);
            }
            case SELECTED_LINKED_SLOT -> {
                SearchResult result = resolveSelected(holder);
                if (result == null) {
                    sendGuiMessage(player, "messages.player-search-selected-missing", true);
                    openKeyboard(player, holder.query());
                    return;
                }
                openLinkedView(player, holder.query(), holder.page(), result);
            }
            case SELECTED_DIAGNOSTICS_SLOT -> comingSoon(player, "v0.2.9-runic");
            default -> { }
        }
    }

    private void handleLinkedViewClick(Player player, SearchHolder holder, int slot) {
        if (slot == LINKED_BACK_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSelected(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == LINKED_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == LINKED_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openLinkedView(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == LINKED_LIST_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openLinkedList(player, holder.query(), holder.page(), result);
        }
    }

    private void handleLinkedListClick(Player player, SearchHolder holder, int slot) {
        if (slot == LINKED_LIST_BACK_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openLinkedView(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == LINKED_LIST_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == LINKED_LIST_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openLinkedList(player, holder.query(), holder.page(), result);
            return;
        }

        int accountIndex = indexOf(LINKED_ACCOUNT_SLOTS, slot);
        if (accountIndex < 0) return;

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }
        AccountStatus status = plugin.getAccountStatus(result.name());
        List<AethelGuard.AccountIpEntry> accounts = linkedAccounts(status.lastIp());
        if (accountIndex >= accounts.size()) return;

        SearchResult linkedResult = linkedResult(accounts.get(accountIndex));
        openSelected(player, linkedResult.name(), 0, linkedResult);
    }

    private void handleSecurityActionsClick(Player player, SearchHolder holder, int slot) {
        if (slot == SECURITY_BACK_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSelected(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == SECURITY_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == SECURITY_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSecurityActions(player, holder.query(), holder.page(), result);
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            sendGuiMessage(player, "messages.player-search-security-account-missing", true,
                    Map.of("player", result.name()));
            return;
        }
        if (slot == SECURITY_RESET_TWO_FACTOR_SLOT) {
            if (!status.twoFactorEnabled()) {
                sendGuiMessage(player, "messages.player-search-security-two-factor-not-set", true,
                        Map.of("player", status.username()));
                openSecurityActions(player, holder.query(), holder.page(), result);
                return;
            }
            openSecurityConfirm(player, holder.query(), holder.page(), result, ACTION_RESET_TWO_FACTOR);
            return;
        }
        if (slot == SECURITY_RESET_QUESTION_SLOT) {
            if (!status.securityQuestionSet()) {
                sendGuiMessage(player, "messages.player-search-security-question-not-set", true,
                        Map.of("player", status.username()));
                openSecurityActions(player, holder.query(), holder.page(), result);
                return;
            }
            openSecurityConfirm(player, holder.query(), holder.page(), result, ACTION_RESET_SECURITY_QUESTION);
        }
    }

    private void handleSecurityConfirmClick(Player player, SearchHolder holder, int slot) {
        if (slot == SECURITY_CONFIRM_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }

        if (slot == SECURITY_CONFIRM_BACK_SLOT || slot == SECURITY_CONFIRM_CANCEL_SLOT) {
            openSecurityActions(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == SECURITY_CONFIRM_REFRESH_SLOT) {
            openSecurityConfirm(player, holder.query(), holder.page(), result, holder.action());
            return;
        }
        if (slot == SECURITY_CONFIRM_ACCEPT_SLOT) {
            executeSecurityAction(player, holder, result);
        }
    }

    private void handleCredentialActionsClick(Player player, SearchHolder holder, int slot) {
        if (slot == CREDENTIAL_BACK_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSelected(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == CREDENTIAL_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == CREDENTIAL_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openCredentialActions(player, holder.query(), holder.page(), result);
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            sendGuiMessage(player, "messages.player-search-credential-account-missing", true,
                    Map.of("player", result.name()));
            return;
        }

        if (slot == CREDENTIAL_PASSWORD_ACTION_SLOT) {
            startCredentialInput(player, holder, result, ACTION_CHANGE_PASSWORD);
            return;
        }
        if (slot == CREDENTIAL_SET_PIN_SLOT) {
            startCredentialInput(player, holder, result, ACTION_SET_PIN);
            return;
        }
        if (slot == CREDENTIAL_RESET_PIN_SLOT) {
            if (!status.pinSet()) {
                sendGuiMessage(player, "messages.player-search-credential-pin-not-set", true,
                        Map.of("player", status.username()));
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (status.authMode().equalsIgnoreCase("PIN") && !status.passwordUsable()) {
                sendGuiMessage(player, "messages.player-search-credential-reset-pin-password-missing", true,
                        Map.of("player", status.username()));
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            openCredentialConfirm(player, holder.query(), holder.page(), result, ACTION_RESET_PIN, "");
        }
    }

    private void handleCredentialConfirmClick(Player player, SearchHolder holder, int slot) {
        if (slot == CREDENTIAL_CONFIRM_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }

        if (slot == CREDENTIAL_CONFIRM_BACK_SLOT || slot == CREDENTIAL_CONFIRM_CANCEL_SLOT) {
            openCredentialActions(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == CREDENTIAL_CONFIRM_REFRESH_SLOT) {
            openCredentialConfirm(player, holder.query(), holder.page(), result, holder.action(), holder.pendingValue());
            return;
        }
        if (slot == CREDENTIAL_CONFIRM_ACCEPT_SLOT) {
            executeCredentialAction(player, holder, result);
        }
    }

    private void handleUnregisterActionsClick(Player player, SearchHolder holder, int slot) {
        if (slot == UNREGISTER_BACK_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSelected(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == UNREGISTER_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == UNREGISTER_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openUnregisterActions(player, holder.query(), holder.page(), result);
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            sendGuiMessage(player, "messages.player-search-unregister-account-missing", true,
                    Map.of("player", result.name()));
            return;
        }
        if (slot == UNREGISTER_ACTION_SLOT) {
            openUnregisterConfirm(player, holder.query(), holder.page(), result);
        }
    }

    private void handleUnregisterConfirmClick(Player player, SearchHolder holder, int slot) {
        if (slot == UNREGISTER_CONFIRM_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }

        if (slot == UNREGISTER_CONFIRM_BACK_SLOT || slot == UNREGISTER_CONFIRM_CANCEL_SLOT) {
            openUnregisterActions(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == UNREGISTER_CONFIRM_REFRESH_SLOT) {
            openUnregisterConfirm(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == UNREGISTER_CONFIRM_CONTINUE_SLOT) {
            startUnregisterNameInput(player, holder, result);
        }
    }

    private void handleSessionActionsClick(Player player, SearchHolder holder, int slot) {
        if (slot == SESSION_ACTION_BACK_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSelected(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == SESSION_ACTION_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == SESSION_ACTION_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSessionActions(player, holder.query(), holder.page(), result);
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (slot == SESSION_ACTION_CLEAR_SLOT) {
            UUID targetUuid = targetUuid(result, status);
            if (targetUuid == null) {
                sendGuiMessage(player, "messages.player-search-session-no-uuid", true);
                return;
            }
            if (!plugin.hasActiveAuthSession(targetUuid)) {
                sendGuiMessage(player, "messages.player-search-session-no-active", true,
                        Map.of("player", result.name()));
                openSessionActions(player, holder.query(), holder.page(), result);
                return;
            }
            openSessionConfirm(player, holder.query(), holder.page(), result, ACTION_CLEAR_SESSION);
            return;
        }
        if (slot == SESSION_ACTION_FORCE_SLOT) {
            Player target = onlineTarget(result, status);
            if (target == null) {
                sendGuiMessage(player, "messages.player-search-session-force-offline", true,
                        Map.of("player", result.name()));
                openSessionActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (!plugin.isAuthenticated(target)) {
                sendGuiMessage(player, "messages.player-search-session-force-not-authenticated", true,
                        Map.of("player", target.getName()));
                openSessionActions(player, holder.query(), holder.page(), result);
                return;
            }
            openSessionConfirm(player, holder.query(), holder.page(), result, ACTION_FORCE_UNLOGIN);
        }
    }

    private void handleSessionConfirmClick(Player player, SearchHolder holder, int slot) {
        if (slot == SESSION_CONFIRM_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }

        SearchResult result = resolveSelected(holder);
        if (result == null) {
            sendGuiMessage(player, "messages.player-search-selected-missing", true);
            openKeyboard(player, holder.query());
            return;
        }

        if (slot == SESSION_CONFIRM_BACK_SLOT || slot == SESSION_CONFIRM_CANCEL_SLOT) {
            openSessionActions(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == SESSION_CONFIRM_REFRESH_SLOT) {
            openSessionConfirm(player, holder.query(), holder.page(), result, holder.action());
            return;
        }
        if (slot == SESSION_CONFIRM_ACCEPT_SLOT) {
            executeSessionAction(player, holder, result);
        }
    }

    private void handleAuthStatusClick(Player player, SearchHolder holder, int slot) {
        if (slot == AUTH_STATUS_BACK_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openSelected(player, holder.query(), holder.page(), result);
            return;
        }
        if (slot == AUTH_STATUS_CLOSE_SLOT) {
            player.closeInventory();
            return;
        }
        if (slot == AUTH_STATUS_REFRESH_SLOT) {
            SearchResult result = resolveSelected(holder);
            if (result == null) {
                sendGuiMessage(player, "messages.player-search-selected-missing", true);
                openKeyboard(player, holder.query());
                return;
            }
            openAuthStatus(player, holder.query(), holder.page(), result);
        }
    }

    private void openKeyboard(Player player, String query) {
        if (!canOpen(player)) return;
        String safeQuery = normalizeQuery(query);
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.KEYBOARD, safeQuery, 0, null, null, null),
                KEYBOARD_SIZE,
                message("messages.player-search-keyboard-title")
        );
        renderKeyboard(inventory, safeQuery);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openSecurityActions(Player player, String query, int page, SearchResult result) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.SECURITY_ACTIONS, normalizeQuery(query), page,
                        result.key(), null, null),
                SECURITY_ACTIONS_SIZE,
                message("messages.player-search-security-title")
        );
        renderSecurityActions(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openSecurityConfirm(Player player, String query, int page, SearchResult result, String action) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.SECURITY_CONFIRM, normalizeQuery(query), page,
                        result.key(), action, null),
                SECURITY_CONFIRM_SIZE,
                message("messages.player-search-security-confirm-title")
        );
        renderSecurityConfirm(inventory, result, action);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openUnregisterActions(Player player, String query, int page, SearchResult result) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.UNREGISTER_ACTIONS, normalizeQuery(query), page,
                        result.key(), null, null),
                UNREGISTER_ACTIONS_SIZE,
                message("messages.player-search-unregister-title")
        );
        renderUnregisterActions(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openUnregisterConfirm(Player player, String query, int page, SearchResult result) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.UNREGISTER_CONFIRM, normalizeQuery(query), page,
                        result.key(), ACTION_UNREGISTER_ACCOUNT, null),
                UNREGISTER_CONFIRM_SIZE,
                message("messages.player-search-unregister-confirm-title")
        );
        renderUnregisterConfirm(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openLinkedView(Player player, String query, int page, SearchResult result) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.LINKED_VIEW, normalizeQuery(query), page,
                        result.key(), null, null),
                LINKED_VIEW_SIZE,
                message("messages.player-search-linked-title")
        );
        renderLinkedView(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openLinkedList(Player player, String query, int page, SearchResult result) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.LINKED_LIST, normalizeQuery(query), page,
                        result.key(), null, null),
                LINKED_LIST_SIZE,
                message("messages.player-search-linked-list-title")
        );
        renderLinkedList(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openResultsOrWarn(Player player, String query, int page) {
        String safeQuery = normalizeQuery(query);
        int minimum = minLiveCharacters();
        if (safeQuery.length() < minimum) {
            sendGuiMessage(player, "messages.player-search-min-characters", true,
                    Map.of("min", String.valueOf(minimum)));
            return;
        }
        List<SearchResult> results = search(safeQuery);
        if (results.isEmpty()) {
            sendGuiMessage(player, "messages.player-search-no-results", true,
                    Map.of("query", safeQuery));
            return;
        }

        int maxPage = Math.max(0, (results.size() - 1) / resultsPageSize());
        int safePage = Math.max(0, Math.min(page, maxPage));
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.RESULTS, safeQuery, safePage, null, null, null),
                PAGE_SIZE,
                message("messages.player-search-results-title")
        );
        renderResults(inventory, safeQuery, safePage, results);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openSelected(Player player, String query, int page, SearchResult result) {
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.SELECTED, normalizeQuery(query), page, result.key(), null, null),
                SELECTED_SIZE,
                message("messages.player-search-selected-title")
        );
        renderSelected(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openAuthStatus(Player player, String query, int page, SearchResult result) {
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.AUTH_STATUS, normalizeQuery(query), page, result.key(), null, null),
                AUTH_STATUS_SIZE,
                message("messages.player-search-auth-status-title")
        );
        renderAuthStatus(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openSessionActions(Player player, String query, int page, SearchResult result) {
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.SESSION_ACTIONS, normalizeQuery(query), page, result.key(), null, null),
                SESSION_ACTIONS_SIZE,
                message("messages.player-search-session-title")
        );
        renderSessionActions(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openSessionConfirm(Player player, String query, int page, SearchResult result, String action) {
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.SESSION_CONFIRM, normalizeQuery(query), page, result.key(), action, null),
                SESSION_CONFIRM_SIZE,
                message("messages.player-search-session-confirm-title")
        );
        renderSessionConfirm(inventory, result, action);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openCredentialActions(Player player, String query, int page, SearchResult result) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.CREDENTIAL_ACTIONS, normalizeQuery(query), page, result.key(), null, null),
                CREDENTIAL_ACTIONS_SIZE,
                message("messages.player-search-credential-title")
        );
        renderCredentialActions(inventory, result);
        handoff(player);
        player.openInventory(inventory);
    }

    private void openCredentialConfirm(Player player, String query, int page, SearchResult result,
                                       String action, String pendingValue) {
        if (!canOpen(player)) return;
        Inventory inventory = Bukkit.createInventory(
                new SearchHolder(player.getUniqueId(), Screen.CREDENTIAL_CONFIRM, normalizeQuery(query), page,
                        result.key(), action, pendingValue),
                CREDENTIAL_CONFIRM_SIZE,
                message("messages.player-search-credential-confirm-title")
        );
        renderCredentialConfirm(inventory, result, action, pendingValue);
        handoff(player);
        player.openInventory(inventory);
    }

    private void renderKeyboard(Inventory inventory, String query) {
        fill(inventory);
        ItemStack info = item(
                material("player-search.items.info-material", Material.WRITABLE_BOOK),
                "messages.player-search-keyboard-info-name",
                List.of(
                        line("messages.player-search-keyboard-query", Map.of("query", query.isBlank() ? "-" : query)),
                        line("messages.player-search-keyboard-minimum", Map.of("min", String.valueOf(minLiveCharacters()))),
                        line("messages.player-search-keyboard-live-hint", Map.of())
                )
        );
        inventory.setItem(3, info);
        inventory.setItem(4, info);
        inventory.setItem(5, info);

        char[] keys = "ABCDEFGHIJKLMNOPQRSTUVWXYZ_".toCharArray();
        for (int i = 0; i < keys.length; i++) {
            int slot = 9 + i;
            inventory.setItem(slot, keyboardKeyItem(keys[i]));
        }

        if (query.length() >= minLiveCharacters()) {
            List<SearchResult> results = search(query);
            int limit = Math.min(Math.min(liveResultLimit(), LIVE_RESULT_SLOTS.length), results.size());
            for (int i = 0; i < limit; i++) {
                inventory.setItem(LIVE_RESULT_SLOTS[i], resultItem(results.get(i)));
            }
            if (results.isEmpty()) {
                inventory.setItem(40, item(
                        material("player-search.items.no-results-material", Material.BARRIER),
                        "messages.player-search-no-live-results-name",
                        List.of(line("messages.player-search-no-live-results-lore", Map.of("query", query)))
                ));
            }
        } else {
            inventory.setItem(40, item(
                    material("player-search.items.waiting-material", Material.GRAY_DYE),
                    "messages.player-search-waiting-name",
                    List.of(line("messages.player-search-waiting-lore", Map.of("min", String.valueOf(minLiveCharacters()))))
            ));
        }

        inventory.setItem(KEYBOARD_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(KEYBOARD_DELETE_SLOT, controlItem("delete-material", Material.REDSTONE_TORCH,
                "messages.player-search-delete-name", "messages.player-search-delete-lore"));
        inventory.setItem(KEYBOARD_CLEAR_SLOT, controlItem("clear-material", Material.RED_DYE,
                "messages.player-search-clear-name", "messages.player-search-clear-lore"));
        inventory.setItem(KEYBOARD_SEARCH_SLOT, controlItem("search-material", Material.COMPASS,
                "messages.player-search-search-name", "messages.player-search-search-lore"));
        inventory.setItem(KEYBOARD_CHAT_SLOT, controlItem("chat-search-material", Material.OAK_SIGN,
                "messages.player-search-chat-name", "messages.player-search-chat-lore"));
        inventory.setItem(KEYBOARD_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderResults(Inventory inventory, String query, int page, List<SearchResult> results) {
        fill(inventory);
        int pageSize = resultsPageSize();
        int start = page * pageSize;
        int end = Math.min(results.size(), start + pageSize);
        for (int i = start; i < end; i++) {
            inventory.setItem(PAGE_RESULT_SLOTS[i - start], resultItem(results.get(i)));
        }
        inventory.setItem(PAGE_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(PAGE_PREVIOUS_SLOT, controlItem("previous-material", Material.ARROW,
                "messages.player-search-previous-name", "messages.player-search-previous-lore"));
        inventory.setItem(PAGE_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(PAGE_NEXT_SLOT, controlItem("next-material", Material.SPECTRAL_ARROW,
                "messages.player-search-next-name", "messages.player-search-next-lore"));
        inventory.setItem(PAGE_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderSelected(Inventory inventory, SearchResult result) {
        fill(inventory);
        inventory.setItem(SELECTED_PLAYER_SLOT, selectedPlayerItem(result));
        inventory.setItem(SELECTED_AUTH_STATUS_SLOT, item(
                material("player-search.items.auth-status-material", Material.SHIELD),
                "messages.player-search-selected-auth-name",
                List.of(line("messages.player-search-selected-auth-lore", Map.of()))
        ));
        inventory.setItem(SELECTED_SESSION_SLOT, item(
                material("player-search.items.session-material", Material.CLOCK),
                "messages.player-search-selected-session-name",
                List.of(line("messages.player-search-selected-session-lore", Map.of()))
        ));
        inventory.setItem(SELECTED_CREDENTIALS_SLOT, item(
                material("player-search.items.credentials-material", Material.NAME_TAG),
                "messages.player-search-selected-credentials-name",
                List.of(line("messages.player-search-selected-credentials-lore", Map.of()))
        ));
        inventory.setItem(SELECTED_SECURITY_SLOT, item(
                material("player-search.items.security-material", Material.ENDER_EYE),
                "messages.player-search-selected-security-name",
                List.of(line("messages.player-search-selected-security-lore", Map.of()))
        ));
        inventory.setItem(SELECTED_UNREGISTER_SLOT, item(
                material("player-search.items.unregister-material", Material.REDSTONE),
                "messages.player-search-selected-unregister-name",
                List.of(line("messages.player-search-selected-unregister-lore", Map.of()))
        ));
        inventory.setItem(SELECTED_LINKED_SLOT, item(
                material("player-search.items.linked-material", Material.RECOVERY_COMPASS),
                "messages.player-search-selected-linked-name",
                List.of(line("messages.player-search-selected-linked-lore", Map.of()))
        ));
        inventory.setItem(SELECTED_DIAGNOSTICS_SLOT, featureItem("diagnostics-material", Material.COMPARATOR,
                "messages.player-search-selected-diagnostics-name", "messages.player-search-selected-diagnostics-lore", "v0.2.9-runic"));
        inventory.setItem(SELECTED_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(SELECTED_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(SELECTED_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderAuthStatus(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        inventory.setItem(AUTH_STATUS_PLAYER_SLOT, authOverviewItem(result, status));
        inventory.setItem(AUTH_STATUS_LOGIN_SLOT, authStatusItem("auth-login-material", Material.LIME_DYE,
                "messages.player-search-auth-login-name", Map.of(
                        "registered", state(status.found()),
                        "online", state(result.online()),
                        "authenticated", state(status.authenticated()),
                        "waiting_auth", state(status.waitingAuth()),
                        "temporary_lockout", state(status.temporaryLockout()),
                        "lockout_remaining", status.temporaryLockoutRemaining()
                ), List.of(
                        "messages.player-search-auth-login-registered",
                        "messages.player-search-auth-login-online",
                        "messages.player-search-auth-login-authenticated",
                        "messages.player-search-auth-login-waiting",
                        "messages.player-search-auth-login-lockout",
                        "messages.player-search-auth-login-lockout-remaining"
                )));
        inventory.setItem(AUTH_STATUS_PASSWORD_SLOT, authStatusItem("auth-password-material", Material.NAME_TAG,
                "messages.player-search-auth-password-name", Map.of(
                        "auth_mode", status.authMode(),
                        "password_usable", state(status.passwordUsable())
                ), List.of(
                        "messages.player-search-auth-password-mode",
                        "messages.player-search-auth-password-usable"
                )));
        inventory.setItem(AUTH_STATUS_PIN_SLOT, authStatusItem("auth-pin-material", Material.TRIPWIRE_HOOK,
                "messages.player-search-auth-pin-name", Map.of(
                        "pin_set", state(status.pinSet()),
                        "pin_attempts", String.valueOf(status.currentPinAttempts())
                ), List.of(
                        "messages.player-search-auth-pin-set",
                        "messages.player-search-auth-pin-attempts"
                )));
        inventory.setItem(AUTH_STATUS_TWO_FACTOR_SLOT, authStatusItem("auth-two-factor-material", Material.ENDER_EYE,
                "messages.player-search-auth-two-factor-name", Map.of(
                        "system_status", state(plugin.getConfig().getBoolean("auth-settings.two-factor.enabled", true)),
                        "account_status", state(status.twoFactorEnabled())
                ), List.of(
                        "messages.player-search-auth-two-factor-system",
                        "messages.player-search-auth-two-factor-account"
                )));
        inventory.setItem(AUTH_STATUS_RECOVERY_SLOT, authStatusItem("auth-recovery-material", Material.TOTEM_OF_UNDYING,
                "messages.player-search-auth-recovery-name", Map.of(
                        "method", status.recoveryMethod(),
                        "security_question", state(status.securityQuestionSet()),
                        "backup_codes", String.valueOf(status.backupCodeCount())
                ), List.of(
                        "messages.player-search-auth-recovery-method",
                        "messages.player-search-auth-recovery-question",
                        "messages.player-search-auth-recovery-backup"
                )));
        inventory.setItem(AUTH_STATUS_SESSION_SLOT, authStatusItem("auth-session-material", Material.CLOCK,
                "messages.player-search-auth-session-name", Map.of(
                        "system_status", state(plugin.getConfig().getBoolean("auth-settings.sessions.enabled", true)),
                        "active_session", state(status.activeSession()),
                        "auto_login", state(status.autoLoginEnabled()),
                        "remaining", status.uuid() == null ? "-" : plugin.getAuthSessionRemaining(status.uuid())
                ), List.of(
                        "messages.player-search-auth-session-system",
                        "messages.player-search-auth-session-active",
                        "messages.player-search-auth-session-auto-login",
                        "messages.player-search-auth-session-remaining"
                )));
        inventory.setItem(AUTH_STATUS_ACTIVITY_SLOT, authStatusItem("auth-activity-material", Material.COMPARATOR,
                "messages.player-search-auth-activity-name", Map.of(
                        "created_at", status.createdAt(),
                        "last_login", status.lastLogin(),
                        "last_wrong_attempt", status.lastWrongAttempt(),
                        "last_ip", status.lastIp(),
                        "last_world", status.lastWorld(),
                        "last_location", status.lastLocation(),
                        "login_count", String.valueOf(status.loginCount()),
                        "wrong_attempts", String.valueOf(status.totalWrongAttempts()),
                        "current_password_attempts", String.valueOf(status.currentWrongAttempts())
                ), List.of(
                        "messages.player-search-auth-activity-created",
                        "messages.player-search-auth-activity-last-login",
                        "messages.player-search-auth-activity-last-wrong",
                        "messages.player-search-auth-activity-last-ip",
                        "messages.player-search-auth-activity-location",
                        "messages.player-search-auth-activity-login-count",
                        "messages.player-search-auth-activity-wrong-count",
                        "messages.player-search-auth-activity-current-password"
                )));
        inventory.setItem(AUTH_STATUS_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(AUTH_STATUS_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(AUTH_STATUS_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderSessionActions(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        UUID targetUuid = targetUuid(result, status);
        Map<UUID, String[]> sessions = plugin.getAuthSessionSummaries();
        String[] session = targetUuid == null ? null : sessions.get(targetUuid);
        boolean activeSession = session != null;
        Player target = onlineTarget(result, status);
        boolean online = target != null || result.online();
        boolean authenticated = target != null && plugin.isAuthenticated(target);

        inventory.setItem(SESSION_ACTION_PLAYER_SLOT, selectedPlayerItem(result));
        inventory.setItem(SESSION_ACTION_SYSTEM_SLOT, authStatusItem("session-system-material", Material.CLOCK,
                "messages.player-search-session-system-name", Map.of(
                        "system_status", state(plugin.getConfig().getBoolean("auth-settings.sessions.enabled", true)),
                        "duration", String.valueOf(plugin.getConfig().getLong("auth-settings.sessions.duration-minutes", 10L)),
                        "match_ip", state(plugin.getConfig().getBoolean("auth-settings.sessions.match-ip", true)),
                        "active_count", String.valueOf(sessions.size())
                ), List.of(
                        "messages.player-search-session-system-enabled",
                        "messages.player-search-session-system-duration",
                        "messages.player-search-session-system-match-ip",
                        "messages.player-search-session-system-active-count"
                )));
        inventory.setItem(SESSION_ACTION_ACTIVE_SLOT, authStatusItem(
                activeSession ? "session-active-material" : "session-inactive-material",
                activeSession ? Material.ENDER_EYE : Material.ENDER_PEARL,
                "messages.player-search-session-active-name", Map.of(
                        "active_session", state(activeSession),
                        "remaining", targetUuid == null ? "-" : plugin.getAuthSessionRemaining(targetUuid),
                        "ip", session == null ? "-" : session[0],
                        "expires", session == null ? "-" : session[1]
                ), List.of(
                        "messages.player-search-session-active-status",
                        "messages.player-search-session-active-remaining",
                        "messages.player-search-session-active-ip",
                        "messages.player-search-session-active-expires"
                )));
        inventory.setItem(SESSION_ACTION_TARGET_SLOT, authStatusItem("session-target-material", Material.PLAYER_HEAD,
                "messages.player-search-session-target-name", Map.of(
                        "online", state(online),
                        "authenticated", state(authenticated),
                        "waiting_auth", state(status.waitingAuth()),
                        "auto_login", state(status.autoLoginEnabled()),
                        "registered", state(status.found())
                ), List.of(
                        "messages.player-search-session-target-online",
                        "messages.player-search-session-target-authenticated",
                        "messages.player-search-session-target-waiting",
                        "messages.player-search-session-target-auto-login",
                        "messages.player-search-session-target-registered"
                )));
        inventory.setItem(SESSION_ACTION_CLEAR_SLOT, authStatusItem("session-clear-material", Material.REDSTONE,
                "messages.player-search-session-clear-name", Map.of(
                        "active_session", state(activeSession)
                ), List.of(
                        "messages.player-search-session-clear-status",
                        "messages.player-search-session-clear-lore",
                        "messages.player-search-session-confirm-required"
                )));
        inventory.setItem(SESSION_ACTION_INFO_SLOT, authStatusItem("session-info-material", Material.BOOK,
                "messages.player-search-session-info-name", Map.of(), List.of(
                        "messages.player-search-session-info-clear",
                        "messages.player-search-session-info-force",
                        "messages.player-search-session-info-safe"
                )));
        inventory.setItem(SESSION_ACTION_FORCE_SLOT, authStatusItem("session-unlogin-material", Material.CRIMSON_DOOR,
                "messages.player-search-session-force-name", Map.of(
                        "online", state(target != null),
                        "authenticated", state(authenticated)
                ), List.of(
                        "messages.player-search-session-force-online",
                        "messages.player-search-session-force-authenticated",
                        "messages.player-search-session-force-lore",
                        "messages.player-search-session-confirm-required"
                )));
        inventory.setItem(SESSION_ACTION_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(SESSION_ACTION_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(SESSION_ACTION_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderSessionConfirm(Inventory inventory, SearchResult result, String action) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        UUID targetUuid = targetUuid(result, status);
        boolean clearSession = ACTION_CLEAR_SESSION.equals(action);
        String actionLabel = plugin.getFormattedMessageString(
                clearSession ? "messages.player-search-session-clear-name" : "messages.player-search-session-force-name",
                false
        );

        inventory.setItem(SESSION_CONFIRM_SUMMARY_SLOT, authStatusItem("session-info-material", Material.BOOK,
                "messages.player-search-session-confirm-summary-name", Map.of(
                        "player", result.name(),
                        "uuid", targetUuid == null ? "-" : targetUuid.toString(),
                        "action", actionLabel
                ), List.of(
                        "messages.player-search-session-confirm-target",
                        "messages.player-search-session-confirm-uuid",
                        "messages.player-search-session-confirm-action",
                        clearSession
                                ? "messages.player-search-session-confirm-clear-warning"
                                : "messages.player-search-session-confirm-force-warning"
                )));
        inventory.setItem(SESSION_CONFIRM_CANCEL_SLOT, controlItem("session-cancel-material", Material.RED_DYE,
                "messages.player-search-session-cancel-name", "messages.player-search-session-cancel-lore"));
        inventory.setItem(SESSION_CONFIRM_ACCEPT_SLOT, controlItem("session-confirm-material", Material.LIME_DYE,
                "messages.player-search-session-confirm-name", "messages.player-search-session-confirm-lore"));
        inventory.setItem(SESSION_CONFIRM_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(SESSION_CONFIRM_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(SESSION_CONFIRM_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderCredentialActions(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        boolean found = status.found() && status.uuid() != null;

        inventory.setItem(CREDENTIAL_PLAYER_SLOT, selectedPlayerItem(result));
        inventory.setItem(CREDENTIAL_PASSWORD_STATUS_SLOT, authStatusItem("credential-password-material", Material.NAME_TAG,
                "messages.player-search-credential-password-name", Map.of(
                        "registered", state(found),
                        "password_usable", state(status.passwordUsable()),
                        "current_attempts", String.valueOf(status.currentWrongAttempts())
                ), List.of(
                        "messages.player-search-credential-password-registered",
                        "messages.player-search-credential-password-usable",
                        "messages.player-search-credential-password-current-attempts"
                )));
        inventory.setItem(CREDENTIAL_PIN_STATUS_SLOT, authStatusItem("credential-pin-material", Material.TRIPWIRE_HOOK,
                "messages.player-search-credential-pin-name", Map.of(
                        "pin_system", state(plugin.isPinEnabled()),
                        "pin_set", state(status.pinSet()),
                        "pin_attempts", String.valueOf(status.currentPinAttempts())
                ), List.of(
                        "messages.player-search-credential-pin-system",
                        "messages.player-search-credential-pin-set",
                        "messages.player-search-credential-pin-attempts"
                )));
        inventory.setItem(CREDENTIAL_AUTH_MODE_SLOT, authStatusItem("credential-auth-mode-material", Material.COMPARATOR,
                "messages.player-search-credential-auth-mode-name", Map.of(
                        "auth_mode", status.authMode(),
                        "password_usable", state(status.passwordUsable()),
                        "pin_set", state(status.pinSet())
                ), List.of(
                        "messages.player-search-credential-auth-mode-current",
                        "messages.player-search-credential-auth-mode-password",
                        "messages.player-search-credential-auth-mode-pin"
                )));
        inventory.setItem(CREDENTIAL_PASSWORD_ACTION_SLOT, authStatusItem("credential-change-password-material", Material.WRITABLE_BOOK,
                status.passwordUsable()
                        ? "messages.player-search-credential-change-password-name"
                        : "messages.player-search-credential-create-password-name",
                Map.of("registered", state(found)), List.of(
                        "messages.player-search-credential-password-action-registered",
                        "messages.player-search-credential-password-action-lore",
                        "messages.player-search-credential-input-required"
                )));
        inventory.setItem(CREDENTIAL_SET_PIN_SLOT, authStatusItem("credential-set-pin-material", Material.REDSTONE_TORCH,
                "messages.player-search-credential-set-pin-name", Map.of(
                        "pin_system", state(plugin.isPinEnabled())
                ), List.of(
                        "messages.player-search-credential-set-pin-system",
                        "messages.player-search-credential-set-pin-lore",
                        "messages.player-search-credential-input-required"
                )));
        inventory.setItem(CREDENTIAL_INFO_SLOT, authStatusItem("credential-info-material", Material.BOOK,
                "messages.player-search-credential-info-name", Map.of(), List.of(
                        "messages.player-search-credential-info-password",
                        "messages.player-search-credential-info-pin",
                        "messages.player-search-credential-info-safe"
                )));
        inventory.setItem(CREDENTIAL_RESET_PIN_SLOT, authStatusItem("credential-reset-pin-material", Material.REDSTONE,
                "messages.player-search-credential-reset-pin-name", Map.of(
                        "pin_set", state(status.pinSet()),
                        "safe", state(!status.authMode().equalsIgnoreCase("PIN") || status.passwordUsable())
                ), List.of(
                        "messages.player-search-credential-reset-pin-status",
                        "messages.player-search-credential-reset-pin-safe",
                        "messages.player-search-credential-confirm-required"
                )));
        inventory.setItem(CREDENTIAL_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(CREDENTIAL_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(CREDENTIAL_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderCredentialConfirm(Inventory inventory, SearchResult result, String action, String pendingValue) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        UUID targetUuid = targetUuid(result, status);
        String actionLabel = credentialActionLabel(action, status);

        inventory.setItem(CREDENTIAL_CONFIRM_SUMMARY_SLOT, authStatusItem("credential-info-material", Material.BOOK,
                "messages.player-search-credential-confirm-summary-name", Map.of(
                        "player", result.name(),
                        "uuid", targetUuid == null ? "-" : targetUuid.toString(),
                        "action", actionLabel
                ), List.of(
                        "messages.player-search-credential-confirm-target",
                        "messages.player-search-credential-confirm-uuid",
                        "messages.player-search-credential-confirm-action",
                        ACTION_RESET_PIN.equals(action)
                                ? "messages.player-search-credential-confirm-reset-pin-warning"
                                : "messages.player-search-credential-confirm-secret-hidden"
                )));
        inventory.setItem(CREDENTIAL_CONFIRM_CANCEL_SLOT, controlItem("credential-cancel-material", Material.RED_DYE,
                "messages.player-search-credential-cancel-name", "messages.player-search-credential-cancel-lore"));
        inventory.setItem(CREDENTIAL_CONFIRM_ACCEPT_SLOT, controlItem("credential-confirm-material", Material.LIME_DYE,
                "messages.player-search-credential-confirm-name", "messages.player-search-credential-confirm-lore"));
        inventory.setItem(CREDENTIAL_CONFIRM_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(CREDENTIAL_CONFIRM_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(CREDENTIAL_CONFIRM_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderSecurityActions(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        boolean found = status.found() && status.uuid() != null;

        inventory.setItem(SECURITY_PLAYER_SLOT, selectedPlayerItem(result));
        inventory.setItem(SECURITY_TWO_FACTOR_STATUS_SLOT, authStatusItem("security-two-factor-material", Material.ENDER_EYE,
                "messages.player-search-security-two-factor-name", Map.of(
                        "registered", state(found),
                        "system_status", state(plugin.getConfig().getBoolean("auth-settings.two-factor.enabled", true)),
                        "account_status", state(status.twoFactorEnabled())
                ), List.of(
                        "messages.player-search-security-two-factor-registered",
                        "messages.player-search-security-two-factor-system",
                        "messages.player-search-security-two-factor-account"
                )));
        inventory.setItem(SECURITY_RECOVERY_STATUS_SLOT, authStatusItem("security-recovery-material", Material.TOTEM_OF_UNDYING,
                "messages.player-search-security-recovery-name", Map.of(
                        "system_status", state(plugin.getConfig().getBoolean("recovery.enabled", true)),
                        "method", status.recoveryMethod(),
                        "backup_codes", String.valueOf(status.backupCodeCount())
                ), List.of(
                        "messages.player-search-security-recovery-system",
                        "messages.player-search-security-recovery-method",
                        "messages.player-search-security-recovery-backup"
                )));
        inventory.setItem(SECURITY_QUESTION_STATUS_SLOT, authStatusItem("security-question-material", Material.WRITABLE_BOOK,
                "messages.player-search-security-question-name", Map.of(
                        "system_status", state(plugin.getConfig().getBoolean("recovery.security-questions.enabled", true)),
                        "question_set", state(status.securityQuestionSet()),
                        "required", state(plugin.getConfig().getBoolean("recovery.security-questions.require-after-register", true))
                ), List.of(
                        "messages.player-search-security-question-system",
                        "messages.player-search-security-question-status",
                        "messages.player-search-security-question-required"
                )));
        inventory.setItem(SECURITY_RESET_TWO_FACTOR_SLOT, authStatusItem("security-reset-two-factor-material", Material.REDSTONE,
                "messages.player-search-security-reset-two-factor-name", Map.of(
                        "account_status", state(status.twoFactorEnabled())
                ), List.of(
                        "messages.player-search-security-reset-two-factor-status",
                        "messages.player-search-security-reset-two-factor-lore",
                        "messages.player-search-security-confirm-required"
                )));
        inventory.setItem(SECURITY_RESET_QUESTION_SLOT, authStatusItem("security-reset-question-material", Material.RED_DYE,
                "messages.player-search-security-reset-question-name", Map.of(
                        "question_set", state(status.securityQuestionSet())
                ), List.of(
                        "messages.player-search-security-reset-question-status",
                        "messages.player-search-security-reset-question-lore",
                        "messages.player-search-security-confirm-required"
                )));
        inventory.setItem(SECURITY_INFO_SLOT, authStatusItem("security-info-material", Material.BOOK,
                "messages.player-search-security-info-name", Map.of(), List.of(
                        "messages.player-search-security-info-two-factor",
                        "messages.player-search-security-info-question",
                        "messages.player-search-security-info-safe"
                )));
        inventory.setItem(SECURITY_BACKUP_CODES_SLOT, authStatusItem("security-backup-codes-material", Material.PAPER,
                "messages.player-search-security-backup-codes-name", Map.of(
                        "backup_codes", String.valueOf(status.backupCodeCount())
                ), List.of(
                        "messages.player-search-security-backup-codes-count",
                        "messages.player-search-security-backup-codes-future"
                )));
        inventory.setItem(SECURITY_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(SECURITY_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(SECURITY_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderSecurityConfirm(Inventory inventory, SearchResult result, String action) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        UUID targetUuid = targetUuid(result, status);
        boolean twoFactor = ACTION_RESET_TWO_FACTOR.equals(action);

        inventory.setItem(SECURITY_CONFIRM_SUMMARY_SLOT, authStatusItem("security-info-material", Material.BOOK,
                "messages.player-search-security-confirm-summary-name", Map.of(
                        "player", result.name(),
                        "uuid", targetUuid == null ? "-" : targetUuid.toString(),
                        "action", securityActionLabel(action)
                ), List.of(
                        "messages.player-search-security-confirm-target",
                        "messages.player-search-security-confirm-uuid",
                        "messages.player-search-security-confirm-action",
                        twoFactor
                                ? "messages.player-search-security-confirm-two-factor-warning"
                                : "messages.player-search-security-confirm-question-warning"
                )));
        inventory.setItem(SECURITY_CONFIRM_CANCEL_SLOT, controlItem("security-cancel-material", Material.RED_DYE,
                "messages.player-search-security-cancel-name", "messages.player-search-security-cancel-lore"));
        inventory.setItem(SECURITY_CONFIRM_ACCEPT_SLOT, controlItem("security-confirm-material", Material.LIME_DYE,
                "messages.player-search-security-confirm-name", "messages.player-search-security-confirm-lore"));
        inventory.setItem(SECURITY_CONFIRM_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(SECURITY_CONFIRM_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(SECURITY_CONFIRM_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderUnregisterActions(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        UUID targetUuid = targetUuid(result, status);

        inventory.setItem(UNREGISTER_PLAYER_SLOT, selectedPlayerItem(result));
        inventory.setItem(UNREGISTER_ACCOUNT_SLOT, authStatusItem("unregister-account-material", Material.PLAYER_HEAD,
                "messages.player-search-unregister-account-name", Map.of(
                        "registered", state(status.found()),
                        "uuid", targetUuid == null ? "-" : targetUuid.toString(),
                        "storage", status.storage(),
                        "online", state(status.online())
                ), List.of(
                        "messages.player-search-unregister-account-registered",
                        "messages.player-search-unregister-account-uuid",
                        "messages.player-search-unregister-account-storage",
                        "messages.player-search-unregister-account-online"
                )));
        inventory.setItem(UNREGISTER_SECURITY_SLOT, authStatusItem("unregister-security-material", Material.SHIELD,
                "messages.player-search-unregister-security-name", Map.of(
                        "password_usable", state(status.passwordUsable()),
                        "pin_set", state(status.pinSet()),
                        "two_factor", state(status.twoFactorEnabled()),
                        "security_question", state(status.securityQuestionSet()),
                        "backup_codes", String.valueOf(status.backupCodeCount())
                ), List.of(
                        "messages.player-search-unregister-security-password",
                        "messages.player-search-unregister-security-pin",
                        "messages.player-search-unregister-security-two-factor",
                        "messages.player-search-unregister-security-question",
                        "messages.player-search-unregister-security-backup"
                )));
        inventory.setItem(UNREGISTER_DANGER_SLOT, authStatusItem("unregister-danger-material", Material.TNT,
                "messages.player-search-unregister-danger-name", Map.of(), List.of(
                        "messages.player-search-unregister-danger-delete",
                        "messages.player-search-unregister-danger-kick",
                        "messages.player-search-unregister-danger-irreversible"
                )));
        inventory.setItem(UNREGISTER_ACTION_SLOT, authStatusItem("unregister-action-material", Material.REDSTONE_BLOCK,
                "messages.player-search-unregister-action-name", Map.of(
                        "registered", state(status.found())
                ), List.of(
                        "messages.player-search-unregister-action-status",
                        "messages.player-search-unregister-action-confirm",
                        "messages.player-search-unregister-action-click"
                )));
        inventory.setItem(UNREGISTER_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(UNREGISTER_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(UNREGISTER_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderUnregisterConfirm(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        UUID targetUuid = targetUuid(result, status);

        inventory.setItem(UNREGISTER_CONFIRM_SUMMARY_SLOT, authStatusItem("unregister-danger-material", Material.TNT,
                "messages.player-search-unregister-confirm-summary-name", Map.of(
                        "player", status.found() ? status.username() : result.name(),
                        "uuid", targetUuid == null ? "-" : targetUuid.toString(),
                        "storage", status.storage()
                ), List.of(
                        "messages.player-search-unregister-confirm-target",
                        "messages.player-search-unregister-confirm-uuid",
                        "messages.player-search-unregister-confirm-storage",
                        "messages.player-search-unregister-confirm-warning",
                        "messages.player-search-unregister-confirm-next-step"
                )));
        inventory.setItem(UNREGISTER_CONFIRM_CANCEL_SLOT, controlItem("unregister-cancel-material", Material.RED_DYE,
                "messages.player-search-unregister-cancel-name", "messages.player-search-unregister-cancel-lore"));
        inventory.setItem(UNREGISTER_CONFIRM_CONTINUE_SLOT, controlItem("unregister-confirm-material", Material.LIME_DYE,
                "messages.player-search-unregister-confirm-name", "messages.player-search-unregister-confirm-lore"));
        inventory.setItem(UNREGISTER_CONFIRM_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(UNREGISTER_CONFIRM_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(UNREGISTER_CONFIRM_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderLinkedView(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        String ip = usableIp(status.lastIp()) ? status.lastIp() : "-";
        List<AethelGuard.AccountIpEntry> accounts = linkedAccounts(ip);
        int accountCount = accounts.size();
        int otherCount = linkedOtherCount(accounts, status.username());
        int registrationLimit = registrationIpLimit();
        int suspiciousLimit = suspiciousIpLimit();

        inventory.setItem(LINKED_PLAYER_SLOT, selectedPlayerItem(result));
        inventory.setItem(LINKED_IP_SLOT, authStatusItem("linked-ip-material", Material.COMPASS,
                "messages.player-search-linked-ip-name", Map.of(
                        "last_ip", ip,
                        "storage", status.storage(),
                        "registered", state(status.found()),
                        "online", state(status.online())
                ), List.of(
                        "messages.player-search-linked-ip-current",
                        "messages.player-search-linked-ip-storage",
                        "messages.player-search-linked-ip-registered",
                        "messages.player-search-linked-ip-online"
                )));
        inventory.setItem(LINKED_SUMMARY_SLOT, authStatusItem("linked-summary-material", Material.WRITABLE_BOOK,
                "messages.player-search-linked-summary-name", Map.of(
                        "count", String.valueOf(accountCount),
                        "other_count", String.valueOf(otherCount),
                        "ip_limit", limitText(registrationLimit),
                        "suspicious_limit", limitText(suspiciousLimit)
                ), List.of(
                        "messages.player-search-linked-summary-total",
                        "messages.player-search-linked-summary-other",
                        "messages.player-search-linked-summary-ip-limit",
                        "messages.player-search-linked-summary-suspicious-limit"
                )));
        inventory.setItem(LINKED_RISK_SLOT, authStatusItem("linked-risk-material", Material.REDSTONE_TORCH,
                "messages.player-search-linked-risk-name", Map.of(
                        "risk_level", linkedRiskLevel(accountCount, registrationLimit, suspiciousLimit),
                        "risk_note", linkedRiskNote(accountCount, registrationLimit, suspiciousLimit)
                ), List.of(
                        "messages.player-search-linked-risk-level",
                        "messages.player-search-linked-risk-note"
                )));
        inventory.setItem(LINKED_LIST_SLOT, authStatusItem("linked-list-material", Material.PLAYER_HEAD,
                "messages.player-search-linked-list-open-name", Map.of(
                        "count", String.valueOf(accountCount)
                ), List.of(
                        usableIp(ip)
                                ? "messages.player-search-linked-list-open-count"
                                : "messages.player-search-linked-no-ip",
                        "messages.player-search-linked-list-open-lore"
                )));
        inventory.setItem(LINKED_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(LINKED_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(LINKED_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private void renderLinkedList(Inventory inventory, SearchResult result) {
        fill(inventory);
        AccountStatus status = plugin.getAccountStatus(result.name());
        String ip = usableIp(status.lastIp()) ? status.lastIp() : "-";
        List<AethelGuard.AccountIpEntry> accounts = linkedAccounts(ip);

        if (accounts.isEmpty()) {
            inventory.setItem(13, item(
                    material("player-search.items.linked-empty-material", Material.BARRIER),
                    "messages.player-search-linked-empty-name",
                    List.of(line(usableIp(ip)
                            ? "messages.player-search-linked-empty-lore"
                            : "messages.player-search-linked-no-ip", Map.of()))
            ));
        } else {
            int limit = Math.min(accounts.size(), LINKED_ACCOUNT_SLOTS.length);
            for (int i = 0; i < limit; i++) {
                inventory.setItem(LINKED_ACCOUNT_SLOTS[i], linkedAccountItem(accounts.get(i), ip, status.username()));
            }
        }

        inventory.setItem(LINKED_LIST_BACK_SLOT, controlItem("back-material", Material.ARROW,
                "messages.player-search-back-name", "messages.player-search-back-lore"));
        inventory.setItem(LINKED_LIST_REFRESH_SLOT, controlItem("refresh-material", Material.SUNFLOWER,
                "messages.player-search-refresh-name", "messages.player-search-refresh-lore"));
        inventory.setItem(LINKED_LIST_CLOSE_SLOT, controlItem("close-material", Material.BARRIER,
                "messages.player-search-close-name", "messages.player-search-close-lore"));
    }

    private List<SearchResult> search(String query) {
        String normalized = query.toLowerCase(Locale.ROOT);
        LinkedHashMap<String, SearchResult> results = new LinkedHashMap<>();

        for (Player online : plugin.getServer().getOnlinePlayers()) {
            if (matches(online.getName(), normalized)) {
                SearchResult result = new SearchResult(
                        online.getUniqueId(),
                        online.getName(),
                        true,
                        plugin.isAccountRegistered(online.getUniqueId()),
                        "Online"
                );
                results.put(result.key(), result);
            }
        }

        for (String accountName : plugin.getKnownAccountNames()) {
            if (!matches(accountName, normalized)) continue;
            AccountStatus status = plugin.getAccountStatus(accountName);
            SearchResult result = new SearchResult(
                    status.uuid(),
                    status.username(),
                    status.online(),
                    status.found(),
                    status.storage()
            );
            results.putIfAbsent(result.key(), result);
        }

        if (plugin.getGuiConfig().getBoolean("admin-control-center.player-search.include-bukkit-offline-cache", true)) {
            int scanned = 0;
            int maxScan = Math.max(0, plugin.getGuiConfig().getInt(
                    "admin-control-center.player-search.max-offline-cache-scan", 1000));
            for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
                if (maxScan > 0 && scanned++ >= maxScan) break;
                String name = offline.getName();
                if (name == null || !matches(name, normalized)) continue;
                boolean registered = plugin.isAccountRegistered(offline.getUniqueId());
                SearchResult result = new SearchResult(
                        offline.getUniqueId(),
                        name,
                        offline.isOnline(),
                        registered,
                        registered ? "Offline Cache / Account" : "Offline Cache"
                );
                results.putIfAbsent(result.key(), result);
            }
        }

        return results.values().stream()
                .sorted(Comparator
                        .comparing((SearchResult result) -> !result.online())
                        .thenComparing(result -> !result.registered())
                        .thenComparing(result -> !result.name().toLowerCase(Locale.ROOT).startsWith(normalized))
                        .thenComparing(SearchResult::name, String.CASE_INSENSITIVE_ORDER))
                .limit(Math.max(1, plugin.getGuiConfig().getInt(
                        "admin-control-center.player-search.max-results", 180)))
                .toList();
    }

    private SearchResult resolveSelected(SearchHolder holder) {
        if (holder.targetKey() == null) return null;
        for (SearchResult result : search(holder.query())) {
            if (result.key().equals(holder.targetKey())) return result;
        }
        return null;
    }

    private void executeSessionAction(Player player, SearchHolder holder, SearchResult result) {
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (ACTION_CLEAR_SESSION.equals(holder.action())) {
            UUID targetUuid = targetUuid(result, status);
            if (targetUuid == null) {
                sendGuiMessage(player, "messages.player-search-session-no-uuid", true);
            } else if (plugin.clearAuthSession(targetUuid)) {
                sendGuiMessage(player, "messages.player-search-session-clear-success", true,
                        Map.of("player", result.name()));
                if (plugin.getConfig().getBoolean("console-logging.log-auth-state-changes", true)) {
                    plugin.logInfo(
                            player.getName() + ", " + result.name() + " oyuncusunun auth session kaydını sildi.",
                            player.getName() + " cleared " + result.name() + "'s auth session from the GUI."
                    );
                }
            } else {
                sendGuiMessage(player, "messages.player-search-session-no-active", true,
                        Map.of("player", result.name()));
            }
            openSessionActions(player, holder.query(), holder.page(), result);
            return;
        }

        if (ACTION_FORCE_UNLOGIN.equals(holder.action())) {
            Player target = onlineTarget(result, status);
            if (target == null) {
                sendGuiMessage(player, "messages.player-search-session-force-offline", true,
                        Map.of("player", result.name()));
                openSessionActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (!plugin.isAuthenticated(target)) {
                sendGuiMessage(player, "messages.player-search-session-force-not-authenticated", true,
                        Map.of("player", target.getName()));
                openSessionActions(player, holder.query(), holder.page(), result);
                return;
            }
            plugin.forceUnlogin(target);
            sendGuiMessage(player, "messages.player-search-session-force-success", true,
                    Map.of("player", target.getName()));
            if (plugin.getConfig().getBoolean("console-logging.log-auth-state-changes", true)) {
                plugin.logInfo(
                        player.getName() + ", " + target.getName() + " oyuncusunu GUI üzerinden tekrar giriş ekranına gönderdi.",
                        player.getName() + " forced " + target.getName() + " back to authentication from the GUI."
                );
            }
            if (target.getUniqueId().equals(player.getUniqueId())) {
                player.closeInventory();
                return;
            }
            SearchResult refreshed = resolveSelected(holder);
            openSessionActions(player, holder.query(), holder.page(), refreshed == null ? result : refreshed);
        }
    }

    private void startCredentialInput(Player player, SearchHolder holder, SearchResult result, String action) {
        if (plugin.getChatInputManager().hasSession(player)) {
            sendGuiMessage(player, "messages.chat-input-already-active", true);
            return;
        }

        player.closeInventory();
        Set<String> cancelWords = new HashSet<>(plugin.getGuiConfig().getStringList(
                "admin-control-center.player-search.chat-input.cancel-words"));
        String prompt = ACTION_SET_PIN.equals(action)
                ? "messages.player-search-credential-pin-prompt"
                : "messages.player-search-credential-password-prompt";
        plugin.getChatInputManager().start(player, new ChatInputManager.ChatInputOptions(
                () -> {
                    plugin.sendMessage(player, prompt, true,
                            Map.of("player", result.name()));
                    plugin.sendMessage(player, "messages.player-search-credential-input-controls", true);
                },
                cancelWords,
                Math.max(0, plugin.getGuiConfig().getInt(
                        "admin-control-center.player-search.chat-input.clear-chat-lines", 40)),
                Math.max(0, plugin.getGuiConfig().getInt(
                        "admin-control-center.player-search.chat-input.timeout-seconds", 45)),
                plugin.getGuiConfig().getBoolean(
                        "admin-control-center.player-search.chat-input.hide-incoming-chat", true),
                plugin.getGuiConfig().getBoolean(
                        "admin-control-center.player-search.chat-input.block-commands", true),
                "messages.player-search-credential-input-timeout",
                "messages.chat-input-command-blocked",
                input -> {
                    plugin.getChatInputManager().complete(player);
                    handleCredentialInput(player, holder, result, action, input);
                },
                () -> openCredentialActions(player, holder.query(), holder.page(), result),
                () -> openCredentialActions(player, holder.query(), holder.page(), result)
        ));
    }

    private void handleCredentialInput(Player player, SearchHolder holder, SearchResult result,
                                       String action, String input) {
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            plugin.sendMessage(player, "messages.player-search-credential-account-missing", true,
                    Map.of("player", result.name()));
            openCredentialActions(player, holder.query(), holder.page(), result);
            return;
        }

        if (ACTION_CHANGE_PASSWORD.equals(action)) {
            AethelGuard.PasswordPolicyResult policy = plugin.validatePasswordPolicy(input, status.username());
            if (!policy.valid()) {
                plugin.sendMessage(player, policy.messagePath(), true, policy.placeholders());
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            openCredentialConfirm(player, holder.query(), holder.page(), result, action, input);
            return;
        }

        if (ACTION_SET_PIN.equals(action)) {
            AethelGuard.PinPolicyResult policy = plugin.validatePinPolicy(input);
            if (!policy.valid()) {
                plugin.sendMessage(player, policy.messagePath(), true, policy.placeholders());
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            openCredentialConfirm(player, holder.query(), holder.page(), result, action, input);
        }
    }

    private void executeCredentialAction(Player player, SearchHolder holder, SearchResult result) {
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            sendGuiMessage(player, "messages.player-search-credential-account-missing", true,
                    Map.of("player", result.name()));
            openCredentialActions(player, holder.query(), holder.page(), result);
            return;
        }

        String action = holder.action();
        if (ACTION_CHANGE_PASSWORD.equals(action)) {
            String password = holder.pendingValue() == null ? "" : holder.pendingValue();
            AethelGuard.PasswordPolicyResult policy = plugin.validatePasswordPolicy(password, status.username());
            if (!policy.valid()) {
                sendGuiMessage(player, policy.messagePath(), true, policy.placeholders());
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (plugin.updateAccountPassword(status.uuid(), BCrypt.hashpw(password, BCrypt.gensalt()))) {
                plugin.getWrongPasswordAttempts().remove(status.uuid());
                sendGuiMessage(player, "messages.player-search-credential-password-success", true,
                        Map.of("player", status.username()));
                plugin.logInfo(
                        player.getName() + ", " + status.username() + " hesabının şifresini GUI üzerinden değiştirdi.",
                        player.getName() + " changed password for " + status.username() + " from the GUI."
                );
            } else {
                sendGuiMessage(player, "messages.player-search-credential-password-failed", true,
                        Map.of("player", status.username()));
            }
            openCredentialActions(player, holder.query(), holder.page(), result);
            return;
        }

        if (ACTION_SET_PIN.equals(action)) {
            String pin = holder.pendingValue() == null ? "" : holder.pendingValue();
            AethelGuard.PinPolicyResult policy = plugin.validatePinPolicy(pin);
            if (!policy.valid()) {
                sendGuiMessage(player, policy.messagePath(), true, policy.placeholders());
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (plugin.updateAccountPin(status.uuid(), BCrypt.hashpw(pin, BCrypt.gensalt()))) {
                plugin.getWrongPinAttempts().remove(status.uuid());
                sendGuiMessage(player, "messages.player-search-credential-pin-success", true,
                        Map.of("player", status.username()));
                plugin.logInfo(
                        player.getName() + ", " + status.username() + " hesabının PIN kodunu GUI üzerinden ayarladı.",
                        player.getName() + " set PIN for " + status.username() + " from the GUI."
                );
            } else {
                sendGuiMessage(player, "messages.player-search-credential-pin-failed", true,
                        Map.of("player", status.username()));
            }
            openCredentialActions(player, holder.query(), holder.page(), result);
            return;
        }

        if (ACTION_RESET_PIN.equals(action)) {
            if (!status.pinSet()) {
                sendGuiMessage(player, "messages.player-search-credential-pin-not-set", true,
                        Map.of("player", status.username()));
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (status.authMode().equalsIgnoreCase("PIN") && !status.passwordUsable()) {
                sendGuiMessage(player, "messages.player-search-credential-reset-pin-password-missing", true,
                        Map.of("player", status.username()));
                openCredentialActions(player, holder.query(), holder.page(), result);
                return;
            }
            boolean updated = plugin.updateAccountPin(status.uuid(), null);
            if (updated && status.authMode().equalsIgnoreCase("PIN")) {
                updated = plugin.setAuthMode(status.uuid(), "PASSWORD");
            }
            Player target = plugin.getServer().getPlayer(status.uuid());
            if (target != null) {
                plugin.closePinGui(target);
            }
            if (updated) {
                plugin.getWrongPinAttempts().remove(status.uuid());
                sendGuiMessage(player, "messages.player-search-credential-reset-pin-success", true,
                        Map.of("player", status.username()));
                plugin.logInfo(
                        player.getName() + ", " + status.username() + " hesabının PIN kodunu GUI üzerinden sıfırladı.",
                        player.getName() + " reset PIN for " + status.username() + " from the GUI."
                );
            } else {
                sendGuiMessage(player, "messages.player-search-credential-reset-pin-failed", true,
                        Map.of("player", status.username()));
            }
            openCredentialActions(player, holder.query(), holder.page(), result);
        }
    }

    private void executeSecurityAction(Player player, SearchHolder holder, SearchResult result) {
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            sendGuiMessage(player, "messages.player-search-security-account-missing", true,
                    Map.of("player", result.name()));
            openSecurityActions(player, holder.query(), holder.page(), result);
            return;
        }

        if (ACTION_RESET_TWO_FACTOR.equals(holder.action())) {
            if (!status.twoFactorEnabled()) {
                sendGuiMessage(player, "messages.player-search-security-two-factor-not-set", true,
                        Map.of("player", status.username()));
                openSecurityActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (plugin.resetTwoFactor(status.uuid())) {
                sendGuiMessage(player, "messages.player-search-security-reset-two-factor-success", true,
                        Map.of("player", status.username()));
                plugin.logInfo(
                        player.getName() + ", " + status.username() + " hesabının 2FA verisini GUI üzerinden sıfırladı.",
                        player.getName() + " reset 2FA for " + status.username() + " from the GUI."
                );
            } else {
                sendGuiMessage(player, "messages.player-search-security-reset-two-factor-failed", true,
                        Map.of("player", status.username()));
            }
            openSecurityActions(player, holder.query(), holder.page(), result);
            return;
        }

        if (ACTION_RESET_SECURITY_QUESTION.equals(holder.action())) {
            if (!status.securityQuestionSet()) {
                sendGuiMessage(player, "messages.player-search-security-question-not-set", true,
                        Map.of("player", status.username()));
                openSecurityActions(player, holder.query(), holder.page(), result);
                return;
            }
            if (plugin.resetSecurityQuestion(status.uuid())) {
                sendGuiMessage(player, "messages.player-search-security-reset-question-success", true,
                        Map.of("player", status.username()));
                plugin.logInfo(
                        player.getName() + ", " + status.username() + " hesabının security question verisini GUI üzerinden sıfırladı.",
                        player.getName() + " reset security question for " + status.username() + " from the GUI."
                );
            } else {
                sendGuiMessage(player, "messages.player-search-security-reset-question-failed", true,
                        Map.of("player", status.username()));
            }
            openSecurityActions(player, holder.query(), holder.page(), result);
        }
    }

    private void startUnregisterNameInput(Player player, SearchHolder holder, SearchResult result) {
        if (plugin.getChatInputManager().hasSession(player)) {
            sendGuiMessage(player, "messages.chat-input-already-active", true);
            return;
        }

        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            sendGuiMessage(player, "messages.player-search-unregister-account-missing", true,
                    Map.of("player", result.name()));
            openUnregisterActions(player, holder.query(), holder.page(), result);
            return;
        }
        if (status.uuid().equals(player.getUniqueId())) {
            sendGuiMessage(player, "messages.player-search-unregister-self-blocked", true);
            openUnregisterActions(player, holder.query(), holder.page(), result);
            return;
        }

        player.closeInventory();
        Set<String> cancelWords = new HashSet<>(plugin.getGuiConfig().getStringList(
                "admin-control-center.player-search.chat-input.cancel-words"));
        plugin.getChatInputManager().start(player, new ChatInputManager.ChatInputOptions(
                () -> {
                    plugin.sendMessage(player, "messages.player-search-unregister-input-prompt", true,
                            Map.of("player", status.username()));
                    plugin.sendMessage(player, "messages.player-search-unregister-input-controls", true);
                },
                cancelWords,
                Math.max(0, plugin.getGuiConfig().getInt(
                        "admin-control-center.player-search.chat-input.clear-chat-lines", 40)),
                Math.max(0, plugin.getGuiConfig().getInt(
                        "admin-control-center.player-search.chat-input.timeout-seconds", 45)),
                plugin.getGuiConfig().getBoolean(
                        "admin-control-center.player-search.chat-input.hide-incoming-chat", true),
                plugin.getGuiConfig().getBoolean(
                        "admin-control-center.player-search.chat-input.block-commands", true),
                "messages.player-search-unregister-input-timeout",
                "messages.chat-input-command-blocked",
                input -> {
                    plugin.getChatInputManager().complete(player);
                    if (!input.equals(status.username())) {
                        plugin.sendMessage(player, "messages.player-search-unregister-input-mismatch", true,
                                Map.of("expected", status.username()));
                        openUnregisterActions(player, holder.query(), holder.page(), result);
                        return;
                    }
                    executeUnregisterAction(player, holder, result);
                },
                () -> openUnregisterActions(player, holder.query(), holder.page(), result),
                () -> openUnregisterActions(player, holder.query(), holder.page(), result)
        ));
    }

    private void executeUnregisterAction(Player player, SearchHolder holder, SearchResult result) {
        AccountStatus status = plugin.getAccountStatus(result.name());
        if (!status.found() || status.uuid() == null) {
            sendGuiMessage(player, "messages.player-search-unregister-account-missing", true,
                    Map.of("player", result.name()));
            openUnregisterActions(player, holder.query(), holder.page(), result);
            return;
        }
        if (status.uuid().equals(player.getUniqueId())) {
            sendGuiMessage(player, "messages.player-search-unregister-self-blocked", true);
            openUnregisterActions(player, holder.query(), holder.page(), result);
            return;
        }

        if (plugin.unregisterAccount(status)) {
            sendGuiMessage(player, "messages.player-search-unregister-success", true,
                    Map.of("player", status.username()));
            plugin.logInfo(
                    player.getName() + ", " + status.username() + " hesabını GUI üzerinden sildi.",
                    player.getName() + " unregistered " + status.username() + " from the GUI."
            );
            openKeyboard(player, holder.query());
        } else {
            sendGuiMessage(player, "messages.player-search-unregister-failed", true,
                    Map.of("player", status.username()));
            openUnregisterActions(player, holder.query(), holder.page(), result);
        }
    }

    private List<AethelGuard.AccountIpEntry> linkedAccounts(String ip) {
        if (!usableIp(ip)) return List.of();
        return plugin.getAccountsByIp(ip).stream()
                .sorted(Comparator.comparing(AethelGuard.AccountIpEntry::username, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private int linkedOtherCount(List<AethelGuard.AccountIpEntry> accounts, String targetName) {
        int count = 0;
        for (AethelGuard.AccountIpEntry account : accounts) {
            if (!safe(account.username()).equalsIgnoreCase(safe(targetName))) {
                count++;
            }
        }
        return count;
    }

    private int registrationIpLimit() {
        return plugin.getConfig().getBoolean("auth-settings.registration.ip-limit.enabled", true)
                ? Math.max(0, plugin.getConfig().getInt("auth-settings.registration.ip-limit.max-accounts", 2))
                : 0;
    }

    private int suspiciousIpLimit() {
        return Math.max(0, plugin.getConfig().getInt(
                "adaptive-security.suspicious-ip-extra-captcha.reasons.max-accounts-per-ip", 3));
    }

    private String linkedRiskLevel(int accountCount, int registrationLimit, int suspiciousLimit) {
        String path;
        if (accountCount <= 0) {
            path = "messages.player-search-linked-risk-unknown";
        } else if (suspiciousLimit > 0 && accountCount >= suspiciousLimit) {
            path = "messages.player-search-linked-risk-high";
        } else if (registrationLimit > 0 && accountCount >= registrationLimit) {
            path = "messages.player-search-linked-risk-limit";
        } else {
            path = "messages.player-search-linked-risk-low";
        }
        return plugin.getFormattedMessageString(path, false);
    }

    private String linkedRiskNote(int accountCount, int registrationLimit, int suspiciousLimit) {
        String path;
        if (accountCount <= 0) {
            path = "messages.player-search-linked-risk-note-unknown";
        } else if (suspiciousLimit > 0 && accountCount >= suspiciousLimit) {
            path = "messages.player-search-linked-risk-note-high";
        } else if (registrationLimit > 0 && accountCount >= registrationLimit) {
            path = "messages.player-search-linked-risk-note-limit";
        } else {
            path = "messages.player-search-linked-risk-note-low";
        }
        return plugin.getFormattedMessageString(path, false);
    }

    private String limitText(int limit) {
        return limit <= 0 ? "-" : String.valueOf(limit);
    }

    private boolean usableIp(String ip) {
        return ip != null && !ip.isBlank() && !ip.equals("-") && !ip.equalsIgnoreCase("UNKNOWN");
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private SearchResult linkedResult(AethelGuard.AccountIpEntry entry) {
        UUID uuid = parseUuid(entry.uuid());
        String username = safe(entry.username());
        Player online = uuid == null ? Bukkit.getPlayerExact(username) : Bukkit.getPlayer(uuid);
        return new SearchResult(
                uuid,
                username,
                online != null && online.isOnline(),
                true,
                "Linked Account"
        );
    }

    private UUID parseUuid(String value) {
        if (value == null || value.isBlank() || value.equals("-")) return null;
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private UUID targetUuid(SearchResult result, AccountStatus status) {
        return status.uuid() == null ? result.uuid() : status.uuid();
    }

    private Player onlineTarget(SearchResult result, AccountStatus status) {
        UUID targetUuid = targetUuid(result, status);
        Player target = targetUuid == null ? null : Bukkit.getPlayer(targetUuid);
        if (target != null && target.isOnline()) return target;
        target = Bukkit.getPlayerExact(result.name());
        return target != null && target.isOnline() ? target : null;
    }

    private String credentialActionLabel(String action, AccountStatus status) {
        String path;
        if (ACTION_SET_PIN.equals(action)) {
            path = "messages.player-search-credential-set-pin-name";
        } else if (ACTION_RESET_PIN.equals(action)) {
            path = "messages.player-search-credential-reset-pin-name";
        } else if (status.passwordUsable()) {
            path = "messages.player-search-credential-change-password-name";
        } else {
            path = "messages.player-search-credential-create-password-name";
        }
        return plugin.getFormattedMessageString(path, false);
    }

    private String securityActionLabel(String action) {
        String path = ACTION_RESET_TWO_FACTOR.equals(action)
                ? "messages.player-search-security-reset-two-factor-name"
                : "messages.player-search-security-reset-question-name";
        return plugin.getFormattedMessageString(path, false);
    }

    private boolean canOpen(Player player) {
        if (!player.hasPermission("aethelguard.admin")) {
            plugin.sendMessage(player, "messages.admin-no-permission", true);
            return false;
        }
        if (!plugin.getGuiConfig().getBoolean("admin-control-center.enabled", true)) {
            plugin.sendMessage(player, "messages.admin-control-center-disabled", true);
            return false;
        }
        if (!plugin.isAuthenticated(player)) {
            plugin.sendMessage(player, "messages.admin-control-center-auth-required", true);
            return false;
        }
        if (!inventoryHandler.isHidden(player)
                && plugin.getGuiConfig().getBoolean("admin-control-center.inventory-hiding.enabled", true)
                && !inventoryHandler.hide(player)) {
            plugin.sendMessage(player, "messages.admin-control-center-inventory-hide-error", true);
            return false;
        }
        return true;
    }

    private void startChatSearch(Player player, String currentQuery) {
        if (!plugin.getGuiConfig().getBoolean("admin-control-center.player-search.chat-input.enabled", true)) {
            sendGuiMessage(player, "messages.player-search-chat-disabled", true);
            return;
        }
        if (plugin.getChatInputManager().hasSession(player)) {
            sendGuiMessage(player, "messages.chat-input-already-active", true);
            return;
        }

        player.closeInventory();
        plugin.getChatInputManager().start(player, new ChatInputManager.ChatInputOptions(
                () -> {
                    plugin.sendMessage(player, "messages.player-search-chat-prompt", true);
                    plugin.sendMessage(player, "messages.player-search-chat-controls", true);
                },
                new HashSet<>(plugin.getGuiConfig().getStringList(
                        "admin-control-center.player-search.chat-input.cancel-words")),
                Math.max(0, plugin.getGuiConfig().getInt(
                        "admin-control-center.player-search.chat-input.clear-chat-lines", 40)),
                Math.max(0, plugin.getGuiConfig().getInt(
                        "admin-control-center.player-search.chat-input.timeout-seconds", 45)),
                plugin.getGuiConfig().getBoolean(
                        "admin-control-center.player-search.chat-input.hide-incoming-chat", true),
                plugin.getGuiConfig().getBoolean(
                        "admin-control-center.player-search.chat-input.block-commands", true),
                "messages.player-search-chat-timeout",
                "messages.chat-input-command-blocked",
                input -> {
                    plugin.getChatInputManager().complete(player);
                    openKeyboard(player, input);
                    openResultsOrWarn(player, input, 0);
                },
                () -> openKeyboard(player, currentQuery),
                () -> openKeyboard(player, currentQuery)
        ));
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
        plugin.sendMessage(player, messagePath, addPrefix, placeholders);
    }

    private ItemStack resultItem(SearchResult result) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta rawMeta = item.getItemMeta();
        if (rawMeta instanceof SkullMeta skullMeta) {
            OfflinePlayer offline = result.uuid() == null
                    ? Bukkit.getOfflinePlayer(result.name())
                    : Bukkit.getOfflinePlayer(result.uuid());
            skullMeta.setOwningPlayer(offline);
            rawMeta = skullMeta;
        }
        if (rawMeta != null) {
            rawMeta.displayName(line("messages.player-search-result-name", Map.of("player", result.name())));
            rawMeta.lore(List.of(
                    line("messages.player-search-result-online", Map.of("status", state(result.online()))),
                    line("messages.player-search-result-registered", Map.of("status", state(result.registered()))),
                    line("messages.player-search-result-storage", Map.of("storage", result.source())),
                    line("messages.player-search-result-click", Map.of())
            ));
            rawMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(rawMeta);
        }
        return item;
    }

    private ItemStack selectedPlayerItem(SearchResult result) {
        ItemStack item = resultItem(result);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(line("messages.player-search-selected-player-name", Map.of("player", result.name())));
            List<Component> lore = new ArrayList<>();
            lore.add(line("messages.player-search-selected-player-online", Map.of("status", state(result.online()))));
            lore.add(line("messages.player-search-selected-player-registered", Map.of("status", state(result.registered()))));
            lore.add(line("messages.player-search-selected-player-uuid", Map.of(
                    "uuid", result.uuid() == null ? "-" : result.uuid().toString())));
            lore.add(line("messages.player-search-selected-player-storage", Map.of("storage", result.source())));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack authOverviewItem(SearchResult result, AccountStatus status) {
        ItemStack item = resultItem(result);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            UUID visibleUuid = status.uuid() == null ? result.uuid() : status.uuid();
            meta.displayName(line("messages.player-search-auth-overview-name", Map.of("player", result.name())));
            meta.lore(List.of(
                    line("messages.player-search-auth-overview-uuid", Map.of(
                            "uuid", visibleUuid == null ? "-" : visibleUuid.toString())),
                    line("messages.player-search-auth-overview-storage", Map.of("storage", status.storage())),
                    line("messages.player-search-auth-overview-source", Map.of("source", result.source())),
                    line("messages.player-search-auth-overview-note", Map.of())
            ));
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack linkedAccountItem(AethelGuard.AccountIpEntry entry, String ip, String targetName) {
        Material configured = material("player-search.items.linked-account-material", Material.PLAYER_HEAD);
        ItemStack item = new ItemStack(configured);
        ItemMeta rawMeta = item.getItemMeta();
        if (rawMeta instanceof SkullMeta skullMeta) {
            UUID uuid = parseUuid(entry.uuid());
            OfflinePlayer offline = uuid == null
                    ? Bukkit.getOfflinePlayer(safe(entry.username()))
                    : Bukkit.getOfflinePlayer(uuid);
            skullMeta.setOwningPlayer(offline);
            rawMeta = skullMeta;
        }
        if (rawMeta != null) {
            rawMeta.displayName(line("messages.player-search-linked-entry-name",
                    Map.of("player", safe(entry.username()))));
            rawMeta.lore(List.of(
                    line("messages.player-search-linked-entry-match", Map.of("match", linkedMatch(entry, ip))),
                    line("messages.player-search-linked-entry-registration", Map.of("registration_ip", safe(entry.registrationIp()))),
                    line("messages.player-search-linked-entry-last", Map.of("last_ip", safe(entry.lastIp()))),
                    line("messages.player-search-linked-entry-created", Map.of("created_at", safe(entry.createdAt()))),
                    line("messages.player-search-linked-entry-login", Map.of("last_login", safe(entry.lastLogin()))),
                    line(safe(entry.username()).equalsIgnoreCase(safe(targetName))
                            ? "messages.player-search-linked-entry-current"
                            : "messages.player-search-linked-entry-click", Map.of())
            ));
            rawMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(rawMeta);
        }
        return item;
    }

    private String linkedMatch(AethelGuard.AccountIpEntry entry, String ip) {
        boolean registration = safe(entry.registrationIp()).equals(ip);
        boolean last = safe(entry.lastIp()).equals(ip);
        String path;
        if (registration && last) {
            path = "messages.player-search-linked-match-both";
        } else if (registration) {
            path = "messages.player-search-linked-match-registration";
        } else if (last) {
            path = "messages.player-search-linked-match-last";
        } else {
            path = "messages.player-search-linked-match-unknown";
        }
        return plugin.getFormattedMessageString(path, false);
    }

    private ItemStack authStatusItem(String materialKey, Material fallback, String namePath,
                                     Map<String, String> placeholders, List<String> lorePaths) {
        List<Component> lore = new ArrayList<>();
        for (String lorePath : lorePaths) {
            lore.add(line(lorePath, placeholders));
        }
        return item(material("player-search.items." + materialKey, fallback), namePath, lore);
    }

    private ItemStack featureItem(String materialKey, Material fallback, String namePath, String lorePath, String version) {
        return item(
                material("player-search.items." + materialKey, fallback),
                namePath,
                List.of(
                        line(lorePath, Map.of()),
                        line("messages.player-search-selected-feature-version", Map.of("version", version))
                )
        );
    }

    private ItemStack controlItem(String materialKey, Material fallback, String namePath, String lorePath) {
        return item(
                material("player-search.items." + materialKey, fallback),
                namePath,
                List.of(line(lorePath, Map.of()))
        );
    }

    private ItemStack keyboardKeyItem(char key) {
        List<Component> lore = List.of(line("messages.player-search-key-lore", Map.of("key", String.valueOf(key))));
        String texture = plugin.getFontManager().searchCharacter(String.valueOf(key));
        if (texture == null || texture.isBlank()) {
            return customNamedItem(
                    material("player-search.items.keyboard-key-material", Material.LIGHT_BLUE_STAINED_GLASS_PANE),
                    component("<aqua>" + key, Map.of()),
                    lore
            );
        }

        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof SkullMeta skullMeta) {
            CustomHeadUtil.applyTexture(skullMeta, texture);
            skullMeta.displayName(component("<aqua>" + key, Map.of()));
            skullMeta.lore(lore);
            skullMeta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(skullMeta);
            return item;
        }
        return customNamedItem(
                material("player-search.items.keyboard-key-material", Material.LIGHT_BLUE_STAINED_GLASS_PANE),
                component("<aqua>" + key, Map.of()),
                lore
        );
    }

    private ItemStack item(Material material, String namePath, List<Component> lore) {
        return customNamedItem(material, message(namePath), lore);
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

    private void fill(Inventory inventory) {
        ItemStack filler = item(
                material("items.filler-material", Material.BLACK_STAINED_GLASS_PANE),
                "messages.admin-control-center-filler",
                List.of()
        );
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, filler);
        }
    }

    private Material material(String path, Material fallback) {
        String configured = plugin.getGuiConfig().getString("admin-control-center." + path, fallback.name());
        if (configured == null || configured.isBlank()) return fallback;
        try {
            Material material = Material.valueOf(configured.toUpperCase(Locale.ROOT));
            return material.isItem() ? material : fallback;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private Character keyboardKey(int slot) {
        if (slot < 9 || slot > 35) return null;
        int index = slot - 9;
        char[] keys = "ABCDEFGHIJKLMNOPQRSTUVWXYZ_".toCharArray();
        return index >= 0 && index < keys.length ? keys[index] : null;
    }

    private boolean matches(String name, String normalizedQuery) {
        return name != null && name.toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }

    private String normalizeQuery(String query) {
        String safe = query == null ? "" : query.trim();
        safe = safe.replace(' ', '_');
        int maxLength = maxInputLength();
        return safe.length() > maxLength ? safe.substring(0, maxLength) : safe;
    }

    private int minLiveCharacters() {
        return Math.max(1, plugin.getGuiConfig().getInt(
                "admin-control-center.player-search.live-search-min-characters", 3));
    }

    private int maxInputLength() {
        return Math.max(1, Math.min(32, plugin.getGuiConfig().getInt(
                "admin-control-center.player-search.max-input-length", 16)));
    }

    private int liveResultLimit() {
        return Math.max(1, Math.min(9, plugin.getGuiConfig().getInt(
                "admin-control-center.player-search.live-result-limit", 9)));
    }

    private int resultsPageSize() {
        return Math.max(1, Math.min(27, plugin.getGuiConfig().getInt(
                "admin-control-center.player-search.results-page-size", 27)));
    }

    private int indexOf(int[] slots, int slot) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == slot) return i;
        }
        return -1;
    }

    private String state(boolean enabled) {
        return plugin.getFormattedMessageString(
                enabled ? "messages.admin-diagnostics-value-enabled" : "messages.admin-diagnostics-value-disabled",
                false
        );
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

    private void handoff(Player player) {
        if (player.getOpenInventory().getTopInventory().getHolder() instanceof SearchHolder) {
            handoffs.add(player.getUniqueId());
        }
    }

    private enum Screen {
        KEYBOARD,
        RESULTS,
        SELECTED,
        AUTH_STATUS,
        SESSION_ACTIONS,
        SESSION_CONFIRM,
        CREDENTIAL_ACTIONS,
        CREDENTIAL_CONFIRM,
        SECURITY_ACTIONS,
        SECURITY_CONFIRM,
        UNREGISTER_ACTIONS,
        UNREGISTER_CONFIRM,
        LINKED_VIEW,
        LINKED_LIST
    }

    private record SearchHolder(UUID uuid, Screen screen, String query, int page, String targetKey,
                                String action, String pendingValue)
            implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private record SearchResult(UUID uuid, String name, boolean online, boolean registered, String source) {
        private String key() {
            return uuid == null ? "name:" + name.toLowerCase(Locale.ROOT) : "uuid:" + uuid;
        }
    }
}

package net.ruinmod.plugin.hud;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.ruinmod.plugin.combat.ChainbindManager;
import net.ruinmod.plugin.combat.WrathManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders a small combo bar via the action bar (the vanilla-native "text right above
 * the hotbar/XP bar" slot - no resource pack or client mod required).
 *
 * Only keeps a refresh ticker running for players who currently have a nonzero combo
 * or active Wrath; everyone else costs nothing. The ticker self-stops the instant
 * both combos go idle and Wrath isn't active.
 */
public class ComboBarService {

    private final Plugin plugin;
    private final ChainbindManager chainbind;
    private final WrathManager wrath;
    private final Map<UUID, BukkitTask> tickers = new ConcurrentHashMap<>();

    public ComboBarService(Plugin plugin, ChainbindManager chainbind, WrathManager wrath) {
        this.plugin = plugin;
        this.chainbind = chainbind;
        this.wrath = wrath;
    }

    /** Call right after any hit that might have changed combo state. */
    public void refresh(Player player) {
        UUID id = player.getUniqueId();
        if (isIdle(id)) {
            stopTicker(id);
            return;
        }
        sendBar(player);
        startTickerIfNeeded(id);
    }

    private boolean isIdle(UUID id) {
        return chainbind.currentCount(id) == 0 && wrath.comboCount(id) == 0 && !wrath.isActive(id);
    }

    private void startTickerIfNeeded(UUID id) {
        if (tickers.containsKey(id)) return;
        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (isIdle(id)) {
                    stopTicker(id);
                    return;
                }
                Player p = plugin.getServer().getPlayer(id);
                if (p == null) {
                    stopTicker(id);
                    return;
                }
                sendBar(p);
            }
        }.runTaskTimer(plugin, 20L, 20L); // resend once a second so it doesn't fade
        tickers.put(id, task);
    }

    private void sendBar(Player player) {
        UUID id = player.getUniqueId();
        Component bar;

        if (wrath.isActive(id)) {
            long secondsLeft = (wrath.remainingMs(id) / 1000) + 1;
            bar = segments(wrath.hitsRequired(), wrath.hitsRequired(), NamedTextColor.GOLD, NamedTextColor.GOLD)
                    .append(Component.text("  WRATH " + secondsLeft + "s", NamedTextColor.GOLD, TextDecoration.BOLD));
        } else if (chainbind.currentCount(id) > 0) {
            bar = segments(chainbind.currentCount(id), chainbind.hitsRequired(),
                    NamedTextColor.LIGHT_PURPLE, NamedTextColor.DARK_GRAY);
        } else {
            bar = segments(wrath.comboCount(id), wrath.hitsRequired(),
                    NamedTextColor.YELLOW, NamedTextColor.DARK_GRAY);
        }

        player.sendActionBar(bar);
    }

    private Component segments(int filled, int total, NamedTextColor filledColor, NamedTextColor emptyColor) {
        Component result = Component.empty();
        for (int i = 0; i < total; i++) {
            boolean isFilled = i < filled;
            result = result
                    .append(Component.text(isFilled ? "\u25A0" : "\u25A1", isFilled ? filledColor : emptyColor))
                    .append(Component.text(" "));
        }
        return result;
    }

    public void cleanup(UUID id) {
        stopTicker(id);
    }

    private void stopTicker(UUID id) {
        BukkitTask t = tickers.remove(id);
        if (t != null) t.cancel();
    }
}

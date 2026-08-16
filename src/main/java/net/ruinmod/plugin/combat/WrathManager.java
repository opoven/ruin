package net.ruinmod.plugin.combat;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks, per player, consecutive NORMAL (non-smash) Ruin hits, and the active-Wrath
 * timer once the combo completes. No repeating task is needed to "expire" Wrath -
 * isActive() just compares against the stored timestamp on demand.
 */
public class WrathManager {

    private final int hitsRequired;
    private final long timeoutMs;
    private final long durationMs;

    private final Map<UUID, ComboState> combo = new ConcurrentHashMap<>();
    private final Map<UUID, Long> wrathExpiry = new ConcurrentHashMap<>();

    private static class ComboState {
        int count;
        long lastHitTime;
    }

    public WrathManager(FileConfiguration config) {
        this.hitsRequired = config.getInt("balance.wrath.hits-required", 3);
        this.timeoutMs = config.getInt("balance.wrath.hit-timeout-ticks", 50) * 50L;
        this.durationMs = config.getInt("balance.wrath.duration-ticks", 200) * 50L;
    }

    /** Registers a normal hit. Returns the new combo count; at hitsRequired, Wrath activates and the combo resets. */
    public int registerNormalHit(UUID player) {
        long now = System.currentTimeMillis();
        ComboState s = combo.computeIfAbsent(player, k -> new ComboState());

        boolean withinWindow = (now - s.lastHitTime) <= timeoutMs;
        s.count = withinWindow ? s.count + 1 : 1;
        s.lastHitTime = now;

        if (s.count >= hitsRequired) {
            s.count = 0;
            wrathExpiry.put(player, now + durationMs);
            return hitsRequired;
        }
        return s.count;
    }

    public boolean isActive(UUID player) {
        Long exp = wrathExpiry.get(player);
        return exp != null && System.currentTimeMillis() < exp;
    }

    public long remainingMs(UUID player) {
        Long exp = wrathExpiry.get(player);
        return exp == null ? 0 : Math.max(0, exp - System.currentTimeMillis());
    }

    public int comboCount(UUID player) {
        ComboState s = combo.get(player);
        return s == null ? 0 : s.count;
    }

    public int hitsRequired() {
        return hitsRequired;
    }

    public void cleanup(UUID player) {
        combo.remove(player);
        wrathExpiry.remove(player);
    }
}

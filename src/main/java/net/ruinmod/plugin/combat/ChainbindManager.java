package net.ruinmod.plugin.combat;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks, per attacker, consecutive vanilla mace SMASH hits landed on the same target.
 * Normal swings never touch this tracker at all - CombatListener simply doesn't call it
 * for non-smash hits, exactly as spec'd ("normal attacks do not advance or reset it").
 * Taking damage from a third party resets it (see CombatListener's damage-taken hook).
 */
public class ChainbindManager {

    private final int hitsRequired;
    private final long timeoutMs;

    private final Map<UUID, State> state = new ConcurrentHashMap<>();

    private static class State {
        UUID target;
        int count;
        long lastHitTime;
    }

    public ChainbindManager(FileConfiguration config) {
        this.hitsRequired = config.getInt("balance.chainbind.hits-required", 4);
        this.timeoutMs = config.getInt("balance.chainbind.hit-timeout-ticks", 60) * 50L;
    }

    /**
     * Registers a smash hit from attacker on target.
     * Returns the new combo count. When it reaches {@link #hitsRequired}, the combo
     * is reset immediately (proc-and-reset) and the return value equals hitsRequired.
     */
    public int registerSmashHit(UUID attacker, UUID target) {
        long now = System.currentTimeMillis();
        State s = state.computeIfAbsent(attacker, k -> new State());

        boolean sameTarget = target.equals(s.target);
        boolean withinWindow = (now - s.lastHitTime) <= timeoutMs;

        if (sameTarget && withinWindow) {
            s.count++;
        } else {
            s.count = 1;
            s.target = target;
        }
        s.lastHitTime = now;

        if (s.count >= hitsRequired) {
            reset(attacker);
            return hitsRequired;
        }
        return s.count;
    }

    public int hitsRequired() {
        return hitsRequired;
    }

    /** Non-mutating peek at the current combo count, for HUD display only. */
    public int currentCount(UUID attacker) {
        State s = state.get(attacker);
        if (s == null) return 0;
        if (System.currentTimeMillis() - s.lastHitTime > timeoutMs) return 0;
        return s.count;
    }

    public void reset(UUID attacker) {
        state.remove(attacker);
    }

    /** Called on player quit to avoid leaking entries for disconnected players. */
    public void cleanup(UUID player) {
        state.remove(player);
    }
}

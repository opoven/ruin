package net.ruinmod.plugin.combat;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CooldownManager {

    private final long cooldownMs;
    private final Map<UUID, Long> cooldownEnd = new ConcurrentHashMap<>();

    public CooldownManager(FileConfiguration config) {
        this.cooldownMs = config.getInt("balance.dash.cooldown-ticks", 200) * 50L;
    }

    public boolean isOnCooldown(UUID player) {
        Long end = cooldownEnd.get(player);
        return end != null && System.currentTimeMillis() < end;
    }

    public long remainingMs(UUID player) {
        Long end = cooldownEnd.get(player);
        return end == null ? 0 : Math.max(0, end - System.currentTimeMillis());
    }

    public void trigger(UUID player) {
        cooldownEnd.put(player, System.currentTimeMillis() + cooldownMs);
    }

    public void cleanup(UUID player) {
        cooldownEnd.remove(player);
    }
}

package net.ruinmod.plugin.util;

import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

/**
 * Plays sounds by raw string key read from config.yml under "sounds.*", so server
 * owners can repoint any cue at a custom "ruinmod:xxx" resource-pack sound without
 * touching code.
 */
public class SoundService {

    private final FileConfiguration config;

    public SoundService(FileConfiguration config) {
        this.config = config;
    }

    public void playAt(Location loc, String key) {
        playAt(loc, key, 1.0f, 1.0f);
    }

    public void playAt(Location loc, String key, float volume, float pitch) {
        if (loc.getWorld() == null) return;
        String raw = config.getString("sounds." + key);
        if (raw == null || raw.isBlank()) return;
        loc.getWorld().playSound(loc, raw, SoundCategory.PLAYERS, volume, pitch);
    }

    /** Plays only to a single player (e.g. combo-charging ticks) - no broadcast to others nearby. */
    public void playTo(Player player, String key, float volume, float pitch) {
        String raw = config.getString("sounds." + key);
        if (raw == null || raw.isBlank()) return;
        player.playSound(player.getLocation(), raw, SoundCategory.PLAYERS, volume, pitch);
    }
}

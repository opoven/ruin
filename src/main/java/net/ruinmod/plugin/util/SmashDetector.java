package net.ruinmod.plugin.util;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;

/**
 * Decides whether a hit was a vanilla mace SMASH attack (falling, airborne) or a
 * normal ground swing. This never alters or recreates the smash mechanic itself -
 * the server already computed and applied the real smash damage/knockback before
 * this event fires; we're only reading state to decide whether Chainbind should count it.
 *
 * If your Paper build exposes a dedicated EntityDamageEvent.DamageCause for mace
 * smashes (added in some 1.21.x builds), swap the body of isSmash() to check that
 * instead - it'll be more precise than this fall-distance heuristic.
 */
public class SmashDetector {

    private final float fallDistanceRequired;

    public SmashDetector(FileConfiguration config) {
        this.fallDistanceRequired = (float) config.getDouble("balance.chainbind.smash-fall-distance-required", 0.6);
    }

    public boolean isSmash(Player attacker, EntityDamageEvent.DamageCause cause) {
        return attacker.getFallDistance() >= fallDistanceRequired && !attacker.isOnGround();
    }
}

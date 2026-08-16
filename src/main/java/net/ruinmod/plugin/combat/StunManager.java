package net.ruinmod.plugin.combat;

import net.ruinmod.plugin.util.SoundService;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which entities are currently Chainbind-stunned (checked by the movement
 * listeners, which cancel their move events - no per-tick velocity fighting needed).
 *
 * The only repeating task in this plugin lives here, and it's intentionally bounded:
 * one short-lived task per stun instance, for the chain/particle visual, which
 * self-cancels the moment the stun ends.
 */
public class StunManager {

    private final Plugin plugin;
    private final SoundService sounds;
    private final Map<UUID, Long> stunnedUntil = new ConcurrentHashMap<>();

    public StunManager(Plugin plugin, SoundService sounds) {
        this.plugin = plugin;
        this.sounds = sounds;
    }

    public boolean isStunned(UUID entityId) {
        Long until = stunnedUntil.get(entityId);
        if (until == null) return false;
        if (System.currentTimeMillis() > until) {
            stunnedUntil.remove(entityId);
            return false;
        }
        return true;
    }

    public void applyStun(LivingEntity target, int durationTicks) {
        UUID id = target.getUniqueId();
        stunnedUntil.put(id, System.currentTimeMillis() + durationTicks * 50L);
        sounds.playAt(target.getLocation(), "chainbind_stun");

        new BukkitRunnable() {
            int elapsedTicks = 0;

            @Override
            public void run() {
                if (!target.isValid() || !isStunned(id)) {
                    stunnedUntil.remove(id);
                    cancel();
                    return;
                }

                spawnChainParticles(target);

                elapsedTicks += 2;
                if (elapsedTicks >= durationTicks) {
                    stunnedUntil.remove(id);
                    sounds.playAt(target.getLocation(), "chainbind_end");
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 2L);
    }

    private void spawnChainParticles(LivingEntity target) {
        Location center = target.getLocation().add(0, target.getHeight() * 0.5, 0);
        if (center.getWorld() == null) return;

        double radius = Math.max(0.5, target.getWidth() * 0.75);
        long t = System.currentTimeMillis() / 50;
        for (int i = 0; i < 6; i++) {
            double angle = (t * 0.2) + (i * (Math.PI * 2 / 6));
            double px = center.getX() + Math.cos(angle) * radius;
            double pz = center.getZ() + Math.sin(angle) * radius;
            Particle particle = (i % 2 == 0) ? Particle.WHITE_SMOKE : Particle.SMOKE;
            center.getWorld().spawnParticle(particle, px, center.getY(), pz, 1, 0, 0, 0, 0.0);
        }
        center.getWorld().spawnParticle(Particle.SMOKE, center, 2, 0.2, 0.3, 0.2, 0.01);
    }

    public void cleanup(UUID entityId) {
        stunnedUntil.remove(entityId);
    }
}

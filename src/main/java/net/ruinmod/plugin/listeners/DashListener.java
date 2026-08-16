package net.ruinmod.plugin.listeners;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.ruinmod.plugin.combat.CooldownManager;
import net.ruinmod.plugin.item.RuinItemFactory;
import net.ruinmod.plugin.util.SoundService;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/**
 * "Pressing the offhand key" is exactly PlayerSwapHandItemsEvent in Bukkit terms.
 * While holding Ruin, that key becomes the dash trigger instead of swapping items -
 * the swap itself is cancelled so the offhand item never actually moves.
 */
public class DashListener implements Listener {

    private final Plugin plugin;
    private final CooldownManager cooldown;
    private final SoundService sounds;
    private final FileConfiguration config;

    public DashListener(Plugin plugin, CooldownManager cooldown, SoundService sounds, FileConfiguration config) {
        this.plugin = plugin;
        this.cooldown = cooldown;
        this.sounds = sounds;
        this.config = config;
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        boolean holdingRuin = RuinItemFactory.isRuin(player.getInventory().getItemInMainHand())
                || RuinItemFactory.isRuin(player.getInventory().getItemInOffHand());
        if (!holdingRuin) return;

        event.setCancelled(true); // don't actually swap items - this key is Ruin's ability trigger

        if (cooldown.isOnCooldown(player.getUniqueId())) {
            long secondsLeft = (cooldown.remainingMs(player.getUniqueId()) / 1000) + 1;
            player.sendActionBar(Component.text("Dash on cooldown (" + secondsLeft + "s)", NamedTextColor.RED));
            return;
        }

        dash(player);
    }

    private void dash(Player player) {
        cooldown.trigger(player.getUniqueId());

        double strength = config.getDouble("balance.dash.strength", 1.8);
        int invisTicks = config.getInt("balance.dash.invisibility-duration-ticks", 80);
        int cooldownTicks = config.getInt("balance.dash.cooldown-ticks", 200);

        // Sideways = perpendicular to current facing. The player's camera/look direction is never touched.
        Vector facing = player.getLocation().getDirection().setY(0).normalize();
        Vector sideways = new Vector(-facing.getZ(), 0, facing.getX()).multiply(strength);
        sideways.setY(Math.max(player.getVelocity().getY(), 0.15));
        player.setVelocity(sideways);

        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, invisTicks, 0, false, false, true));

        sounds.playAt(player.getLocation(), "dash_activate", 0.8f, 1.1f);
        sounds.playTo(player, "invisibility_activate", 0.6f, 1.3f);

        spawnTrail(player);
        scheduleCooldownReadyFeedback(player, cooldownTicks);
    }

    private void spawnTrail(Player player) {
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!player.isOnline() || ticks >= 6) {
                    cancel();
                    return;
                }
                Location loc = player.getLocation().add(0, 1.0, 0);
                if (loc.getWorld() != null) {
                    loc.getWorld().spawnParticle(Particle.SMOKE, loc, 6, 0.2, 0.3, 0.2, 0.01);
                    loc.getWorld().spawnParticle(Particle.WHITE_SMOKE, loc, 3, 0.15, 0.2, 0.15, 0.01);
                }
                ticks++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /** One-shot delayed task (not repeating) that pings the player once the cooldown clears. */
    private void scheduleCooldownReadyFeedback(Player player, int cooldownTicks) {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) return;
                sounds.playTo(player, "cooldown_ready", 0.5f, 1.4f);
                player.sendActionBar(Component.text("Dash ready", NamedTextColor.AQUA));
            }
        }.runTaskLater(plugin, cooldownTicks);
    }
}

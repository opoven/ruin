package net.ruinmod.plugin.listeners;

import net.ruinmod.plugin.combat.ChainbindManager;
import net.ruinmod.plugin.combat.StunManager;
import net.ruinmod.plugin.combat.WrathManager;
import net.ruinmod.plugin.hud.ComboBarService;
import net.ruinmod.plugin.item.RuinItemFactory;
import net.ruinmod.plugin.util.SmashDetector;
import net.ruinmod.plugin.util.SoundService;
import org.bukkit.Particle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Everything that happens when Ruin lands (or its wielder takes) a hit. Never touches
 * vanilla smash damage/knockback itself - only reads state (fall distance, on-ground)
 * to classify the hit, and only adds bonus damage through the event's damage modifier
 * (so it composes correctly with armor/enchant calculations already in progress).
 */
public class CombatListener implements Listener {

    private final ChainbindManager chainbind;
    private final WrathManager wrath;
    private final StunManager stun;
    private final ComboBarService comboBar;
    private final SmashDetector smashDetector;
    private final SoundService sounds;
    private final FileConfiguration config;

    public CombatListener(ChainbindManager chainbind, WrathManager wrath, StunManager stun,
                           ComboBarService comboBar, SmashDetector smashDetector,
                           SoundService sounds, FileConfiguration config) {
        this.chainbind = chainbind;
        this.wrath = wrath;
        this.stun = stun;
        this.comboBar = comboBar;
        this.smashDetector = smashDetector;
        this.sounds = sounds;
        this.config = config;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        // --- Rule: taking damage from anything resets your in-progress Chainbind combo. ---
        if (event.getEntity() instanceof Player victim) {
            chainbind.reset(victim.getUniqueId());
            comboBar.refresh(victim);
        }

        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!(event.getEntity() instanceof LivingEntity target)) return;

        ItemStack mainHand = attacker.getInventory().getItemInMainHand();
        if (!RuinItemFactory.isRuin(mainHand)) return;

        boolean smash = smashDetector.isSmash(attacker, event.getCause());
        sounds.playTo(attacker, "normal_hit", 0.4f, smash ? 0.8f : 1.1f);

        if (smash) {
            handleChainbindHit(attacker, target);
        } else {
            handleWrathCombo(attacker);
            applyWrathBonusIfActive(event, attacker, target);
        }

        comboBar.refresh(attacker);
    }

    private void handleChainbindHit(Player attacker, LivingEntity target) {
        int count = chainbind.registerSmashHit(attacker.getUniqueId(), target.getUniqueId());

        if (count < chainbind.hitsRequired()) {
            sounds.playTo(attacker, "chainbind_progress", 0.7f, 1.0f + (count * 0.1f));
            return;
        }

        // Proc.
        int stunTicks = config.getInt("balance.chainbind.stun-duration-ticks", 60);
        stun.applyStun(target, stunTicks);
        sounds.playAt(target.getLocation(), "chainbind_activate", 1.0f, 0.8f);
        if (target.getWorld() != null) {
            target.getWorld().spawnParticle(Particle.EXPLOSION, target.getLocation().add(0, target.getHeight() * 0.5, 0), 1);
            target.getWorld().spawnParticle(Particle.SMOKE, target.getLocation().add(0, target.getHeight() * 0.5, 0),
                    30, 0.4, 0.5, 0.4, 0.05);
            target.getWorld().spawnParticle(Particle.WHITE_SMOKE, target.getLocation().add(0, target.getHeight() * 0.5, 0),
                    30, 0.4, 0.5, 0.4, 0.05);
        }
    }

    private void handleWrathCombo(Player attacker) {
        int count = wrath.registerNormalHit(attacker.getUniqueId());

        if (count < wrath.hitsRequired()) {
            sounds.playTo(attacker, "wrath_combo_charge", 0.7f, 1.0f + (count * 0.15f));
            return;
        }

        // Just activated (registerNormalHit already flipped isActive() on).
        sounds.playTo(attacker, "wrath_combo_complete", 1.0f, 1.0f);
        sounds.playAt(attacker.getLocation(), "wrath_activate", 0.8f, 1.0f);
    }

    private void applyWrathBonusIfActive(EntityDamageByEntityEvent event, Player attacker, LivingEntity target) {
        if (!wrath.isActive(attacker.getUniqueId())) return;

        double multiplier = config.getDouble("balance.wrath.bonus-damage-multiplier", 1.5);
        double base = event.getDamage(EntityDamageEvent.DamageModifier.BASE);
        event.setDamage(EntityDamageEvent.DamageModifier.BASE, base * multiplier);

        int blindTicks = config.getInt("balance.wrath.blindness-duration-ticks", 60);
        target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, blindTicks, 0, false, true, true));

        sounds.playAt(target.getLocation(), "wrath_hit", 0.7f, 1.0f);
        if (target.getWorld() != null) {
            target.getWorld().spawnParticle(Particle.CRIT, target.getLocation().add(0, target.getHeight() * 0.5, 0),
                    12, 0.3, 0.3, 0.3, 0.3);
        }
    }
}

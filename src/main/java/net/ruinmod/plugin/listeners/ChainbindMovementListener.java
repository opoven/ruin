package net.ruinmod.plugin.listeners;

import io.papermc.paper.event.entity.EntityMoveEvent;
import net.ruinmod.plugin.combat.StunManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * Immobilizes Chainbind-stunned entities purely by cancelling movement events - no
 * repeating velocity-zeroing task required. PlayerMoveEvent covers players;
 * Paper's EntityMoveEvent covers everything else (mobs).
 */
public class ChainbindMovementListener implements Listener {

    private final StunManager stun;

    public ChainbindMovementListener(StunManager stun) {
        this.stun = stun;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!stun.isStunned(player.getUniqueId())) return;
        if (event.getTo() == null) return;

        // Allow looking around, block actual repositioning.
        if (event.getFrom().getX() != event.getTo().getX()
                || event.getFrom().getY() != event.getTo().getY()
                || event.getFrom().getZ() != event.getTo().getZ()) {
            event.setTo(event.getFrom());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityMove(EntityMoveEvent event) {
        if (event.getEntity() instanceof Player) return; // handled above
        if (!stun.isStunned(event.getEntity().getUniqueId())) return;
        event.setCancelled(true);
    }
}

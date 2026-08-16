package net.ruinmod.plugin.listeners;

import net.ruinmod.plugin.combat.ChainbindManager;
import net.ruinmod.plugin.combat.CooldownManager;
import net.ruinmod.plugin.combat.StunManager;
import net.ruinmod.plugin.combat.WrathManager;
import net.ruinmod.plugin.hud.ComboBarService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class CleanupListener implements Listener {

    private final ChainbindManager chainbind;
    private final WrathManager wrath;
    private final CooldownManager cooldown;
    private final StunManager stun;
    private final ComboBarService comboBar;

    public CleanupListener(ChainbindManager chainbind, WrathManager wrath, CooldownManager cooldown,
                            StunManager stun, ComboBarService comboBar) {
        this.chainbind = chainbind;
        this.wrath = wrath;
        this.cooldown = cooldown;
        this.stun = stun;
        this.comboBar = comboBar;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        chainbind.cleanup(id);
        wrath.cleanup(id);
        cooldown.cleanup(id);
        stun.cleanup(id);
        comboBar.cleanup(id);
    }
}

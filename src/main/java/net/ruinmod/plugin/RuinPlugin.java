package net.ruinmod.plugin;

import net.ruinmod.plugin.combat.ChainbindManager;
import net.ruinmod.plugin.combat.CooldownManager;
import net.ruinmod.plugin.combat.StunManager;
import net.ruinmod.plugin.combat.WrathManager;
import net.ruinmod.plugin.hud.ComboBarService;
import net.ruinmod.plugin.item.RuinItemFactory;
import net.ruinmod.plugin.listeners.ChainbindMovementListener;
import net.ruinmod.plugin.listeners.CleanupListener;
import net.ruinmod.plugin.listeners.CombatListener;
import net.ruinmod.plugin.listeners.DashListener;
import net.ruinmod.plugin.listeners.FireImmunityListener;
import net.ruinmod.plugin.util.SmashDetector;
import net.ruinmod.plugin.util.SoundService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class RuinPlugin extends JavaPlugin {

    private ChainbindManager chainbindManager;
    private WrathManager wrathManager;
    private CooldownManager cooldownManager;
    private StunManager stunManager;
    private ComboBarService comboBarService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RuinKeys.init(this);

        SoundService sounds = new SoundService(getConfig());
        SmashDetector smashDetector = new SmashDetector(getConfig());

        chainbindManager = new ChainbindManager(getConfig());
        wrathManager = new WrathManager(getConfig());
        cooldownManager = new CooldownManager(getConfig());
        stunManager = new StunManager(this, sounds);
        comboBarService = new ComboBarService(this, chainbindManager, wrathManager);

        getServer().getPluginManager().registerEvents(new CombatListener(
                chainbindManager, wrathManager, stunManager, comboBarService, smashDetector, sounds, getConfig()), this);
        getServer().getPluginManager().registerEvents(new ChainbindMovementListener(stunManager), this);
        getServer().getPluginManager().registerEvents(new DashListener(this, cooldownManager, sounds, getConfig()), this);
        getServer().getPluginManager().registerEvents(new FireImmunityListener(), this);
        getServer().getPluginManager().registerEvents(new CleanupListener(
                chainbindManager, wrathManager, cooldownManager, stunManager, comboBarService), this);

        getLogger().info("Ruin enabled.");
    }

    @Override
    public void onDisable() {
        // All scheduled tasks in this plugin are bounded and self-cancelling
        // (dash trail, stun particles) - nothing to explicitly tear down here.
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("ruin")) return false;

        Player target;
        if (args.length >= 1) {
            target = getServer().getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage("Player not found.");
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage("Console must specify a player: /ruin <player>");
            return true;
        }

        ItemStack ruin = RuinItemFactory.create(getConfig());
        target.getInventory().addItem(ruin);
        sender.sendMessage("Gave Ruin to " + target.getName() + ".");
        return true;
    }
}

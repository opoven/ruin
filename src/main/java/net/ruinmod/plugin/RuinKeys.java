package net.ruinmod.plugin;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Central registry of PersistentDataContainer keys. Ruin is identified purely by
 * the RUIN_ID tag, never by display name, so renaming the item never breaks it and
 * an ordinary /give minecraft:mace is never mistaken for Ruin.
 */
public final class RuinKeys {

    public static NamespacedKey RUIN_ID;
    public static NamespacedKey ATTACK_SPEED_MODIFIER;
    public static NamespacedKey ATTACK_DAMAGE_MODIFIER;

    private RuinKeys() {}

    public static void init(Plugin plugin) {
        RUIN_ID = new NamespacedKey(plugin, "ruin_id");
        ATTACK_SPEED_MODIFIER = new NamespacedKey(plugin, "ruin_attack_speed");
        ATTACK_DAMAGE_MODIFIER = new NamespacedKey(plugin, "ruin_attack_damage");
    }
}

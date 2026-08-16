package net.ruinmod.plugin.item;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.ruinmod.plugin.RuinKeys;
import net.ruinmod.plugin.text.GradientText;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds Ruin: a real {@link Material#MACE} stack carrying a PersistentDataContainer
 * marker, pre-applied enchants, a fully-overridden attribute-modifiers component (so
 * the mace's own default attack speed doesn't stack with ours), and a compact tooltip.
 *
 * Nothing here touches or replaces vanilla mace smash/knockback/fall-damage logic -
 * that's all handled by the server exactly as it is for a plain mace.
 */
public final class RuinItemFactory {

    private RuinItemFactory() {}

    public static ItemStack create(FileConfiguration config) {
        ItemStack stack = new ItemStack(Material.MACE);
        ItemMeta meta = stack.getItemMeta();

        // --- Identity: PDC tag, not display name, is what makes this "Ruin". ---
        meta.getPersistentDataContainer().set(RuinKeys.RUIN_ID, PersistentDataType.BYTE, (byte) 1);

        // --- Name: bold gray -> black gradient. ---
        meta.displayName(GradientText.gradient("Ruin", 0xC8C8C8, 0x0A0A0A, true)
                .decoration(TextDecoration.ITALIC, false));

        // --- Enchantments (pre-applied; ignoreLevelRestriction=true bypasses the
        //     normal "sharpness can't go on a mace" category check). ---
        meta.addEnchant(Enchantment.DENSITY, 4, true);
        meta.addEnchant(Enchantment.SHARPNESS, 5, true);
        meta.addEnchant(Enchantment.WIND_BURST, 1, true);

        // --- Unbreakable. Fire/lava immunity for the dropped item is handled by
        //     FireImmunityListener, since ItemMeta has no direct "fireproof" flag. ---
        meta.setUnbreakable(true);

        // --- Attributes: setAttributeModifiers() REPLACES the item's whole
        //     attribute_modifiers component, so the mace's own built-in (slow) attack
        //     speed modifier is fully superseded rather than stacked with ours. ---
        double attackDamage = config.getDouble("balance.attack-damage", 9.0);
        double finalAttackSpeed = config.getDouble("balance.attack-speed-final", 1.6);
        // Player base generic.attack_speed is 4.0 and base generic.attack_damage is 1.0;
        // ADD_NUMBER modifiers are relative to those bases.
        double attackSpeedModifierAmount = finalAttackSpeed - 4.0;
        double attackDamageModifierAmount = attackDamage - 1.0;

        Multimap<Attribute, AttributeModifier> attributes = ArrayListMultimap.create();
        attributes.put(Attribute.GENERIC_ATTACK_DAMAGE, new AttributeModifier(
                RuinKeys.ATTACK_DAMAGE_MODIFIER, attackDamageModifierAmount,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HAND));
        attributes.put(Attribute.GENERIC_ATTACK_SPEED, new AttributeModifier(
                RuinKeys.ATTACK_SPEED_MODIFIER, attackSpeedModifierAmount,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HAND));
        meta.setAttributeModifiers(attributes);

        // --- Custom model data, for a resource pack override of assets/minecraft/models/item/mace.json ---
        meta.setCustomModelData(config.getInt("item.custom-model-data", 20260816));

        // --- Compact tooltip. ---
        meta.lore(buildTooltip());

        stack.setItemMeta(meta);
        return stack;
    }

    private static List<Component> buildTooltip() {
        List<Component> lore = new ArrayList<>();
        lore.add(line("Density IV \u2022 Sharpness V \u2022 Wind Burst I", NamedTextColor.GRAY));
        lore.add(line("Chainbind: ", NamedTextColor.GRAY, "4 smash hits", NamedTextColor.DARK_PURPLE, " \u2192 3s stun", NamedTextColor.GRAY));
        lore.add(line("Wrath: ", NamedTextColor.GRAY, "3 hits", NamedTextColor.GOLD, " \u2192 10s Auto-Crit + Blind", NamedTextColor.GRAY));
        lore.add(line("Offhand: ", NamedTextColor.GRAY, "dash", NamedTextColor.BLUE, " + 4s invisible (10s cd)", NamedTextColor.GRAY));
        lore.add(line("Unbreakable \u2022 Fireproof", NamedTextColor.DARK_GREEN));
        return lore;
    }

    private static Component line(String text, NamedTextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    private static Component line(String a, NamedTextColor ca, String b, NamedTextColor cb, String c, NamedTextColor cc) {
        return Component.text(a, ca).append(Component.text(b, cb)).append(Component.text(c, cc))
                .decoration(TextDecoration.ITALIC, false);
    }

    /** True if the stack is Ruin (checked by PDC tag, never by name/lore). */
    public static boolean isRuin(ItemStack stack) {
        if (stack == null || stack.getType() != Material.MACE || !stack.hasItemMeta()) return false;
        ItemMeta meta = stack.getItemMeta();
        Byte tag = meta.getPersistentDataContainer().get(RuinKeys.RUIN_ID, PersistentDataType.BYTE);
        return tag != null && tag == (byte) 1;
    }
}

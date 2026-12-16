package me.sandbox;

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.ShieldMeta;
import org.bukkit.potion.PotionType;

public final class Kit {
    private Kit() {}

    public static void give(Player player) {
        PlayerInventory inv = player.getInventory();
        inv.clear();

        inv.setHelmet(gear(Material.NETHERITE_HELMET, Enchantment.PROTECTION, 4,
                Enchantment.RESPIRATION, 3, Enchantment.AQUA_AFFINITY, 1));
        inv.setChestplate(gear(Material.NETHERITE_CHESTPLATE, Enchantment.PROTECTION, 4));
        inv.setLeggings(gear(Material.NETHERITE_LEGGINGS, Enchantment.BLAST_PROTECTION, 4,
                Enchantment.SWIFT_SNEAK, 3));
        inv.setBoots(gear(Material.NETHERITE_BOOTS, Enchantment.PROTECTION, 4,
                Enchantment.FEATHER_FALLING, 4, Enchantment.DEPTH_STRIDER, 3));
        inv.setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING));

        // Hotbar
        inv.setItem(0, gear(Material.NETHERITE_SWORD, Enchantment.SHARPNESS, 5,
                Enchantment.SWEEPING_EDGE, 3));
        inv.setItem(1, new ItemStack(Material.OBSIDIAN, 64));
        inv.setItem(2, new ItemStack(Material.END_CRYSTAL, 64));
        inv.setItem(3, new ItemStack(Material.ENDER_PEARL, 16));
        inv.setItem(4, new ItemStack(Material.GOLDEN_APPLE, 64));
        inv.setItem(5, new ItemStack(Material.TOTEM_OF_UNDYING));
        inv.setItem(6, gear(Material.NETHERITE_PICKAXE, Enchantment.EFFICIENCY, 5));
        inv.setItem(7, new ItemStack(Material.RESPAWN_ANCHOR, 64));
        inv.setItem(8, new ItemStack(Material.GLOWSTONE, 64));

        // Three inventory rows: slots 9, 18, 27 start each row
        for (int row = 9; row <= 27; row += 9) {
            for (int slot = row + 2; slot <= row + 5; slot++) {
                inv.setItem(slot, new ItemStack(Material.TOTEM_OF_UNDYING));
            }
            inv.setItem(row + 8, new ItemStack(Material.EXPERIENCE_BOTTLE, 64));
        }
        for (int slot : new int[] {9, 10, 18, 19}) {
            inv.setItem(slot, new ItemStack(Material.ENDER_PEARL, 16));
        }
        inv.setItem(15, potion(Material.SPLASH_POTION, PotionType.STRONG_STRENGTH, 1));
        inv.setItem(16, potion(Material.SPLASH_POTION, PotionType.STRONG_SWIFTNESS, 1));
        inv.setItem(24, shield());
        inv.setItem(25, gear(Material.NETHERITE_AXE, Enchantment.SHARPNESS, 5,
                Enchantment.EFFICIENCY, 5));
        inv.setItem(27, new ItemStack(Material.OBSIDIAN, 64));
        inv.setItem(28, new ItemStack(Material.END_CRYSTAL, 64));
        inv.setItem(33, potion(Material.TIPPED_ARROW, PotionType.SLOW_FALLING, 64));
        inv.setItem(34, gear(Material.CROSSBOW, Enchantment.QUICK_CHARGE, 3));
    }

    /** Every gear piece also gets Unbreaking III and Mending. */
    private static ItemStack gear(Material type, Object... enchants) {
        ItemStack item = new ItemStack(type);
        for (int i = 0; i < enchants.length; i += 2) {
            item.addUnsafeEnchantment((Enchantment) enchants[i], (Integer) enchants[i + 1]);
        }
        item.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);
        item.addUnsafeEnchantment(Enchantment.MENDING, 1);
        return item;
    }

    private static ItemStack potion(Material type, PotionType effect, int amount) {
        ItemStack item = new ItemStack(type, amount);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setBasePotionType(effect);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack shield() {
        ItemStack item = gear(Material.SHIELD);
        ShieldMeta meta = (ShieldMeta) item.getItemMeta();
        meta.setBaseColor(DyeColor.GREEN);
        item.setItemMeta(meta);
        return item;
    }
}

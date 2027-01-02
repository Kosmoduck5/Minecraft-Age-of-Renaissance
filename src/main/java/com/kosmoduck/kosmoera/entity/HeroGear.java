package com.kosmoduck.kosmoera.entity;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Снаряжение героев через 15 лет: у каждого свой стиль ветерана. */
public final class HeroGear {
    private HeroGear() {}

    public static void equip(HeroEntity hero) {
        switch (hero.getHero()) {
            case STEVE -> {
                armor(hero, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Enchantments.ALL_DAMAGE_PROTECTION, 3);
                hold(hero, EquipmentSlot.MAINHAND, Items.DIAMOND_PICKAXE, Enchantments.BLOCK_EFFICIENCY, 5);
            }
            case ALEX -> {
                armor(hero, null, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Enchantments.PROJECTILE_PROTECTION, 2);
                hold(hero, EquipmentSlot.MAINHAND, Items.BOW, Enchantments.POWER_ARROWS, 5);
            }
            case ARI -> {
                armor(hero, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Enchantments.ALL_DAMAGE_PROTECTION, 4);
                hold(hero, EquipmentSlot.MAINHAND, Items.NETHERITE_AXE, Enchantments.SHARPNESS, 5);
                hold(hero, EquipmentSlot.OFFHAND, Items.SHIELD, Enchantments.UNBREAKING, 3);
            }
            case NOOR -> {
                armor(hero, null, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Enchantments.BLAST_PROTECTION, 3);
                hold(hero, EquipmentSlot.MAINHAND, Items.CROSSBOW, Enchantments.QUICK_CHARGE, 3);
            }
            case SUNNY -> {
                armor(hero, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Enchantments.ALL_DAMAGE_PROTECTION, 4);
                hold(hero, EquipmentSlot.MAINHAND, Items.IRON_HOE, Enchantments.UNBREAKING, 3);
            }
            case EFE -> {
                armor(hero, null, null, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Enchantments.FALL_PROTECTION, 3);
                hold(hero, EquipmentSlot.CHEST, Items.ELYTRA, Enchantments.UNBREAKING, 3);
                hold(hero, EquipmentSlot.MAINHAND, Items.DIAMOND_SWORD, Enchantments.SHARPNESS, 4);
                hero.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.COMPASS));
            }
            case MAKENA -> {
                armor(hero, null, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS, Enchantments.ALL_DAMAGE_PROTECTION, 4);
                hero.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.ENCHANTED_BOOK));
            }
            case ZURI -> {
                armor(hero, Items.TURTLE_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Enchantments.RESPIRATION, 3);
                hold(hero, EquipmentSlot.MAINHAND, Items.TRIDENT, Enchantments.LOYALTY, 3);
            }
            case KAI -> {
                armor(hero, null, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Enchantments.ALL_DAMAGE_PROTECTION, 2);
                hold(hero, EquipmentSlot.MAINHAND, Items.FISHING_ROD, Enchantments.FISHING_LUCK, 3);
                hold(hero, EquipmentSlot.OFFHAND, Items.TRIDENT, Enchantments.LOYALTY, 2);
            }
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) hero.setDropChance(slot, 0F);
    }

    private static void armor(HeroEntity hero, Item head, Item chest, Item legs, Item feet, Enchantment magic, int level) {
        Item[] items = {head, chest, legs, feet};
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < items.length; i++) {
            if (items[i] != null) hold(hero, slots[i], items[i], magic, level);
        }
    }

    private static void hold(HeroEntity hero, EquipmentSlot slot, Item item, Enchantment magic, int level) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(magic, level);
        hero.setItemSlot(slot, stack);
    }
}

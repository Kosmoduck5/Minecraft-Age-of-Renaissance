package com.kosmoduck.kosmoera.veteran;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Стартовое снаряжение ветерана. Ничего уже надетого не заменяет. */
public final class VeteranKit {
    private VeteranKit() {}

    public static void give(ServerPlayer player) {
        equip(player, EquipmentSlot.HEAD, Items.DIAMOND_HELMET, "helmet");
        equip(player, EquipmentSlot.CHEST, Items.NETHERITE_CHESTPLATE, "chestplate");
        equip(player, EquipmentSlot.LEGS, Items.DIAMOND_LEGGINGS, "leggings");
        equip(player, EquipmentSlot.FEET, Items.DIAMOND_BOOTS, "boots");
        add(player, named(Items.DIAMOND_SWORD, "sword"));
        add(player, named(Items.DIAMOND_PICKAXE, "pickaxe"));
        player.inventoryMenu.broadcastChanges();
    }

    private static ItemStack named(Item item, String key) {
        ItemStack stack = new ItemStack(item);
        stack.setHoverName(Component.translatable("item.kosmoera.veteran_" + key)
                .withStyle(s -> s.withItalic(false).withColor(0x8FE3FF)));
        return stack;
    }

    private static void equip(ServerPlayer player, EquipmentSlot slot, Item item, String key) {
        ItemStack stack = named(item, key);
        if (player.getItemBySlot(slot).isEmpty()) player.setItemSlot(slot, stack);
        else add(player, stack);
    }

    private static void add(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}

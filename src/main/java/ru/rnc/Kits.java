package ru.rnc;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Kits {
    public static void give(ServerPlayer p, Role role) {
        switch (role) {
            case ASSASSIN -> {
                wear(p, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
                item(p, sword("iron_sai", Items.IRON_SWORD), 1);
            }
            case WARRIOR -> {
                wear(p, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS);
                item(p, sword("iron_longsword", Items.IRON_SWORD), 1);
                item(p, Items.SHIELD, 1);
            }
            case BERSERKER -> {
                wear(p, null, Items.LEATHER_CHESTPLATE, null, null);
                item(p, sword("iron_greataxe", Items.IRON_AXE), 1);
            }
            case ARCHER -> {
                wear(p, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
                item(p, Items.BOW, 1);
                item(p, Items.ARROW, 64);
            }
            case PALADIN -> {
                wear(p, null, Items.IRON_CHESTPLATE, null, null);
                item(p, sword("iron_claymore", Items.IRON_SWORD), 1);
                item(p, Items.SHIELD, 1);
            }
            case MAGE -> {
                wear(p, Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, null, null);
                item(p, Items.BLAZE_ROD, 1);
                item(p, Items.GOLDEN_SWORD, 1);
            }
            case NECROMANCER -> {
                wear(p, null, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, null);
                item(p, Items.STONE_HOE, 1);
                item(p, Items.IRON_SWORD, 1);
            }
            default -> item(p, Items.STONE_SWORD, 1); // расы получают простой набор
        }
        // Нежити нужен шлем, иначе она сгорит сразу после появления
        if ((role == Role.UNDEAD || role == Role.VAMPIRE)
                && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        }
        item(p, Items.BREAD, 8);
    }

    // Если Simply Swords не установлен, выдаётся обычный предмет
    private static Item sword(String name, Item fallback) {
        return BuiltInRegistries.ITEM
                .getOptional(ResourceLocation.fromNamespaceAndPath("simplyswords", name))
                .orElse(fallback);
    }

    private static void item(ServerPlayer p, Item item, int count) {
        p.getInventory().placeItemBackInInventory(new ItemStack(item, count));
    }

    private static void wear(ServerPlayer p, Item head, Item chest, Item legs, Item feet) {
        put(p, EquipmentSlot.HEAD, head);
        put(p, EquipmentSlot.CHEST, chest);
        put(p, EquipmentSlot.LEGS, legs);
        put(p, EquipmentSlot.FEET, feet);
    }

    private static void put(ServerPlayer p, EquipmentSlot slot, Item item) {
        if (item == null) return;
        if (p.getItemBySlot(slot).isEmpty()) p.setItemSlot(slot, new ItemStack(item));
        else item(p, item, 1);
    }
}

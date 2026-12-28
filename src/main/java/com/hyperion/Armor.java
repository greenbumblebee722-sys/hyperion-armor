package com.hyperion;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public enum Armor {
    HELMET("Helmet", Items.NETHERITE_HELMET, EquipmentSlot.HEAD, "Titan's Crown",
        "Permanent Strength II.", "Anything a villager sells costs you 1 emerald."),
    CHESTPLATE("Chestplate", Items.NETHERITE_CHESTPLATE, EquipmentSlot.CHEST, "Bulwark",
        "Permanent Resistance I.", "Raises your max health to 20 hearts."),
    LEGGINGS("Leggings", Items.NETHERITE_LEGGINGS, EquipmentSlot.LEGS, "Sunforged",
        "Permanent Fire Resistance.", "Attackers have a 4% chance to be blinded."),
    BOOTS("Boots", Items.NETHERITE_BOOTS, EquipmentSlot.FEET, "Skystep",
        "Permanent Speed II.", "Jump in mid-air to double jump. (1s)");

    public final String title;
    private final Item item;
    private final EquipmentSlot slot;
    private final String ability;
    private final String[] text;

    Armor(String title, Item item, EquipmentSlot slot, String ability, String... text) {
        this.title = title; this.item = item; this.slot = slot; this.ability = ability; this.text = text;
    }

    public String id() { return name().toLowerCase(); }

    public static boolean isHyperion(ItemStack s) {
        return !s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr("hyperion", "").isEmpty();
    }

    public boolean worn(Player p) {
        return p.getItemBySlot(slot).getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
            .copyTag().getStringOr("hyperion", "").equals(id());
    }

    public static boolean fullSet(Player p) {
        for (Armor a : values()) if (!a.worn(p)) return false;
        return true;
    }

    private static Component line(String s, ChatFormatting c) {
        return Component.literal(s).withStyle(st -> st.withColor(c).withItalic(false));
    }

    private static void ench(MinecraftServer server, ItemStack s, ResourceKey<Enchantment> key, int level) {
        s.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key), level);
    }

    public ItemStack create(MinecraftServer server) {
        ItemStack s = new ItemStack(item);
        CompoundTag tag = new CompoundTag();
        tag.putString("hyperion", id());
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        s.set(DataComponents.CUSTOM_NAME, line("Hyperion " + title, ChatFormatting.GOLD));
        s.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        s.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("hyperion", id()));
        s.set(DataComponents.EQUIPPABLE, Equippable.builder(slot)
            .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath("hyperion", "hyperion")))
            .setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE)
            .build());

        List<Component> lore = new ArrayList<>();
        lore.add(line("UNIQUE ARTIFACT", ChatFormatting.DARK_GRAY));
        lore.add(Component.empty());
        lore.add(line("Only one piece exists on the entire server.", ChatFormatting.GRAY));
        lore.add(line("Drops upon death, cannot be stored in EC.", ChatFormatting.GRAY));
        lore.add(Component.empty());
        lore.add(line("\u25aa " + ability, ChatFormatting.GOLD));
        for (String t : text) lore.add(line(t, ChatFormatting.GRAY));
        lore.add(Component.empty());
        lore.add(line("\u25aa Solar Flare - FULL SET", ChatFormatting.GOLD));
        lore.add(line("Sneak and press swap hands to fire a beam", ChatFormatting.GRAY));
        lore.add(line("of sunlight for 4 hearts. (10s)", ChatFormatting.GRAY));
        s.set(DataComponents.LORE, new ItemLore(lore));

        ench(server, s, Enchantments.PROTECTION, 4);
        ench(server, s, Enchantments.UNBREAKING, 3);
        ench(server, s, Enchantments.MENDING, 1);
        if (this == HELMET) {
            ench(server, s, Enchantments.RESPIRATION, 3);
            ench(server, s, Enchantments.AQUA_AFFINITY, 1);
        }
        if (this == LEGGINGS) ench(server, s, Enchantments.SWIFT_SNEAK, 3);
        return s;
    }
}

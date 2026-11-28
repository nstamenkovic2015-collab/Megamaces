package com.megamaces;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Function;

public final class ModItems {

    private ModItems() {}

    public static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties settings) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MegaMaces.MOD_ID, name));
        T item = factory.apply(settings.setId(key));
        Registry.register(BuiltInRegistries.ITEM, key, item);
        return item;
    }

    // vanilla mace: 6 damage. Titan hits a lot harder.
    public static final Item TITAN_MACE = register("titan_mace", MegaMaceItem.Titan::new,
            new Item.Properties().rarity(Rarity.EPIC).durability(2500).fireResistant().enchantable(15)
                    .attributes(MegaMaceItem.attrs(10.0, -3.2)));

    public static final Item DETONATOR_MACE = register("detonator_mace", MegaMaceItem.Detonator::new,
            new Item.Properties().rarity(Rarity.EPIC).durability(1500).fireResistant().enchantable(15)
                    .attributes(MegaMaceItem.attrs(7.0, -3.3)));

    public static final Item TNT_MACE = register("tnt_mace", MegaMaceItem.Tnt::new,
            new Item.Properties().rarity(Rarity.EPIC).durability(1000).enchantable(15)
                    .attributes(MegaMaceItem.attrs(6.0, -3.4)));

    public static final Item NUKE_MACE = register("nuke_mace", NukeMaceItem::new,
            new Item.Properties().rarity(Rarity.EPIC).durability(1000).enchantable(15)
                    .attributes(MegaMaceItem.attrs(6.0, -3.4)));

    // 1,000 / 10,000 / 100,000 TNT (delivered in waves so the game survives)
    public static final Item MEGA_NUKE_MACE = register("mega_nuke_mace",
            p -> new BarrageMaceItem(p, 1_000, 12, 400, "MEGA NUKE"),
            new Item.Properties().rarity(Rarity.EPIC).durability(1000).enchantable(15)
                    .attributes(MegaMaceItem.attrs(6.0, -3.4)));

    public static final Item GIGA_NUKE_MACE = register("giga_nuke_mace",
            p -> new BarrageMaceItem(p, 10_000, 30, 1200, "GIGA NUKE"),
            new Item.Properties().rarity(Rarity.EPIC).durability(1000).enchantable(15)
                    .attributes(MegaMaceItem.attrs(6.0, -3.4)));

    public static final Item OMEGA_NUKE_MACE = register("omega_nuke_mace",
            p -> new BarrageMaceItem(p, 100_000, 60, 3000, "OMEGA NUKE"),
            new Item.Properties().rarity(Rarity.EPIC).durability(1000).enchantable(15)
                    .attributes(MegaMaceItem.attrs(6.0, -3.4)));

    public static void initialize() {
        AttackEntityCallback.EVENT.register(NukeMaceItem::onAttack);
        AttackEntityCallback.EVENT.register(BarrageMaceItem::onAttack);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(group -> {
            group.accept(TITAN_MACE);
            group.accept(DETONATOR_MACE);
            group.accept(TNT_MACE);
            group.accept(NUKE_MACE);
            group.accept(MEGA_NUKE_MACE);
            group.accept(GIGA_NUKE_MACE);
            group.accept(OMEGA_NUKE_MACE);
        });
    }
}

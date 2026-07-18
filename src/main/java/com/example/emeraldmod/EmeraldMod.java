package com.example.emeraldmod;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Map;

@Mod(EmeraldMod.MODID)
public class EmeraldMod {
    // The mod id — must match the "mod_id" property in gradle.properties and the assets/data namespace.
    public static final String MODID = "emeraldmod";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // Deferred registers for this mod's items and armor materials, all under the "emeraldmod" namespace.
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MODID);

    // ── Emerald tool set — all share EmeraldTier.EMERALD ──
    public static final DeferredItem<Item> EMERALD_SWORD = ITEMS.register("emerald_sword",
            () -> new SwordItem(EmeraldTier.EMERALD, new Item.Properties()));
    public static final DeferredItem<Item> EMERALD_PICKAXE = ITEMS.register("emerald_pickaxe",
            () -> new PickaxeItem(EmeraldTier.EMERALD, new Item.Properties()));
    public static final DeferredItem<Item> EMERALD_AXE = ITEMS.register("emerald_axe",
            () -> new AxeItem(EmeraldTier.EMERALD, new Item.Properties()));
    public static final DeferredItem<Item> EMERALD_SHOVEL = ITEMS.register("emerald_shovel",
            () -> new ShovelItem(EmeraldTier.EMERALD, new Item.Properties()));
    public static final DeferredItem<Item> EMERALD_HOE = ITEMS.register("emerald_hoe",
            () -> new HoeItem(EmeraldTier.EMERALD, new Item.Properties()));

    // ── Emerald armor set ──
    // Armor material defining protection, enchantability, equip sound, repair item and the worn-armor texture layers.
    // Defense values match diamond (helmet 3, chestplate 8, leggings 6, boots 3) but toughness edges it out (diamond is 2.0).
    public static final Holder<ArmorMaterial> EMERALD_ARMOR_MATERIAL = ARMOR_MATERIALS.register("emerald",
            () -> new ArmorMaterial(
                    Map.of(
                            ArmorItem.Type.HELMET, 3,
                            ArmorItem.Type.CHESTPLATE, 8,
                            ArmorItem.Type.LEGGINGS, 6,
                            ArmorItem.Type.BOOTS, 3,
                            ArmorItem.Type.BODY, 11),
                    22, // enchantment value — very enchantable, matching the tools
                    SoundEvents.ARMOR_EQUIP_DIAMOND,
                    () -> Ingredient.of(Items.EMERALD),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(MODID, "emerald"))),
                    3.0F, // toughness — diamond is 2.0
                    0.0F)); // knockback resistance

    // Durability factor 37 (netherite-level); each slot multiplies it by its own base value.
    public static final DeferredItem<ArmorItem> EMERALD_HELMET = ITEMS.register("emerald_helmet",
            () -> new ArmorItem(EMERALD_ARMOR_MATERIAL, ArmorItem.Type.HELMET,
                    new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(37))));
    public static final DeferredItem<ArmorItem> EMERALD_CHESTPLATE = ITEMS.register("emerald_chestplate",
            () -> new ArmorItem(EMERALD_ARMOR_MATERIAL, ArmorItem.Type.CHESTPLATE,
                    new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(37))));
    public static final DeferredItem<ArmorItem> EMERALD_LEGGINGS = ITEMS.register("emerald_leggings",
            () -> new ArmorItem(EMERALD_ARMOR_MATERIAL, ArmorItem.Type.LEGGINGS,
                    new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(37))));
    public static final DeferredItem<ArmorItem> EMERALD_BOOTS = ITEMS.register("emerald_boots",
            () -> new ArmorItem(EMERALD_ARMOR_MATERIAL, ArmorItem.Type.BOOTS,
                    new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(37))));

    // FML will recognize IEventBus and ModContainer parameter types and pass them in automatically.
    public EmeraldMod(IEventBus modEventBus, ModContainer modContainer) {
        // Register the deferred registers to the mod event bus so items and armor materials get registered.
        ITEMS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);

        // Place this mod's items into the appropriate vanilla creative tabs.
        modEventBus.addListener(this::addCreative);
    }

    // Add the emerald gear to the vanilla creative tabs, mirroring where diamond gear appears.
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(EMERALD_PICKAXE);
            event.accept(EMERALD_AXE);
            event.accept(EMERALD_SHOVEL);
            event.accept(EMERALD_HOE);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(EMERALD_SWORD);
            event.accept(EMERALD_AXE);
            event.accept(EMERALD_HELMET);
            event.accept(EMERALD_CHESTPLATE);
            event.accept(EMERALD_LEGGINGS);
            event.accept(EMERALD_BOOTS);
        }
    }
}

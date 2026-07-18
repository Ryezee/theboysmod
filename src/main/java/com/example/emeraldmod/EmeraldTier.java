package com.example.emeraldmod;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

public class EmeraldTier implements Tier {
    public static final Tier EMERALD = new EmeraldTier();

    @Override
    public int getUses() {
        return 1800; // durability — diamond is 1561, so slightly tougher
    }

    @Override
    public float getSpeed() {
        return 9.0F; // mining speed — diamond is 8.0, iron is 6.0
    }

    @Override
    public float getAttackDamageBonus() {
        return 3.5F; // diamond is 3.0, iron is 2.0
    }

    @Override
    public net.minecraft.tags.TagKey<Block> getIncorrectBlocksForDrops() {
        return BlockTags.INCORRECT_FOR_DIAMOND_TOOL; // mines everything diamond can
    }

    @Override
    public int getEnchantmentValue() {
        return 22; // gold is 22 (very enchantable), diamond is 10
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(Items.EMERALD); // repair with emeralds in an anvil
    }
}
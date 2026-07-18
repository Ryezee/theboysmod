package com.example.nightmod;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(NightMod.MODID)
public class NightMod {
    // The mod id — must match the "mod_id" in build.gradle and the assets/data namespace.
    public static final String MODID = "nightmod";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // Deferred register for this mod's items, ready for night-time content.
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public NightMod(IEventBus modEventBus, ModContainer modContainer) {
        // Register the deferred registers to the mod event bus.
        ITEMS.register(modEventBus);

        LOGGER.info("Night Mod loaded");
    }
}

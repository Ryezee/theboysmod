package com.example.nightmod.mixin;

import com.example.nightmod.NightMod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.dimension.DimensionType;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Darker nights" — makes night-time ambient light much lower than vanilla and
 * removes the minimum ambient floor so caves are pitch black, while leaving
 * block light (torches, lanterns, glowstone) completely untouched.
 *
 * This is a Mixin because NeoForge 21.1.x exposes no lightmap event; the client
 * builds its lightmap in {@link LightTexture#updateLightTexture(float)} and we
 * modify two specific values inside it. The mixin is registered under the
 * "client" list in nightmod.mixins.json, so it is only ever applied on the
 * physical client — never on a dedicated server.
 */
@Mixin(LightTexture.class)
public class LightTextureMixin {

    /**
     * ABOVE-GROUND knob: the sky-light multiplier at the deepest point of night.
     * 0.0 = pitch black surface at midnight, 1.0 = vanilla night brightness.
     * Lower = darker nights outdoors. (Daytime is always left untouched.)
     */
    @Unique
    private static final float NIGHT_SKY_FLOOR = 0.0F;

    /**
     * UNDERGROUND knob: how much of vanilla's minimum ambient "floor" to keep.
     * 0.0 = pitch black caves, 1.0 = vanilla. This is independent of the sky
     * floor above, so caves can be tuned separately from surface nights.
     */
    @Unique
    private static final float CAVE_AMBIENT = 0.0F;

    // getSkyDarken() returns f * 0.8 + 0.2, i.e. 1.0 in full day down to 0.2 at
    // deepest night. Dividing (1 - dayFactor) by this span normalizes "nightness"
    // to a clean 0.0 (day) .. 1.0 (deep night) range.
    @Unique
    private static final float SKY_DARKEN_SPAN = 0.8F;

    // The client instance, borrowed from LightTexture so we can read the current
    // day/night state of the world the player is in.
    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private static boolean nightmod$loggedOnce = false;

    /**
     * Phase 1 marker: fires the first time the lightmap is rebuilt, so we can
     * confirm from the log that the hook is actually installed and running.
     */
    @Inject(method = "updateLightTexture", at = @At("HEAD"))
    private void nightmod$onUpdateLightTexture(float partialTick, CallbackInfo ci) {
        if (!nightmod$loggedOnce) {
            nightmod$loggedOnce = true;
            NightMod.LOGGER.info("[nightmod] Darker-nights lightmap hook active (nightSkyFloor={}, caveAmbient={})",
                    NIGHT_SKY_FLOOR, CAVE_AMBIENT);
        }
    }

    /**
     * Darken the SKY-light contribution at night.
     *
     * In updateLightTexture, LightTexture.getBrightness(dim, light) is called
     * twice per pixel: first for sky light (ordinal 0), then for block light
     * (ordinal 1). We redirect ONLY the first call, so block light — and thus
     * every torch/lantern/glowstone — keeps its exact vanilla brightness.
     *
     * getSkyDarken(1.0) is the world's current sky-brightness factor: ~1.0 in
     * full daytime, dropping to ~0.2 at night. We turn that into a 0..1 nightness
     * and scale the sky brightness toward NIGHT_SKY_FLOOR at deep night. Because
     * nightness is 0 during the day, daytime is left visually unchanged; only as
     * night falls does the multiplier shrink and the surface go dark.
     */
    @Redirect(
        method = "updateLightTexture",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LightTexture;getBrightness(Lnet/minecraft/world/level/dimension/DimensionType;I)F",
            ordinal = 0
        )
    )
    private float nightmod$darkenSkyLight(DimensionType dimensionType, int skyLight) {
        float base = LightTexture.getBrightness(dimensionType, skyLight);
        ClientLevel level = this.minecraft.level;
        if (level == null) {
            return base;
        }
        float dayFactor = level.getSkyDarken(1.0F); // 1.0 full day .. 0.2 deep night
        // Normalize to 0.0 (day) .. 1.0 (deep night).
        float nightness = Mth.clamp((1.0F - dayFactor) / SKY_DARKEN_SPAN, 0.0F, 1.0F);
        // Mth.lerp(t, a, b) = a + t*(b-a). Day (nightness 0) => 1.0, no change;
        // deep night (nightness 1) => NIGHT_SKY_FLOOR, our target darkness.
        float scale = Mth.lerp(nightness, 1.0F, NIGHT_SKY_FLOOR);
        return base * scale;
    }

    /**
     * Remove the minimum ambient "floor".
     *
     * Vanilla nudges every lightmap pixel 4% toward grey (lerp to 0.75 by 0.04F),
     * which is why unlit caves are dark-grey rather than truly black. We scale
     * that 0.04F down to CAVE_AMBIENT of its original strength, so with the
     * default the floor nearly vanishes and sky-light-0 areas become effectively
     * pitch black — leaving placed block light as the only thing that lights a cave.
     */
    @ModifyConstant(method = "updateLightTexture", constant = @Constant(floatValue = 0.04F))
    private float nightmod$reduceAmbientFloor(float original) {
        return original * CAVE_AMBIENT;
    }
}

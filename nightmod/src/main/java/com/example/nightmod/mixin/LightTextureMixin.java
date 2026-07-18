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
     * The single tunable knob. 0.0 = vanilla lighting, 1.0 = pitch black nights
     * and caves. Values around 0.7–0.85 give "genuinely dark but still navigable
     * by silhouette" nights. Change this one number to adjust how dark it gets.
     */
    @Unique
    private static final float NIGHT_DARKNESS = 0.75F;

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
            NightMod.LOGGER.info("[nightmod] Darker-nights lightmap hook active (NIGHT_DARKNESS={})", NIGHT_DARKNESS);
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
     * full daytime, dropping to ~0.2 at night. We scale the sky brightness
     * toward that factor, weighted by NIGHT_DARKNESS. Because the factor is 1.0
     * during the day, daytime is left visually unchanged; only as night falls
     * does the multiplier shrink and the world go dark.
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
        float dayFactor = level.getSkyDarken(1.0F); // ~1.0 day, ~0.2 night
        // Mth.lerp(t, a, b) = a + t*(b-a). At day (dayFactor==1) this is 1.0 → no change.
        float scale = Mth.lerp(NIGHT_DARKNESS, 1.0F, dayFactor);
        return base * scale;
    }

    /**
     * Remove the minimum ambient "floor".
     *
     * Vanilla nudges every lightmap pixel 4% toward grey (lerp to 0.75 by 0.04F),
     * which is why unlit caves are dark-grey rather than truly black. We scale
     * that 0.04F down by NIGHT_DARKNESS, so with the default the floor nearly
     * vanishes and sky-light-0 areas become effectively pitch black — leaving
     * placed block light as the only thing that lights a cave.
     */
    @ModifyConstant(method = "updateLightTexture", constant = @Constant(floatValue = 0.04F))
    private float nightmod$reduceAmbientFloor(float original) {
        return original * (1.0F - NIGHT_DARKNESS);
    }
}

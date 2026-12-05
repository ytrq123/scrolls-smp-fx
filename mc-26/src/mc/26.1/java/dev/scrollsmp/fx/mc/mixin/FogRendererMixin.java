package dev.scrollsmp.fx.mc.mixin;

import dev.scrollsmp.fx.mc.render.FxRender;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @Inject(method = "computeFogColor", at = @At("RETURN"), require = 0)
    private void scrollsfx$fog(Camera camera, float partialTicks, ClientLevel level, int renderDistance,
                               float darkenWorldAmount, Vector4f dest, CallbackInfo ci) {
        FxRender.fogColor(dest);
    }
}

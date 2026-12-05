package dev.scrollsmp.fx.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.scrollsmp.fx.mc.render.FxRender;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @ModifyExpressionValue(method = "setupFog", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/fog/FogRenderer;computeFogColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IF)Lorg/joml/Vector4f;"))
    private Vector4f scrollsfx$fog(Vector4f color) {
        FxRender.fogColor(color);
        return color;
    }
}

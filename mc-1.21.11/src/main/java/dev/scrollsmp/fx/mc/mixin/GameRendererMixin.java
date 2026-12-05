package dev.scrollsmp.fx.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.scrollsmp.fx.mc.render.FxRender;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void scrollsfx$begin(DeltaTracker deltaTracker, CallbackInfo ci) {
        FxRender.beginFrame();
    }

    @WrapOperation(method = "renderLevel", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V"))
    private void scrollsfx$level(LevelRenderer levelRenderer, GraphicsResourceAllocator allocator, DeltaTracker delta,
                                 boolean outline, Camera camera, Matrix4f view, Matrix4f projection, Matrix4f cull,
                                 GpuBufferSlice fog, Vector4f fogColor, boolean sky, Operation<Void> original) {
        FxRender.levelMatrices(view, projection);
        original.call(levelRenderer, allocator, delta, outline, camera, view, projection, cull, fog, fogColor, sky);
        FxRender.afterLevel();
    }

    @Inject(method = "renderLevel", at = @At("TAIL"), require = 0)
    private void scrollsfx$afterHand(DeltaTracker deltaTracker, CallbackInfo ci) {
        FxRender.afterHand();
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void scrollsfx$fov(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
        if (useFovSetting) {
            float k = FxRender.fovScale();
            if (k != 1f) {
                cir.setReturnValue(cir.getReturnValue() * k);
            }
        }
    }
}

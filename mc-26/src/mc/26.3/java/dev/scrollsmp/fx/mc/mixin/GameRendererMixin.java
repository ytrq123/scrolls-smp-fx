package dev.scrollsmp.fx.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.scrollsmp.fx.mc.render.FxRender;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void scrollsfx$begin(CallbackInfo ci) {
        FxRender.beginFrame();
    }

    @WrapOperation(method = "renderLevel", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;render(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V"))
    private void scrollsfx$level(LevelRenderer levelRenderer, GraphicsResourceAllocator allocator, boolean outline,
                                 CameraRenderState camera, GpuBufferSlice fog, Vector4f fogColor, boolean sky,
                                 boolean consistentDepth, Operation<Void> original) {
        FxRender.levelMatrices(camera.viewRotationMatrix, camera.projectionMatrix);
        original.call(levelRenderer, allocator, outline, camera, fog, fogColor, sky, consistentDepth);
        FxRender.afterLevel();
    }
}

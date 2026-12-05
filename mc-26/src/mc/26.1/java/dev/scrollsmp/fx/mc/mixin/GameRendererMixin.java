package dev.scrollsmp.fx.mc.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.scrollsmp.fx.mc.render.FxRender;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4fc;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
    private void scrollsfx$begin(DeltaTracker deltaTracker, CallbackInfo ci) {
        FxRender.beginFrame();
    }

    @WrapOperation(method = "renderLevel", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZLnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;)V"))
    private void scrollsfx$level(LevelRenderer levelRenderer, GraphicsResourceAllocator allocator, DeltaTracker delta,
                                 boolean outline, CameraRenderState camera, Matrix4fc view, GpuBufferSlice fog,
                                 Vector4f fogColor, boolean sky, ChunkSectionsToRender sections,
                                 Operation<Void> original) {
        FxRender.levelMatrices(camera.viewRotationMatrix, camera.projectionMatrix);
        original.call(levelRenderer, allocator, delta, outline, camera, view, fog, fogColor, sky, sections);
        FxRender.afterLevel();
    }

    @Inject(method = "renderLevel", at = @At("TAIL"), require = 0)
    private void scrollsfx$afterHand(DeltaTracker deltaTracker, CallbackInfo ci) {
        FxRender.afterHand();
    }
}

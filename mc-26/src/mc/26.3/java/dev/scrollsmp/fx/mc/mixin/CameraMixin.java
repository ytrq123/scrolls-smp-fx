package dev.scrollsmp.fx.mc.mixin;

import dev.scrollsmp.fx.mc.render.FxRender;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    @Final
    private static Vector3fc FORWARDS;
    @Shadow
    @Final
    private static Vector3fc UP;
    @Shadow
    @Final
    private static Vector3fc LEFT;
    @Shadow
    private float xRot;
    @Shadow
    private float yRot;
    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    @Final
    private Vector3f forwards;
    @Shadow
    @Final
    private Vector3f up;
    @Shadow
    @Final
    private Vector3f left;
    @Shadow
    private Vec3 position;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "alignWithEntity", at = @At("RETURN"), require = 0)
    private void scrollsfx$shake(float partialTicks, CallbackInfo ci) {
        float[] s = FxRender.cameraShake();
        if (s[0] == 0f && s[1] == 0f && s[2] == 0f && s[3] == 0f && s[4] == 0f && s[5] == 0f) {
            return;
        }
        float yaw = yRot + s[0];
        float pitch = Math.max(-90f, Math.min(90f, xRot + s[1]));
        rotation.rotationYXZ((float) Math.PI - yaw * ((float) Math.PI / 180f), -pitch * ((float) Math.PI / 180f),
                s[2] * ((float) Math.PI / 180f));
        FORWARDS.rotate(rotation, forwards);
        UP.rotate(rotation, up);
        LEFT.rotate(rotation, left);
        double dx = -left.x() * s[3] + up.x() * s[4] - forwards.x() * s[5];
        double dy = -left.y() * s[3] + up.y() * s[4] - forwards.y() * s[5];
        double dz = -left.z() * s[3] + up.z() * s[4] - forwards.z() * s[5];
        setPosition(new Vec3(position.x + dx, position.y + dy, position.z + dz));
    }

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true, require = 0)
    private void scrollsfx$fov(float partialTicks, CallbackInfoReturnable<Float> cir) {
        float k = FxRender.fovScale();
        if (k != 1f) {
            cir.setReturnValue(cir.getReturnValue() * k);
        }
    }
}

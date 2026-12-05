package dev.scrollsmp.fx.mc.mixin;

import dev.scrollsmp.fx.mc.render.FxRender;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    @Final
    private static Vector3f FORWARDS;
    @Shadow
    @Final
    private static Vector3f UP;
    @Shadow
    @Final
    private static Vector3f LEFT;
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

    @Inject(method = "setup", at = @At("RETURN"), require = 0)
    private void scrollsfx$shake(Level level, Entity entity, boolean detached, boolean mirrored, float partialTick,
                                 CallbackInfo ci) {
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
}

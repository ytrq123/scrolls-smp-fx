package dev.scrollsmp.fx.mc.render;

import dev.scrollsmp.fx.render.FxEntity;
import dev.scrollsmp.fx.render.FxWorldQuery;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class McWorldQuery implements FxWorldQuery {
    @Override
    public double groundY(double x, double z) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        if (level == null || !level.getChunkSource().hasChunk(bx >> 4, bz >> 4)) {
            return mc.gameRenderer.getMainCamera().position().y - 1.62;
        }
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
    }

    @Override
    public boolean entity(int id, FxEntity out) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || id < 0) {
            return false;
        }
        Entity e = level.getEntity(id);
        if (e == null || e.isRemoved()) {
            return false;
        }
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 p = e.getPosition(pt);
        LocalPlayer me = mc.player;
        Entity cameraEntity = mc.getCameraEntity();
        out.id = id;
        out.x = p.x;
        out.y = p.y;
        out.z = p.z;
        out.eyeHeight = e.getEyeHeight();
        out.height = e.getBbHeight();
        out.width = e.getBbWidth();
        out.vx = e.getX() - e.xo;
        out.vy = e.getY() - e.yo;
        out.vz = e.getZ() - e.zo;
        out.pitch = e.getViewXRot(pt);
        out.headYaw = e.getViewYRot(pt);
        if (e instanceof LivingEntity living) {
            out.living = true;
            out.bodyYaw = Mth.rotLerp(pt, living.yBodyRotO, living.yBodyRot);
            out.headYaw = Mth.rotLerp(pt, living.yHeadRotO, living.yHeadRot);
            out.attackAnim = living.getAttackAnim(pt);
        } else {
            out.living = false;
            out.bodyYaw = e.getViewYRot(pt);
            out.attackAnim = 0f;
        }
        out.player = e instanceof Player;
        out.local = me != null && e == me;
        out.camera = e == cameraEntity;
        out.firstPerson = out.camera && mc.options.getCameraType().isFirstPerson();
        boolean invisible = me != null ? e.isInvisibleTo(me) : e.isInvisible();
        if (e instanceof Player other && other.isSpectator() && (me == null || !me.isSpectator())) {
            invisible = true;
        }
        out.invisible = invisible;
        if (out.firstPerson) {
            out.rendered = false;
        } else {
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            out.rendered = e.shouldRender(cam.x, cam.y, cam.z);
        }
        return true;
    }

    @Override
    public int localPlayerId() {
        LocalPlayer me = Minecraft.getInstance().player;
        return me == null ? -1 : me.getId();
    }
}

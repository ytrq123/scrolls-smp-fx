package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxTex;
import dev.scrollsmp.fx.render.Grade;
import dev.scrollsmp.fx.render.PostParams;
import dev.scrollsmp.fx.shattering.ShatteringShow;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

final class FxHud {
    private static final int MAX_POINTS = 16;

    private FxHud() {
    }

    private static final FxTex TITLE_FLARE = FxTex.of("show/flare");

    static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!FxRender.available()) {
            return;
        }
        try {
            draw(graphics);
        } catch (RuntimeException | LinkageError e) {
            FxRender.fail(e);
        }
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        if (FxRender.frameActive()) {
            titleGlow(graphics, FxRender.frame().post());
        }
        if (!FxRender.hudFallbackActive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        FxTextures.view(FxTex.GLOW_SOFT);
        FxTextures.view(FxTex.VIGNETTE);
        FxTextures.view(FxTex.WHITE);
        PostParams p = FxRender.frame().post();
        boolean grading = FxRender.config().colourGrading;

        if (FxRender.config().bloom && FxRender.config().bloomStrength > 0) {
            float m11 = FxRender.projection().m11();
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            int n = 0;
            for (FxDraw.GlowPoint g : FxRender.frame().draw().glowPoints()) {
                if (n++ >= MAX_POINTS) {
                    break;
                }
                float[] uv = FxRender.project(g.x(), g.y(), g.z());
                if (uv == null || !visible(mc, cam, g)) {
                    continue;
                }
                float size = (float) Math.tan(Math.toRadians(g.radiusDeg())) * m11 * h * 0.5f;
                size = Math.max(4f, Math.min(size, h * 1.5f));
                int x = Math.round(uv[0] * w - size), y = Math.round((1f - uv[1]) * h - size);
                int s = Math.round(size * 2f);
                float strength = FxRender.config().bloomScale();
                int color = FxDraw.withAlpha(g.argb(), ((g.argb() >>> 24) / 255f) * strength);
                graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(FxTex.GLOW_SOFT), x, y, 0f, 0f, s, s, 256, 256,
                        256, 256, color);
            }
        }
        if (grading) {
            Grade g = p.grade;
            float dark = Math.max(0f, 1f - g.exposure()) * 0.9f + Math.max(0f, 1f - g.saturation()) * 0.08f;
            if (dark > 0.004f) {
                graphics.fill(0, 0, w, h, FxDraw.argb(Math.min(0.6f, dark), 0f, 0f, 0f));
            }
            if (g.saturation() < 0.5f) {
                graphics.fill(0, 0, w, h, FxDraw.argb(Math.min(0.38f, (0.5f - g.saturation()) * 0.85f), 0.17f, 0.19f, 0.2f));
            }
            if (g.tintAmount() > 0.004f) {
                graphics.fill(0, 0, w, h, FxDraw.argb(Math.min(0.3f, g.tintAmount() * 0.18f),
                        clamp(g.tintR() - 0.5f), clamp(g.tintG() - 0.5f), clamp(g.tintB() - 0.5f)));
            }
            if (p.vignette > 0.004f) {
                graphics.blit(FxPipelines.GUI_TRANSLUCENT, FxTextures.id(FxTex.VIGNETTE), 0, 0, 0f, 0f, w, h, 256, 256,
                        256, 256, FxDraw.argb(Math.min(1f, p.vignette * 1.2f), 1f, 1f, 1f));
            }
        }
        float ground = p.groundR + p.groundG + p.groundB;
        if (grading && ground > 0.003f) {
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            var fwd = mc.gameRenderer.getMainCamera().forwardVector();
            double fl = Math.hypot(fwd.x(), fwd.z());
            float[] hz = fl < 1e-3 ? null : FxRender.project(cam.x + fwd.x() / fl * 1000, cam.y, cam.z + fwd.z() / fl * 1000);
            int top = hz == null ? (fwd.y() < 0 ? 0 : h) : Math.round((1f - hz[1]) * h);
            int bands = 8;
            for (int i = 0; i < bands; i++) {
                int y0 = top + (int) (h * 0.05f * i), y1 = i == bands - 1 ? h : top + (int) (h * 0.05f * (i + 1));
                if (y1 <= 0 || y0 >= h) {
                    continue;
                }
                float k = (i + 1f) / bands * 0.16f;
                graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(FxTex.WHITE), 0, Math.max(0, y0), 0f, 0f, w,
                        Math.min(h, y1) - Math.max(0, y0), 256, 256, 256, 256,
                        FxDraw.argb(1f, clamp(p.groundR * k), clamp(p.groundG * k), clamp(p.groundB * k)));
            }
        }
        if (p.burstArgb >>> 24 > 2) {
            float[] uv = FxRender.project(p.burstX, p.burstY, p.burstZ);
            if (uv != null) {
                float m11 = FxRender.projection().m11();
                float size = (float) Math.tan(Math.toRadians(Math.min(80f, p.burstRadiusDeg))) * m11 * h * 0.5f;
                int x = Math.round(uv[0] * w - size), y = Math.round((1f - uv[1]) * h - size);
                int sz = Math.round(size * 2f);
                graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(FxTex.GLOW_SOFT), x, y, 0f, 0f, sz, sz, 256, 256,
                        256, 256, p.burstArgb);
            }
        }
        if (p.flash > 0.002f) {
            float a = Math.min(1f, p.flash);
            graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(FxTex.WHITE), 0, 0, 0f, 0f, w, h, 256, 256, 256, 256,
                    FxDraw.argb(1f, p.flashR * a, p.flashG * a, p.flashB * a));
        }
    }

    private static void titleGlow(GuiGraphicsExtractor graphics, PostParams p) {
        if (p.titleGlow <= 0.003f) {
            return;
        }
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        FxTextures.view(FxTex.GLOW_SOFT);
        FxTextures.view(TITLE_FLARE);
        float g = Math.min(1f, p.titleGlow);
        float r = ((p.titleRgb >> 16) & 0xFF) / 255f, gr = ((p.titleRgb >> 8) & 0xFF) / 255f, b = (p.titleRgb & 0xFF) / 255f;
        int cy = h / 2 - 22;
        int bw = Math.round(w * 0.78f), bh = Math.round(h * 0.2f);
        graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(FxTex.GLOW_SOFT), (w - bw) / 2, cy - bh / 2, 0f, 0f, bw, bh,
                256, 256, 256, 256, FxDraw.argb(1f, r * 0.32f * g, gr * 0.32f * g, b * 0.32f * g));
        int cw = Math.round(w * 0.5f), ch = Math.round(h * 0.09f);
        graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(FxTex.GLOW_SOFT), (w - cw) / 2, cy - ch / 2, 0f, 0f, cw, ch,
                256, 256, 256, 256, FxDraw.argb(1f, 0.55f * 0.3f * g, 0.9f * 0.3f * g, 0.75f * 0.3f * g));
        float sweep = Math.max(0f, Math.min(1f, p.titleSweep));
        int sw = Math.round(w * (0.3f + 0.95f * sweep)), sh = Math.max(2, Math.round(h * 0.022f));
        float k = g * (1f - 0.55f * sweep);
        int sy = cy + Math.round(h * 0.028f);
        graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(TITLE_FLARE), (w - sw) / 2, sy - sh / 2, 0f, 0f, sw, sh,
                256, 256, 256, 256, FxDraw.argb(1f, 0.8f * k, 1f * k, 0.92f * k));
    }

    static void titleCard(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!FxRender.available()) {
            return;
        }
        try {
            drawTitleCard(graphics);
        } catch (RuntimeException | LinkageError e) {
            FxRender.fail(e);
        }
    }

    private static void drawTitleCard(GuiGraphicsExtractor graphics) {
        float age = FxTitle.age();
        float fade = 1f;
        if (age < 0f) {
            if (!FxRender.frameActive()) {
                return;
            }
            PostParams p = FxRender.frame().post();
            if (!p.titleLocal || Float.isNaN(p.titleCard)) {
                return;
            }
            age = p.titleCard;
            fade = p.titleFade;
        }
        if (age < 0f || age > 8.8f) {
            return;
        }
        float a = smooth(age / 1.3f) * (1f - smooth((age - 6.8f) / 1.8f)) * fade;
        if (a <= 0.003f) {
            return;
        }
        FxTextures.view(ShatteringShowTex.TITLE);
        FxTextures.view(FxTex.GLOW_SOFT);
        FxTextures.view(TITLE_FLARE);
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        float tw = Math.min(w * 0.8f, h * 2.6f), th = tw / 8f;
        float cx = w / 2f, cy = h * 0.38f;
        blitCentered(graphics, FxPipelines.GUI_TRANSLUCENT, FxTex.GLOW_SOFT, cx, cy, tw * 1.3f, th * 3.6f,
                FxDraw.argb(0.7f * a, 0f, 0f, 0f));
        blitCentered(graphics, FxPipelines.GUI_ADDITIVE, FxTex.GLOW_SOFT, cx, cy, tw * 1.05f, th * 2.2f,
                FxDraw.argb(1f, 0.04f * a, 0.2f * a, 0.13f * a));
        float push = 1.1f - 0.1f * (1f - (float) Math.pow(1f - Math.min(1f, age / 7.5f), 2.2f));
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(cx, cy);
        pose.scale(push, push);
        int x0 = Math.round(-tw / 2f), y0 = Math.round(-th / 2f), iw = Math.round(tw), ih = Math.round(th);
        float[] radius = {th * 0.035f, th * 0.08f, th * 0.15f};
        for (int ring = 0; ring < radius.length; ring++) {
            float k = a * (0.11f - 0.025f * ring);
            for (int i = 0; i < 8; i++) {
                double ang = Math.PI * 2 * (i + 0.5 * ring) / 8;
                int ox = Math.round((float) Math.cos(ang) * radius[ring]), oy = Math.round((float) Math.sin(ang) * radius[ring] * 0.8f);
                graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(ShatteringShowTex.TITLE), x0 + ox, y0 + oy, 0f, 0f, iw, ih,
                        iw, ih, iw, ih, FxDraw.argb(1f, 0.25f * k, 1f * k, 0.62f * k));
            }
        }
        graphics.blit(FxPipelines.GUI_TRANSLUCENT, FxTextures.id(ShatteringShowTex.TITLE), x0, y0, 0f, 0f, iw, ih, iw, ih,
                iw, ih, FxDraw.argb(a, 1f, 1f, 1f));
        float sweep = (age - 0.5f) / 1.5f * 1.3f - 0.15f;
        if (sweep > -0.2f && sweep < 1.2f) {
            int slices = 48;
            for (int i = 0; i < slices; i++) {
                int sx0 = x0 + Math.round(iw * i / (float) slices), sx1 = x0 + Math.round(iw * (i + 1) / (float) slices);
                float u = (i + 0.5f) / slices;
                float k = (float) Math.exp(-Math.pow((u - sweep) / 0.055f, 2)) * a;
                if (k < 0.02f || sx1 <= sx0) {
                    continue;
                }
                graphics.blit(FxPipelines.GUI_ADDITIVE, FxTextures.id(ShatteringShowTex.TITLE), sx0, y0, sx0 - x0, 0f, sx1 - sx0, ih,
                        sx1 - sx0, ih, iw, ih, FxDraw.argb(1f, 0.85f * k, k, 0.92f * k));
            }
            float hx = -tw / 2f + tw * sweep;
            float k = a * (float) Math.sin(Math.PI * Math.max(0f, Math.min(1f, (sweep + 0.2f) / 1.4f)));
            blitCentered(graphics, FxPipelines.GUI_ADDITIVE, TITLE_FLARE, hx, th * 0.05f, tw * 0.55f, Math.max(2f, th * 0.08f),
                    FxDraw.argb(1f, 0.8f * k, k, 0.92f * k));
            blitCentered(graphics, FxPipelines.GUI_ADDITIVE, FxTex.GLOW_SOFT, hx, 0f, th * 1.4f, th * 1.4f,
                    FxDraw.argb(1f, 0.25f * k, 0.6f * k, 0.45f * k));
        }
        pose.popMatrix();
        Component sub = FxTitle.subtitleText();
        if (sub == null || sub.getString().isBlank()) {
            sub = Component.literal("Three pieces fell from the sky. Find them.");
        }
        float sa = smooth((age - 1.0f) / 1.0f) * (1f - smooth((age - 6.8f) / 1.8f)) * fade;
        if (sa > 0.02f) {
            var font = Minecraft.getInstance().font;
            float scale = Math.max(1f, Math.min(2f, tw / 420f));
            pose.pushMatrix();
            pose.translate(cx, cy + th * 0.5f * push + 10f);
            pose.scale(scale, scale);
            int sw = font.width(sub);
            graphics.text(font, sub, -sw / 2, 0, FxDraw.argb(sa, 0.81f, 1f, 0.92f), true);
            pose.popMatrix();
        }
    }

    private static void blitCentered(GuiGraphicsExtractor graphics, RenderPipeline pipeline, FxTex tex,
                                     float cx, float cy, float w, float h, int argb) {
        int iw = Math.max(1, Math.round(w)), ih = Math.max(1, Math.round(h));
        graphics.blit(pipeline, FxTextures.id(tex), Math.round(cx - w / 2f), Math.round(cy - h / 2f), 0f, 0f, iw, ih, 256, 256,
                256, 256, argb);
    }

    private static float smooth(float x) {
        x = x < 0 ? 0 : x > 1 ? 1 : x;
        return x * x * (3 - 2 * x);
    }

    private static final class ShatteringShowTex {
        static final FxTex TITLE = ShatteringShow.TITLE;
    }

    private static float clamp(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    private static boolean visible(Minecraft mc, Vec3 cam, FxDraw.GlowPoint g) {
        if (mc.level == null) {
            return false;
        }
        Vec3 target = new Vec3(g.x(), g.y(), g.z());
        Vec3 dir = target.subtract(cam);
        double dist = dir.length();
        double reach = Math.min(dist, mc.options.getEffectiveRenderDistance() * 16.0);
        if (reach < 1) {
            return true;
        }
        Vec3 end = cam.add(dir.scale(reach / dist));
        HitResult hit = mc.level.clip(new ClipContext(cam, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(cam) >= (reach - 0.5) * (reach - 0.5);
    }
}

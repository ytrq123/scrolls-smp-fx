package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.render.FxTex;
import dev.scrollsmp.fx.render.GlowMask;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

public final class FxTextures {
    private static final Map<FxTex, Identifier> IDS = new HashMap<>();
    private static final Map<FxTex, MipTexture> LOADED = new HashMap<>();

    private FxTextures() {
    }

    public static Identifier id(FxTex tex) {
        return IDS.computeIfAbsent(tex, t -> Identifier.fromNamespaceAndPath(FxCore.MOD_ID, "textures/" + t.path() + ".png"));
    }

    public static GpuTextureView view(FxTex tex) {
        return texture(tex).getTextureView();
    }

    public static GpuSampler sampler(FxTex tex) {
        return texture(tex).getSampler();
    }

    private static AbstractTexture texture(FxTex tex) {
        MipTexture loaded = LOADED.get(tex);
        if (loaded != null && !loaded.getTexture().isClosed()) {
            return loaded;
        }
        Minecraft mc = Minecraft.getInstance();
        Identifier id = id(tex);
        boolean mask = tex.path().endsWith(GlowMask.SUFFIX);
        Identifier source = mask ? Identifier.fromNamespaceAndPath(FxCore.MOD_ID, "textures/"
                + tex.path().substring(0, tex.path().length() - GlowMask.SUFFIX.length()) + ".png") : id;
        try (InputStream in = mc.getResourceManager().open(source)) {
            NativeImage image = NativeImage.read(in);
            if (mask) {
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        image.setPixel(x, y, GlowMask.mask(image.getPixel(x, y)));
                    }
                }
            }
            MipTexture created = new MipTexture(id, image, tex.repeat(), tex.pixel());
            mc.getTextureManager().register(id, created);
            LOADED.put(tex, created);
            return created;
        } catch (IOException | RuntimeException e) {
            FxCore.LOG.warn("Scrolls SMP FX: texture {} could not be loaded ({}); using the game's loader", id, e.toString());
            AbstractTexture fallback = mc.getTextureManager().getTexture(id);
            return fallback;
        }
    }

    static final class MipTexture extends AbstractTexture {
        MipTexture(Identifier id, NativeImage image, boolean repeat, boolean pixel) {
            int w = image.getWidth(), h = image.getHeight();
            int levels = 1 + (31 - Integer.numberOfLeadingZeros(Math.max(1, Math.min(w, h))));
            GpuDevice device = RenderSystem.getDevice();
            texture = device.createTexture(id.toString(), GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    GpuFormat.RGBA8_UNORM, w, h, 1, levels);
            textureView = device.createTextureView(texture);
            AddressMode address = repeat ? AddressMode.REPEAT : AddressMode.CLAMP_TO_EDGE;
            sampler = RenderSystem.getSamplerCache().getSampler(address, address, FilterMode.LINEAR,
                    pixel ? FilterMode.NEAREST : FilterMode.LINEAR, true);
            CommandEncoder encoder = device.createCommandEncoder();
            NativeImage level = image;
            try {
                for (int m = 0; m < levels; m++) {
                    encoder.writeToTexture(texture, level, m, 0, 0, 0);
                    if (m + 1 < levels) {
                        NativeImage next = half(level, repeat);
                        if (level != image) {
                            level.close();
                        }
                        level = next;
                    }
                }
            } finally {
                if (level != image) {
                    level.close();
                }
                image.close();
            }
        }

        private static NativeImage half(NativeImage src, boolean repeat) {
            int w = Math.max(1, src.getWidth() / 2), h = Math.max(1, src.getHeight() / 2);
            NativeImage dst = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    float a = 0, r = 0, g = 0, b = 0;
                    for (int dy = 0; dy < 2; dy++) {
                        for (int dx = 0; dx < 2; dx++) {
                            int sx = Math.min(src.getWidth() - 1, x * 2 + dx), sy = Math.min(src.getHeight() - 1, y * 2 + dy);
                            int p = src.getPixel(sx, sy);
                            float pa = (p >>> 24) / 255f;
                            a += pa;
                            r += ((p >> 16) & 0xFF) * pa;
                            g += ((p >> 8) & 0xFF) * pa;
                            b += (p & 0xFF) * pa;
                        }
                    }
                    int out;
                    if (a <= 1e-6f) {
                        int p = src.getPixel(Math.min(src.getWidth() - 1, x * 2), Math.min(src.getHeight() - 1, y * 2));
                        out = p & 0x00FFFFFF;
                    } else {
                        out = (Math.round(a / 4f * 255f) << 24) | (Math.round(r / a) << 16) | (Math.round(g / a) << 8)
                                | Math.round(b / a);
                    }
                    dst.setPixel(x, y, out);
                }
            }
            return dst;
        }
    }
}

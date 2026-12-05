package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import dev.scrollsmp.fx.render.Grade;
import dev.scrollsmp.fx.render.PostParams;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.renderer.DynamicUniformStorage;
import org.joml.Vector4f;

final class FxPostProcessor implements AutoCloseable {
    private static final int UBO_SIZE = 16 * 14;

    private TextureTarget glow;
    private TextureTarget sceneCopy;
    private TextureTarget[] levels = new TextureTarget[0];
    private int width = -1, height = -1;
    private DynamicUniformStorage<Block> uniforms;
    private long uniformFrame = -1;

    RenderTarget glowTarget(int w, int h) {
        ensureSize(w, h);
        if (glow == null) {
            glow = new TextureTarget("scrollsfx glow", w, h, false, GpuFormat.RGBA8_UNORM);
        }
        return glow;
    }

    private void ensureSize(int w, int h) {
        if (w == width && h == height) {
            return;
        }
        width = w;
        height = h;
        if (glow != null) {
            glow.resize(w, h);
        }
        if (sceneCopy != null) {
            sceneCopy.resize(w, h);
        }
        for (TextureTarget level : levels) {
            level.destroyBuffers();
        }
        levels = new TextureTarget[0];
    }

    private void ensureLevels(int count) {
        if (levels.length == count) {
            return;
        }
        for (TextureTarget level : levels) {
            level.destroyBuffers();
        }
        levels = new TextureTarget[count];
        int w = width, h = height;
        for (int i = 0; i < count; i++) {
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
            levels[i] = new TextureTarget("scrollsfx bloom " + i, w, h, false, GpuFormat.RGBA8_UNORM);
        }
    }

    private GpuBufferSlice block(long frame, Block block) {
        if (uniforms == null) {
            uniforms = new DynamicUniformStorage<>("scrollsfx post", UBO_SIZE, 16);
        }
        if (uniformFrame != frame) {
            uniformFrame = frame;
            uniforms.endFrame();
        }
        return uniforms.writeUniform(block);
    }

    void bloom(long frame, RenderTarget main, PostParams params, float strength, int levelCount, boolean glowUsed) {
        ensureSize(main.width, main.height);
        if (glow == null) {
            glowTarget(main.width, main.height);
        }
        if (!glowUsed) {
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(glow.getColorTexture(), new Vector4f());
        }
        ensureLevels(levelCount);
        GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

        Block base = new Block();
        base.bloomA(params.threshold, 0.25f, params.sceneBloom, 1.0f);
        base.bloomB(0, params.glowThreshold, 0, 1f);

        Block pre = base.copy();
        pre.texel(1f / main.width, 1f / main.height, 1f / levels[0].width, 1f / levels[0].height);
        GpuBufferSlice preUniform = block(frame, pre);
        try (RenderPass pass = encoder.createRenderPass(() -> "scrollsfx bloom prefilter",
                levels[0].getColorTextureView(), Optional.empty())) {
            pass.setPipeline(FxPipelines.BLOOM_PREFILTER);
            pass.setUniform("FxPost", preUniform);
            pass.bindTexture("GlowSampler", glow.getColorTextureView(), linear);
            pass.bindTexture("SceneSampler", main.getColorTextureView(), linear);
            pass.draw(3, 1, 0, 0);
        }
        for (int i = 1; i < levels.length; i++) {
            TextureTarget src = levels[i - 1], dst = levels[i];
            Block down = base.copy();
            down.texel(1f / src.width, 1f / src.height, 1f / dst.width, 1f / dst.height);
            run(encoder, frame, FxPipelines.BLOOM_DOWN, "scrollsfx bloom down " + i, dst, src, down, linear);
        }
        for (int i = levels.length - 2; i >= 0; i--) {
            TextureTarget src = levels[i + 1], dst = levels[i];
            Block up = base.copy();
            up.texel(1f / src.width, 1f / src.height, 1f / dst.width, 1f / dst.height);
            run(encoder, frame, FxPipelines.BLOOM_UP, "scrollsfx bloom up " + i, dst, src, up, linear);
        }
        Block composite = base.copy();
        composite.texel(1f / levels[0].width, 1f / levels[0].height, 1f / main.width, 1f / main.height);
        composite.bloomB(strength * 1.3f / levels.length, 0, 0, 1f);
        run(encoder, frame, FxPipelines.BLOOM_COMPOSITE, "scrollsfx bloom composite", main, levels[0], composite, linear);
    }

    void grade(long frame, RenderTarget main, Grade g, float flashR, float flashG, float flashB, float flash,
               float vignette, float chromatic, float punch, float waveU, float waveV, float waveRadius,
               float waveWidth, float waveStrength, float[] extra) {
        ensureSize(main.width, main.height);
        if (sceneCopy == null) {
            sceneCopy = new TextureTarget("scrollsfx scene copy", main.width, main.height, false, GpuFormat.RGBA8_UNORM);
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(main.getColorTexture(), sceneCopy.getColorTexture(), 0, 0, 0, 0, 0, main.width,
                main.height);
        Block b = new Block();
        b.texel(1f / main.width, 1f / main.height, 1f / main.width, 1f / main.height);
        b.set(3, g.liftR(), g.liftG(), g.liftB(), g.saturation());
        b.set(4, g.gammaR(), g.gammaG(), g.gammaB(), g.contrast());
        b.set(5, g.gainR(), g.gainG(), g.gainB(), g.exposure());
        b.set(6, g.tintR(), g.tintG(), g.tintB(), g.tintAmount());
        b.set(7, flashR, flashG, flashB, flash);
        b.set(8, waveU, waveV, waveRadius, waveStrength);
        b.set(9, Math.max(0.01f, waveWidth), chromatic, vignette, punch);
        b.set(10, extra[0], extra[1], extra[2], extra[3]);
        b.set(11, extra[4], extra[5], extra[6], extra[7]);
        b.set(12, extra[8], extra[9], extra[10], extra[11]);
        b.set(13, extra[12], extra[13], extra[14], 0f);
        GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        GpuBufferSlice uniform = block(frame, b);
        try (RenderPass pass = encoder.createRenderPass(() -> "scrollsfx grade", main.getColorTextureView(),
                Optional.empty())) {
            pass.setPipeline(FxPipelines.GRADE);
            pass.setUniform("FxPost", uniform);
            pass.bindTexture("SceneSampler", sceneCopy.getColorTextureView(), linear);
            pass.draw(3, 1, 0, 0);
        }
    }

    private void run(CommandEncoder encoder, long frame, RenderPipeline pipeline, String label, RenderTarget dst,
                     RenderTarget src, Block block, GpuSampler sampler) {
        GpuBufferSlice uniform = block(frame, block);
        try (RenderPass pass = encoder.createRenderPass(() -> label, dst.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("FxPost", uniform);
            pass.bindTexture("InSampler", src.getColorTextureView(), sampler);
            pass.draw(3, 1, 0, 0);
        }
    }

    @Override
    public void close() {
        if (glow != null) {
            glow.destroyBuffers();
            glow = null;
        }
        if (sceneCopy != null) {
            sceneCopy.destroyBuffers();
            sceneCopy = null;
        }
        for (TextureTarget level : levels) {
            level.destroyBuffers();
        }
        levels = new TextureTarget[0];
        if (uniforms != null) {
            uniforms.close();
            uniforms = null;
        }
        width = height = -1;
    }

    static final class Block implements DynamicUniformStorage.DynamicUniform {
        private final float[] v = new float[56];

        Block() {
            set(3, 0, 0, 0, 1);
            set(4, 1, 1, 1, 1);
            set(5, 1, 1, 1, 1);
            set(6, 1, 1, 1, 0);
            set(12, 0, 1, 0, 1);
            set(13, 1, 1, 0, 0);
        }

        Block copy() {
            Block b = new Block();
            System.arraycopy(v, 0, b.v, 0, v.length);
            return b;
        }

        void set(int row, float x, float y, float z, float w) {
            v[row * 4] = x;
            v[row * 4 + 1] = y;
            v[row * 4 + 2] = z;
            v[row * 4 + 3] = w;
        }

        void texel(float sx, float sy, float dx, float dy) {
            set(0, sx, sy, dx, dy);
        }

        void bloomA(float threshold, float knee, float scene, float radius) {
            set(1, threshold, knee, scene, radius);
        }

        void bloomB(float strength, float unused, float time, float karis) {
            set(2, strength, unused, time, karis);
        }

        @Override
        public void write(ByteBuffer buffer) {
            Std140Builder builder = Std140Builder.intoBuffer(buffer);
            for (int i = 0; i < 14; i++) {
                builder.putVec4(v[i * 4], v[i * 4 + 1], v[i * 4 + 2], v[i * 4 + 3]);
            }
        }
    }
}

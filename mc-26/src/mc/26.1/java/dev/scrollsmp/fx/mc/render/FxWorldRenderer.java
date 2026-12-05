package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxStyle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

final class FxWorldRenderer implements AutoCloseable {
    private static final int STRIDE = 24;

    private ByteBuffer buffer = MemoryUtil.memAlloc(STRIDE * 4096).order(ByteOrder.nativeOrder());
    private final List<FxDraw.Batch> batches = new ArrayList<>();
    private int vertexCount;
    private boolean bloomItems;
    private boolean prepared;
    private float[] flow = new float[9];

    void prepare(FxDraw draw) {
        batches.clear();
        vertexCount = 0;
        bloomItems = false;
        prepared = true;
        if (draw.isEmpty()) {
            return;
        }
        int needed = draw.vertexCount() * STRIDE;
        if (buffer.capacity() < needed) {
            MemoryUtil.memFree(buffer);
            buffer = MemoryUtil.memAlloc(Math.max(needed, buffer.capacity() * 2)).order(ByteOrder.nativeOrder());
        }
        buffer.clear();
        batches.addAll(draw.build((x, y, z, u, v, rgba) -> {
            buffer.putFloat(x).putFloat(y).putFloat(z).putFloat(u).putFloat(v).putInt(rgba);
        }));
        buffer.flip();
        vertexCount = draw.vertexCount();
        flow = draw.flowUniform();
        for (FxDraw.Batch batch : batches) {
            bloomItems |= batch.style().bloom() && !batch.style().blend().covers();
        }
    }

    boolean hasWork() {
        return prepared && !batches.isEmpty();
    }

    boolean hasBloomItems() {
        return bloomItems;
    }

    void draw(RenderTarget main, RenderTarget glow, Matrix4fc view) {
        if (!hasWork()) {
            return;
        }
        GpuBuffer vertices = DefaultVertexFormat.POSITION_TEX_COLOR.uploadImmediateVertexBuffer(buffer);
        RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        int maxVertices = 0;
        for (FxDraw.Batch batch : batches) {
            maxVertices = Math.max(maxVertices, batch.vertexCount());
        }
        GpuBuffer indices = sequential.getBuffer(maxVertices / 4 * 6);
        VertexFormat.IndexType indexType = sequential.type();
        Matrix4f viewCopy = new Matrix4f(view);
        Map<FxStyle, GpuBufferSlice> transforms = new HashMap<>();
        GpuTextureView[] views = new GpuTextureView[batches.size()];
        GpuSampler[] samplers = new GpuSampler[batches.size()];
        for (int i = 0; i < batches.size(); i++) {
            FxDraw.Batch batch = batches.get(i);
            FxStyle s = batch.style();
            transforms.computeIfAbsent(s, key -> RenderSystem.getDynamicUniforms().writeTransform(viewCopy,
                    new Vector4f(key.r(), key.g(), key.b(), key.a()), new Vector3f(), key.blend().ghost()
                            ? new Matrix4f().m20(flow[0]).m21(flow[1]).m22(flow[2]).m23(flow[4]).m02(flow[3])
                            : new Matrix4f()));
            views[i] = FxTextures.view(batch.tex());
            samplers[i] = FxTextures.sampler(batch.tex());
        }

        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "scrollsfx world", main.getColorTextureView(), OptionalInt.empty(),
                main.useDepth ? main.getDepthTextureView() : null, OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setVertexBuffer(0, vertices);
            pass.setIndexBuffer(indices, indexType);
            for (int i = 0; i < batches.size(); i++) {
                FxDraw.Batch batch = batches.get(i);
                FxStyle s = batch.style();
                pass.setPipeline(FxPipelines.main(s.blend(), s.depth()));
                pass.setUniform("DynamicTransforms", transforms.get(s));
                pass.bindTexture("Sampler0", views[i], samplers[i]);
                pass.drawIndexed(batch.firstVertex(), 0, batch.vertexCount() / 4 * 6, 1);
            }
        }
        if (glow == null) {
            return;
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "scrollsfx glow", glow.getColorTextureView(), OptionalInt.of(0),
                main.useDepth ? main.getDepthTextureView() : null, OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setVertexBuffer(0, vertices);
            pass.setIndexBuffer(indices, indexType);
            boolean glowSoFar = false;
            for (int i = 0; i < batches.size(); i++) {
                FxDraw.Batch batch = batches.get(i);
                FxStyle s = batch.style();
                if (!s.blend().covers() && !s.bloom()) {
                    continue;
                }
                if (s.blend().covers() && !glowSoFar) {
                    continue;
                }
                glowSoFar |= !s.blend().covers();
                pass.setPipeline(FxPipelines.glow(s.blend(), s.depth()));
                pass.setUniform("DynamicTransforms", transforms.get(s));
                pass.bindTexture("Sampler0", views[i], samplers[i]);
                pass.drawIndexed(batch.firstVertex(), 0, batch.vertexCount() / 4 * 6, 1);
            }
        }
    }

    void endFrame() {
        prepared = false;
    }

    @Override
    public void close() {
        if (buffer != null) {
            MemoryUtil.memFree(buffer);
            buffer = null;
        }
    }
}

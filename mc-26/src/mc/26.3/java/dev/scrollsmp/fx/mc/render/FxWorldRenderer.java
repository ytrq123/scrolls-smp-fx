package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxStyle;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

final class FxWorldRenderer implements AutoCloseable {
    private static final int STRIDE = 24;

    private ByteBuffer buffer = MemoryUtil.memAlloc(STRIDE * 4096).order(ByteOrder.nativeOrder());
    private final List<FxDraw.Batch> batches = new ArrayList<>();
    private GpuBuffer vertexBuffer;
    private int vertexCount;
    private boolean prepared;
    private float[] flow = new float[9];

    void prepare(FxDraw draw) {
        batches.clear();
        vertexCount = 0;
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
    }

    boolean hasWork() {
        return prepared && !batches.isEmpty();
    }

    void draw(RenderTarget main, Matrix4fc view) {
        if (!hasWork()) {
            return;
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        int size = buffer.remaining();
        if (vertexBuffer == null || vertexBuffer.isClosed() || vertexBuffer.size() < size) {
            if (vertexBuffer != null) {
                vertexBuffer.close();
            }
            vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "scrollsfx vertices",
                    GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, Math.max(size, STRIDE * 4096L));
        }
        encoder.writeToBuffer(vertexBuffer.slice(0, size), buffer);
        RenderSystem.AutoStorageIndexBuffer sequential = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        int maxVertices = 0;
        for (FxDraw.Batch batch : batches) {
            maxVertices = Math.max(maxVertices, batch.vertexCount());
        }
        GpuBuffer indices = sequential.getBuffer(maxVertices / 4 * 6);
        IndexType indexType = sequential.type();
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

        try (RenderPass pass = encoder.createRenderPass(() -> "scrollsfx world", main.getColorTextureView(),
                Optional.empty(), main.hasDepth() ? main.getDepthTextureView() : null, OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setVertexBuffer(0, vertexBuffer.slice(0, size));
            pass.setIndexBuffer(indices, indexType);
            for (int i = 0; i < batches.size(); i++) {
                FxDraw.Batch batch = batches.get(i);
                FxStyle s = batch.style();
                pass.setPipeline(RenderSystem.getCompiledPipeline(FxPipelines.main(s.blend(), s.depth())));
                pass.setUniform("DynamicTransforms", transforms.get(s));
                pass.setUniform("Sampler0", views[i], samplers[i]);
                pass.drawIndexed(batch.vertexCount() / 4 * 6, 1, 0, batch.firstVertex(), 0);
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
        if (vertexBuffer != null) {
            vertexBuffer.close();
            vertexBuffer = null;
        }
    }
}

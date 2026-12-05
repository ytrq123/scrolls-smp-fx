package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.render.FxBlend;
import dev.scrollsmp.fx.render.FxDepth;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class FxPipelines {
    private static final BlendFunction ERASE = new BlendFunction(BlendFactor.ZERO, BlendFactor.ONE_MINUS_SRC_ALPHA);

    private static final Map<FxBlend, Map<FxDepth, RenderPipeline>> MAIN = new EnumMap<>(FxBlend.class);
    private static final Map<FxBlend, Map<FxDepth, RenderPipeline>> GLOW = new EnumMap<>(FxBlend.class);

    public static RenderPipeline BLOOM_PREFILTER;
    public static RenderPipeline BLOOM_DOWN;
    public static RenderPipeline BLOOM_UP;
    public static RenderPipeline BLOOM_COMPOSITE;
    public static RenderPipeline GRADE;
    public static RenderPipeline GUI_ADDITIVE;
    public static RenderPipeline GUI_TRANSLUCENT;

    private FxPipelines() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(FxCore.MOD_ID, path);
    }

    public static void register() {
        for (FxBlend blend : FxBlend.values()) {
            Map<FxDepth, RenderPipeline> main = new EnumMap<>(FxDepth.class);
            Map<FxDepth, RenderPipeline> glow = new EnumMap<>(FxDepth.class);
            for (FxDepth depth : FxDepth.values()) {
                main.put(depth, RenderPipelines.register(world(blend, depth, false)));
                glow.put(depth, RenderPipelines.register(world(blend, depth, true)));
            }
            MAIN.put(blend, main);
            GLOW.put(blend, glow);
        }
        BLOOM_PREFILTER = RenderPipelines.register(post("bloom_prefilter", null, ColorTargetState.WRITE_ALL,
                "GlowSampler", "SceneSampler"));
        BLOOM_DOWN = RenderPipelines.register(post("bloom_down", null, ColorTargetState.WRITE_ALL, "InSampler"));
        BLOOM_UP = RenderPipelines.register(post("bloom_up", BlendFunction.ADDITIVE, ColorTargetState.WRITE_ALL,
                "InSampler"));
        BLOOM_COMPOSITE = RenderPipelines.register(post("bloom_composite", BlendFunction.ADDITIVE,
                ColorTargetState.WRITE_COLOR, "InSampler"));
        GRADE = RenderPipelines.register(post("grade", null, ColorTargetState.WRITE_COLOR, "SceneSampler"));
        GUI_ADDITIVE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(id("pipeline/gui_additive"))
                .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)).build());
        GUI_TRANSLUCENT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(id("pipeline/gui_translucent"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).build());
    }

    public static RenderPipeline main(FxBlend blend, FxDepth depth) {
        return MAIN.get(blend).get(depth);
    }

    public static RenderPipeline glow(FxBlend blend, FxDepth depth) {
        return GLOW.get(blend).get(depth);
    }

    private static RenderPipeline world(FxBlend blend, FxDepth depth, boolean glowTarget) {
        String name = "pipeline/world_" + (glowTarget ? "glow_" : "")
                + blend.name().toLowerCase() + "_" + depth.name().toLowerCase();
        BlendFunction function = switch (blend) {
            case ADDITIVE, FIRE -> BlendFunction.ADDITIVE;
            case EMISSIVE -> BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA;
            case ALPHA, SMOKE -> glowTarget ? ERASE : BlendFunction.TRANSLUCENT;
        };
        String define = switch (blend) {
            case ADDITIVE, FIRE -> "FX_ADDITIVE";
            case EMISSIVE -> "FX_EMISSIVE";
            case ALPHA -> "FX_ALPHA";
            case SMOKE -> "FX_SMOKE";
        };
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .withLocation(id(name))
                .withVertexShader(id(blend.ghost() ? "core/fx_ghost" : "core/fx_world"))
                .withFragmentShader(id(blend.ghost() ? "core/fx_ghost" : "core/fx_world"))
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.QUADS)
                .withCull(false)
                .withColorTargetState(new ColorTargetState(Optional.of(function), GpuFormat.RGBA8_UNORM,
                        ColorTargetState.WRITE_COLOR))
                .withDepthStencilState(new DepthStencilState(depth == FxDepth.NONE ? CompareOp.ALWAYS_PASS
                        : CompareOp.GREATER_THAN_OR_EQUAL,
                        !glowTarget && depth == FxDepth.TEST_WRITE && !blend.light()))
                .withShaderDefine(define);
        if (glowTarget) {
            builder.withShaderDefine(blend.covers() ? "FX_ERASE" : "FX_GLOW");
        }
        if (depth == FxDepth.TEST_WRITE) {
            builder.withShaderDefine("FX_CUTOUT");
        }
        return builder.build();
    }

    private static RenderPipeline post(String shader, BlendFunction blend, int writeMask, String... samplers) {
        BindGroupLayout.Builder layout = BindGroupLayout.builder().withUniform("FxPost", UniformType.UNIFORM_BUFFER);
        for (String sampler : samplers) {
            layout.withSampler(sampler);
        }
        return RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
                .withLocation(id("pipeline/post_" + shader))
                .withVertexShader(id("core/fx_screen"))
                .withFragmentShader(id("core/fx_" + shader))
                .withBindGroupLayout(layout.build())
                .withColorTargetState(new ColorTargetState(Optional.ofNullable(blend), GpuFormat.RGBA8_UNORM, writeMask))
                .build();
    }
}

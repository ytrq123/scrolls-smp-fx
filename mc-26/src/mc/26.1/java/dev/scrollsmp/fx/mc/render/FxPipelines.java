package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.render.FxBlend;
import dev.scrollsmp.fx.render.FxDepth;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class FxPipelines {
    private static final BlendFunction ERASE = new BlendFunction(SourceFactor.ZERO, DestFactor.ONE_MINUS_SRC_ALPHA);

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
        BLOOM_PREFILTER = RenderPipelines.register(post("bloom_prefilter", null)
                .withSampler("GlowSampler").withSampler("SceneSampler").build());
        BLOOM_DOWN = RenderPipelines.register(post("bloom_down", null).withSampler("InSampler").build());
        BLOOM_UP = RenderPipelines.register(post("bloom_up", BlendFunction.ADDITIVE).withSampler("InSampler").build());
        BLOOM_COMPOSITE = RenderPipelines.register(post("bloom_composite", BlendFunction.ADDITIVE)
                .withSampler("InSampler").withColorTargetState(colour(BlendFunction.ADDITIVE)).build());
        GRADE = RenderPipelines.register(post("grade", null).withSampler("SceneSampler")
                .withColorTargetState(colour(null)).build());
        GUI_ADDITIVE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(id("pipeline/gui_additive"))
                .withVertexShader(id("core/fx_gui")).withFragmentShader(id("core/fx_gui"))
                .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING)).build());
        GUI_TRANSLUCENT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                .withLocation(id("pipeline/gui_translucent"))
                .withVertexShader(id("core/fx_gui")).withFragmentShader(id("core/fx_gui"))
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
        RenderPipeline.Builder builder = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                .withLocation(id(name))
                .withVertexShader(id(blend.ghost() ? "core/fx_ghost" : "core/fx_world"))
                .withFragmentShader(id(blend.ghost() ? "core/fx_ghost" : "core/fx_world"))
                .withSampler("Sampler0")
                .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                .withCull(false)
                .withDepthStencilState(new DepthStencilState(depth == FxDepth.NONE ? CompareOp.ALWAYS_PASS
                        : CompareOp.LESS_THAN_OR_EQUAL, !glowTarget && depth == FxDepth.TEST_WRITE && !blend.light()));
        switch (blend) {
            case ADDITIVE -> builder.withShaderDefine("FX_ADDITIVE").withColorTargetState(colour(BlendFunction.ADDITIVE));
            case EMISSIVE -> builder.withShaderDefine("FX_EMISSIVE")
                    .withColorTargetState(colour(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA));
            case ALPHA -> builder.withShaderDefine("FX_ALPHA")
                    .withColorTargetState(colour(glowTarget ? ERASE : BlendFunction.TRANSLUCENT));
            case FIRE -> builder.withShaderDefine("FX_ADDITIVE").withColorTargetState(colour(BlendFunction.ADDITIVE));
            case SMOKE -> builder.withShaderDefine("FX_SMOKE")
                    .withColorTargetState(colour(glowTarget ? ERASE : BlendFunction.TRANSLUCENT));
        }
        if (glowTarget) {
            builder.withShaderDefine(blend.covers() ? "FX_ERASE" : "FX_GLOW");
        }
        if (depth == FxDepth.TEST_WRITE) {
            builder.withShaderDefine("FX_CUTOUT");
        }
        return builder.build();
    }

    private static RenderPipeline.Builder post(String shader, BlendFunction blend) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(id("pipeline/post_" + shader))
                .withVertexShader(id("core/fx_screen"))
                .withFragmentShader(id("core/fx_" + shader))
                .withUniform("FxPost", UniformType.UNIFORM_BUFFER)
                .withDepthStencilState(Optional.empty())
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        if (blend != null) {
            builder.withColorTargetState(new ColorTargetState(blend));
        }
        return builder;
    }

    private static ColorTargetState colour(BlendFunction blend) {
        return new ColorTargetState(Optional.ofNullable(blend), ColorTargetState.WRITE_COLOR);
    }
}

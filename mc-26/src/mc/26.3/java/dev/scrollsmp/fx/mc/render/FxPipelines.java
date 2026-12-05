package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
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
    private static final Map<FxBlend, Map<FxDepth, RenderPipeline>> MAIN = new EnumMap<>(FxBlend.class);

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
            for (FxDepth depth : FxDepth.values()) {
                main.put(depth, RenderPipelines.register(world(blend, depth)));
            }
            MAIN.put(blend, main);
        }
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

    private static RenderPipeline world(FxBlend blend, FxDepth depth) {
        String name = "pipeline/world_" + blend.name().toLowerCase() + "_" + depth.name().toLowerCase();
        BlendFunction function = switch (blend) {
            case ADDITIVE, FIRE -> BlendFunction.ADDITIVE;
            case EMISSIVE -> BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA;
            case ALPHA, SMOKE -> BlendFunction.TRANSLUCENT;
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
                        : CompareOp.GREATER_THAN_OR_EQUAL, depth == FxDepth.TEST_WRITE && !blend.light()))
                .withShaderDefine(define);
        if (depth == FxDepth.TEST_WRITE) {
            builder.withShaderDefine("FX_CUTOUT");
        }
        return builder.build();
    }
}

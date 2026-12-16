package dev.huskuraft.effortless.renderer.opertaion;

import java.util.HashMap;
import java.util.Map;

import dev.huskuraft.effortless.renderer.outliner.OutlineRenderLayers;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.RenderLayers;
import dev.huskuraft.universal.api.renderer.Shaders;
import dev.huskuraft.universal.api.renderer.VertexFormat;
import dev.huskuraft.universal.api.renderer.programs.RenderState;

public abstract class BlockRenderLayers extends RenderLayers {

    // TODO: 16/1/24 use func
    // the checker faces' state on a blank texture, so planes draw with vanilla's translucent entity shaders too
    public static final RenderLayer EF_PLANES = RenderLayer.createComposite("ef_planes",
            VertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            256,
            RenderState.builder()
                    .setShaderState(RenderLayers.ENTITY_TRANSLUCENT_SHADER_STATE)
                    .setTextureState(OutlineRenderLayers.BLANK_TEXTURE_STATE)
                    .setLayeringState(RenderLayers.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(RenderLayers.COLOR_WRITE)
                    .setCullState(RenderLayers.NO_CULL)
                    .setLightmapState(RenderLayers.LIGHTMAP)
                    .setOverlayState(RenderLayers.OVERLAY)
                    .create(false));
    protected static final Map<String, RenderLayer> BLOCK_RENDER_TYPES = new HashMap<>();
    protected static final RenderState.ShaderState TINTED_SOLID_SHADER = RenderState.ShaderState.create("tinted_solid_shader", Shaders.TINTED_OUTLINE);
    protected static final RenderLayer EF_LINES = RenderLayer.createComposite("ef_lines",
            VertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.DEBUG_LINES,
            256,
            RenderState.builder()
                    .setLineState(RenderLayers.NO_WIDTH)
                    .setShaderState(RenderLayers.LINES_SHADER_STATE)
                    .setLayeringState(RenderLayers.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                    .setOutputState(RenderLayers.ITEM_ENTITY_TARGET)
                    .setWriteMaskState(RenderLayers.COLOR_DEPTH_WRITE)
                    .setCullState(RenderLayers.NO_CULL)
                    .create(false));

    public static RenderLayer lines() {
        return EF_LINES;
    }

    public static RenderLayer planes() {
        return EF_PLANES;
    }

    public static RenderLayer block(int color) {
        return BLOCK_RENDER_TYPES.computeIfAbsent(Integer.toString(color), k -> {
            return RenderLayer.createComposite("ef_block_previews_" + k,
                    VertexFormat.BLOCK,
                    VertexFormat.Mode.QUADS,
                    2097152,
                    true,
                    false,
                    RenderState.builder()
                            .setShaderState(TINTED_SOLID_SHADER)
                            .setTintState(RenderState.TintState.create("block_tint_" + k, color))
                            .setTransparencyState(RenderLayers.TRANSLUCENT_TRANSPARENCY)
                            .setTextureState(RenderLayers.BLOCK_SHEET_MIPPED_TEXTURE)
                            .setLightmapState(RenderLayers.LIGHTMAP)
                            .setCullState(RenderLayers.NO_CULL)
                            .create(false));
        });
    }
}

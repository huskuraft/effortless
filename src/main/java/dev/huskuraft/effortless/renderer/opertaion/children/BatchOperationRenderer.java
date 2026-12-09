package dev.huskuraft.effortless.renderer.opertaion.children;

import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.renderer.Mesh;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.effortless.building.operation.OperationResult;
import dev.huskuraft.effortless.building.operation.batch.BatchOperationResult;
import dev.huskuraft.effortless.building.operation.block.BlockOperationResult;
import dev.huskuraft.effortless.renderer.opertaion.BlockRenderLayers;
import dev.huskuraft.effortless.renderer.opertaion.OperationsRenderer;

public final class BatchOperationRenderer implements OperationRenderer {

    private static final float SCALE = 129f / 128f;

    private final Map<Color, List<PreviewBlock>> blocks = new LinkedHashMap<>();
    private final List<BlockOperationResult> blockEntities = new ArrayList<>();
    private final int volume;
    private BlockPosition origin = BlockPosition.ZERO;
    private World world;
    private Player player;
    private Map<Color, Mesh> meshes;

    public BatchOperationRenderer(OperationsRenderer operationsRenderer, BatchOperationResult result) {
        this.volume = result.getOperation().getContext().getVolume();
        collect(result);
    }

    private void collect(OperationResult result) {
        if (result instanceof BatchOperationResult batchOperationResult) {
            batchOperationResult.getResults().forEach(this::collect);
            return;
        }
        if (!(result instanceof BlockOperationResult blockOperationResult)) {
            return;
        }
        var color = BlockOperationRenderer.getColorByOpResult(blockOperationResult);
        var operation = blockOperationResult.getOperation();
        if (color == null || operation.getWorld() == null || operation.getPlayer() == null) {
            return;
        }
        world = operation.getWorld();
        player = operation.getPlayer();
        if (blockOperationResult.getBlockStateForRenderer() != null) {
            if (blocks.isEmpty()) {
                origin = operation.getBlockPosition();
            }
            blocks.computeIfAbsent(color, key -> new ArrayList<>()).add(new PreviewBlock(operation.getBlockPosition(), blockOperationResult.getBlockStateForRenderer()));
        }
        if (blockOperationResult.getBlockEntityForRenderer() != null) {
            blockEntities.add(blockOperationResult);
        }
    }

    @Override
    public void render(Renderer renderer, RenderContext renderContext, float deltaTick) {
        if (!renderContext.showBlockPreview() || renderContext.maxRenderVolume() < volume || world == null) {
            return;
        }
        if (meshes == null) {
            meshes = bake(renderer, renderContext);
        }
        var camera = renderer.getCamera().position();

        renderer.pushPose();
        renderer.translate(origin.toVector3d().sub(camera));
        meshes.values().forEach(renderer::renderMesh);
        renderer.popPose();

        for (var blockEntity : blockEntities) {
            var blockPosition = blockEntity.getOperation().getBlockPosition();
            renderer.pushPose();
            renderer.translate(blockPosition.toVector3d().sub(camera));
            renderer.renderBlockEntity(BlockRenderLayers.block(BlockOperationRenderer.getColorByOpResult(blockEntity).getRGB()), world, blockPosition, blockEntity.getBlockEntityForRenderer());
            renderer.popPose();
        }
    }

    private Map<Color, Mesh> bake(Renderer renderer, RenderContext renderContext) {
        var meshes = new LinkedHashMap<Color, Mesh>();
        blocks.forEach((color, colorBlocks) -> {
            var visibleBlocks = new ArrayList<PreviewBlock>();
            for (var block : colorBlocks) {
                if (player.getPosition().distance(block.position().toVector3d()) <= renderContext.maxRenderDistance()) {
                    visibleBlocks.add(block);
                }
            }
            if (!visibleBlocks.isEmpty()) {
                meshes.put(color, bakeMesh(renderer, color, visibleBlocks));
            }
        });
        return meshes;
    }

    private Mesh bakeMesh(Renderer renderer, Color color, List<PreviewBlock> colorBlocks) {
        var layer = BlockRenderLayers.block(color.getRGB());
        return renderer.bakeMesh(layer, meshRenderer -> {
            for (var block : colorBlocks) {
                meshRenderer.pushPose();
                meshRenderer.translate(block.position().toVector3d().sub(origin.toVector3d()));
                meshRenderer.translate((SCALE - 1) / -2f, (SCALE - 1) / -2f, (SCALE - 1) / -2f);
                meshRenderer.scale(SCALE, SCALE, SCALE);
                meshRenderer.renderBlockState(layer, world, block.position(), block.blockState());
                meshRenderer.popPose();
            }
        });
    }

    @Override
    public void reuse(OperationRenderer previous) {
        if (previous instanceof BatchOperationRenderer batchOperationRenderer && batchOperationRenderer.blocks.equals(blocks)) {
            this.meshes = batchOperationRenderer.meshes;
            this.origin = batchOperationRenderer.origin;
            batchOperationRenderer.meshes = null;
        }
    }

    @Override
    public void close() {
        if (meshes != null) {
            meshes.values().forEach(Mesh::close);
            meshes = null;
        }
    }

    private record PreviewBlock(BlockPosition position, BlockState blockState) {
    }

}

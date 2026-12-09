package dev.huskuraft.effortless.renderer.opertaion.children;

import dev.huskuraft.universal.api.renderer.Renderer;

public interface OperationRenderer {

    void render(Renderer renderer, RenderContext renderContext, float deltaTick);

    // called before previous is closed, to keep what it prepared when both draw the same
    default void reuse(OperationRenderer previous) {
    }

    default void close() {
    }

    interface RenderContext {

        boolean showBlockPreview();

        int maxRenderVolume();

        int maxRenderDistance();

        record Default(boolean showBlockPreview, int maxRenderVolume, int maxRenderDistance) implements RenderContext {
        }


    }
}

package dev.huskuraft.effortless.building.pattern;

import dev.huskuraft.effortless.building.ItemTemplate;
import dev.huskuraft.universal.api.core.BlockEntity;
import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockItem;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.Item;
import dev.huskuraft.universal.api.core.Player;

public class RefactorContext {

    private final ItemTemplate template;

    public RefactorContext(ItemTemplate template) {
        this.template = template;
    }

    public static RefactorContext of(ItemTemplate template) {
        return new RefactorContext(template);
    }

    public static RefactorContext of(Item item) {
        return new RefactorContext(item == null ? null : ItemTemplate.of(item));
    }

    /** What to place, data included; the placement looks for a stack matching it. */
    public ItemTemplate template() {
        return template;
    }

    public BlockState refactor(Player player, BlockInteraction blockInteraction) {
        if (template == null) {
            return null;
        }
        if (template.item() instanceof BlockItem blockItem) {
            return blockItem.getPlacementState(player, blockInteraction);
        }
        return null;
    }

    public BlockEntity refactor(BlockEntity blockEntity, BlockInteraction blockInteraction) {
        return blockEntity;
    }

}

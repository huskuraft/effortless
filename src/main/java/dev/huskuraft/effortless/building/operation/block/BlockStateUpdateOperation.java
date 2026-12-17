package dev.huskuraft.effortless.building.operation.block;

import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockItem;
import dev.huskuraft.universal.api.core.BlockState;
import dev.huskuraft.universal.api.core.InteractionHand;
import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.StatTypes;
import dev.huskuraft.universal.api.tag.RecordTag;
import dev.huskuraft.effortless.building.Context;
import dev.huskuraft.effortless.building.ItemTemplate;
import dev.huskuraft.effortless.building.Storage;
import dev.huskuraft.effortless.building.operation.Operation;
import dev.huskuraft.effortless.building.operation.empty.EmptyOperation;
import dev.huskuraft.effortless.building.pattern.MirrorContext;
import dev.huskuraft.effortless.building.pattern.MoveContext;
import dev.huskuraft.effortless.building.pattern.RefactorContext;
import dev.huskuraft.effortless.building.pattern.RotateContext;
import dev.huskuraft.effortless.building.replace.ReplaceStrategy;
import dev.huskuraft.effortless.building.session.Session;

public class BlockStateUpdateOperation extends BlockOperation {

    // null places any stack of the item
    private final ItemTemplate template;
    // set by undo and redo: the block the reversed operation left, which must still be there
    private final BlockState expectedBlockState;

    public BlockStateUpdateOperation(
            Session session,
            Context context,
            Storage storage,
            BlockInteraction interaction,
            BlockState blockState,
            RecordTag blockTag,
            Extras extras
    ) {
        this(session, context, storage, interaction, blockState, blockTag, extras, null);
    }

    public BlockStateUpdateOperation(
            Session session,
            Context context,
            Storage storage,
            BlockInteraction interaction,
            BlockState blockState,
            RecordTag blockTag,
            Extras extras,
            ItemTemplate template
    ) {
        this(session, context, storage, interaction, blockState, blockTag, extras, template, null);
    }

    public BlockStateUpdateOperation(
            Session session,
            Context context,
            Storage storage,
            BlockInteraction interaction,
            BlockState blockState,
            RecordTag blockTag,
            Extras extras,
            ItemTemplate template,
            BlockState expectedBlockState
    ) {
        super(session, context, storage, interaction, blockState, blockTag, extras);
        this.template = template;
        this.expectedBlockState = expectedBlockState;
    }

    public ItemTemplate getTemplate() {
        return template;
    }

    // a template with data needs exactly that data; otherwise a stack without data first
    private ItemStack findItemStack() {
        if (template != null && template.hasData()) {
            var wanted = template.loadStack(getWorld());
            return wanted == null ? null : storage.searchTag(wanted).orElse(null);
        }
        var item = getBlockState().getItem();
        return storage.searchTag(item.getDefaultStack()).or(() -> storage.search(item)).orElse(null);
    }

    protected boolean destroyBlockInternal() {
        var blockState = getBlockStateInWorld();
        var blockEntity = getWorld().getBlockEntity(getBlockPosition());
        var itemInHand = getPlayer().getItemStack(InteractionHand.MAIN);
        var itemInHandCopy = itemInHand.copy();

        blockState.getBlock().destroyStart(getWorld(), getPlayer(), getBlockPosition(), blockState, blockEntity, itemInHandCopy);

        var removed = getWorld().removeBlock(getBlockPosition(), false);
        if (removed) {
            getWorld().getBlockState(getBlockPosition()).getBlock().destroy(getWorld(), getPlayer(), getBlockPosition(), blockState);
        }
        if (getPlayer().getGameMode().isCreative()) {
            return true;
        }
        var properTool = !blockState.requiresCorrectToolForDrops() || itemInHand.isCorrectToolForDropsNoThrows(blockState);
        itemInHand.mineBlock(getWorld(), getPlayer(), getBlockPosition(), blockState);
        if (removed && properTool) {
            blockState.getBlock().destroyEnd(getWorld(), getPlayer(), getBlockPosition(), blockState, blockEntity, itemInHandCopy);
        }
        return true;
    }

    protected BlockOperationResultType updateBlock() {

        if (!context.extras().dimensionId().equals(getWorld().getDimensionId().location())) {
            return BlockOperationResultType.FAIL_WORLD_INCORRECT_DIM;
        }
        // adventure and spectator, as in vanilla; the preview runs this too, so it shows the failure
        if (getPlayer().getGameMode().isBlockPlacingRestricted()) {
            return BlockOperationResultType.FAIL_PLAYER_GAME_MODE;
        }
        if (getBlockStateInWorld() == null || getBlockState() == null) {
            return BlockOperationResultType.FAIL_BLOCK_STATE_NULL;
        }
        if (getBlockStateInWorld().isAir() && getBlockState().isAir()) {
            return BlockOperationResultType.FAIL_BLOCK_STATE_AIR;
        }
        if (!allowInteraction()) {
            if (!getBlockStateInWorld().isAir()) {
                return BlockOperationResultType.FAIL_BREAK_NO_PERMISSION;
            }
            if (!getBlockState().isAir()) {
                return BlockOperationResultType.FAIL_PLACE_NO_PERMISSION;
            }
        }
        if (!isInBorderBound()) {
            return BlockOperationResultType.FAIL_WORLD_BORDER;
        }
        if (!isInHeightBound()) {
            return BlockOperationResultType.FAIL_WORLD_HEIGHT;
        }
        if (context.isOutOfReach()) {
            return BlockOperationResultType.FAIL_PLAYER_OUT_OF_REACH;
        }

        if (expectedBlockState != null && !getBlockStateInWorld().equals(expectedBlockState)) {
            return BlockOperationResultType.FAIL_UNKNOWN;
        }

        if (!getBlockStateInWorld().isAir() && expectedBlockState == null) {
            if (!context.configs().constraintConfig().allowBreakBlocks()) {
                return BlockOperationResultType.FAIL_BREAK_NO_PERMISSION;
            }
            if (context.configs().constraintConfig().hasWhitelist() && !context.configs().constraintConfig().isWhitelisted(getBlockStateInWorld().getItem()) && !getBlockStateInWorld().isAir()) {
                return BlockOperationResultType.FAIL_BREAK_BLACKLISTED;
            }
            if (context.configs().constraintConfig().isBlacklisted(getBlockStateInWorld().getItem()) && !getBlockStateInWorld().isAir()) {
                return BlockOperationResultType.FAIL_BREAK_BLACKLISTED;
            }
        }

        if (!getBlockState().isAir() && expectedBlockState == null) {
            if (!context.configs().constraintConfig().allowPlaceBlocks()) {
                return BlockOperationResultType.FAIL_PLACE_NO_PERMISSION;
            }
            if (context.configs().constraintConfig().hasWhitelist() && !context.configs().constraintConfig().isWhitelisted(getBlockState().getItem())) {
                return BlockOperationResultType.FAIL_PLACE_BLACKLISTED;
            }
            if (context.configs().constraintConfig().isBlacklisted(getBlockState().getItem())) {
                return BlockOperationResultType.FAIL_PLACE_BLACKLISTED;
            }
        }


        if (!getBlockState().isAir()) { // check replace for place

            switch (context.replaceStrategy()) {
                case DISABLED -> {
                    if (!getBlockStateInWorld().canBeReplaced(getPlayer(), getInteraction())) {
                        return BlockOperationResultType.FAIL_BREAK_REPLACE_RULE;
                    }
                }
                case BLOCKS_AND_AIR -> {
                }
                case BLOCKS_ONLY -> {
                    if (!(getBlockStateInWorld().getItem() instanceof BlockItem) || getBlockStateInWorld().isAir()) {
                        return BlockOperationResultType.FAIL_BREAK_REPLACE_RULE;
                    }
                }
                case OFFHAND_ONLY -> {
                    if (context.extras().inventorySnapshot().getOffhandItems().isEmpty()) {
                        if (getBlockStateInWorld().isAir()) {
                            return BlockOperationResultType.FAIL_BREAK_REPLACE_RULE;
                        }
                    } else {
                        if (!context.extras().inventorySnapshot().getOffhandItems().stream().map(ItemStack::getItem).toList().contains(getBlockStateInWorld().getItem())) {
                            return BlockOperationResultType.FAIL_BREAK_REPLACE_RULE;
                        }
                    }
                }
                case CUSTOM_LIST_ONLY -> {
                    if (getBlockStateInWorld().isAir() || !context.replace().isInReplaceList(getBlockStateInWorld().getItem())) {
                        return BlockOperationResultType.FAIL_BREAK_REPLACE_RULE;
                    }
                }
            }
        }

        if (getBlockState().isAir() && !getBlockStateInWorld().isAir() && expectedBlockState == null) { // check the custom list for break
            if (context.replaceStrategy() == ReplaceStrategy.CUSTOM_LIST_ONLY && !context.replace().isInReplaceList(getBlockStateInWorld().getItem())) {
                return BlockOperationResultType.FAIL_BREAK_REPLACE_RULE;
            }
        }

        if (!getBlockStateInWorld().isAir()) {
            if (!getPlayer().getGameMode().isCreative() && getWorld().getBlockState(getBlockPosition()).hasTagFeatureCannotReplace()) {
                return BlockOperationResultType.FAIL_BREAK_REPLACE_FLAGS;
            }

            var durabilityReserved = getContext().getReservedToolDurability();
            var requireCorrectTool = !getPlayer().getGameMode().isCreative() && context.useProperTool() && !getBlockStateInWorld().isReplaceable();
            var miningTool = (ItemStack) null;

            if (requireCorrectTool) {
                miningTool = getStorage().contents().stream().filter(stack -> stack.isCorrectToolForDropsNoThrows(getBlockStateInWorld())).filter(tool -> !tool.isDamageableItem() || tool.getDurabilityLeft() > durabilityReserved).findFirst().orElse(null);
                if (miningTool == null && getBlockStateInWorld().requiresCorrectToolForDrops() && expectedBlockState == null) {
                    return BlockOperationResultType.FAIL_BREAK_TOOL_INSUFFICIENT;
                }
            }

            if (context.isPreviewType() || context.isBuildClientType()) {
                if (miningTool != null) {
                    miningTool.damage(1);
                }
            }
            if (context.isBuildType()) {
                var itemStackBeforeBreak = getPlayer().getItemStack(InteractionHand.MAIN);
                if (miningTool != null) {
                    getPlayer().setItemStack(InteractionHand.MAIN, miningTool);
                }
                var destroyed = destroyBlockInternal();
                if (miningTool != null) {
                    getPlayer().setItemStack(InteractionHand.MAIN, itemStackBeforeBreak);
                }
                if (!destroyed) {
                    return BlockOperationResultType.FAIL_UNKNOWN;
                }
            }
        }

        if (!getBlockState().isAir()) {
            var itemStack = findItemStack();

            if (itemStack == null || itemStack.isEmpty()) {
                return BlockOperationResultType.FAIL_PLACE_ITEM_INSUFFICIENT;
            }

            if (!(itemStack.getItem() instanceof BlockItem blockItem)) {
                return BlockOperationResultType.FAIL_PLACE_ITEM_NOT_BLOCK;
            }

            var estimation = getItemCountEstimation();
            if (!getPlayer().getGameMode().isCreative()) {
                if (storage.getCount(itemStack) < estimation) {
                    return BlockOperationResultType.FAIL_PLACE_ITEM_INSUFFICIENT;
                }
            }

            if (context.isPreviewType() || context.isBuildClientType()) {
                storage.consume(itemStack, estimation);
                return BlockOperationResultType.CONSUME;
            }

            if (context.isBuildType()) {
                var originalItemStack = getPlayer().getItemStack(getHand());
                getPlayer().setItemStack(getHand(), itemStack);
                var placed = false;
                if (context.useLegacyBlockPlace()) {
                    placed = blockItem.placeOnBlock(getPlayer(), getInteraction()).consumesAction();
                } else {
                    placed = blockItem.setBlockOnly(getWorld(), getPlayer(), getInteraction(), getBlockState());
                    if (placed /*&& getWorld().getBlockState(getBlockPosition()).getBlock() == */) {
                        // FIXME: 19/5/24
//                blockItem.updateBlockStateFromTag(getWorld(), getBlockPosition(), getNewBlockState()(), itemStack);
                        // what the item carries goes into the block, as in vanilla (#210)
                        blockItem.applyItemData(getWorld(), getPlayer(), getBlockPosition(), itemStack);
                        blockItem.getBlock().place(getWorld(), getPlayer(), getBlockPosition(), getBlockState(), itemStack);
                    }
                    if (placed && !getPlayer().getGameMode().isCreative()) {
                        // The same stack the data came from, not just any of the item.
                        storage.consume(itemStack, getItemCountEstimation());
                    }
                }
                getPlayer().setItemStack(getHand(), originalItemStack);
                if (!placed) {
                    return BlockOperationResultType.FAIL_UNKNOWN;
                }

                getPlayer().awardStat(StatTypes.ITEM_USED.get(itemStack.getItem()));

                if (context.fillContainers()) {
                    if (getEntityTag() != null && getBlockEntityInWorld() != null) {
                        if (getPlayer().getGameMode().isCreative() && (!getBlockEntityInWorld().onlyOpCanSetTag() || getPlayer().canUseGameMasterBlocks())) {
                            getBlockEntityInWorld().setTag(getEntityTag());
                            return BlockOperationResultType.SUCCESS;
                        } else {
                            return BlockOperationResultType.SUCCESS_PARTIAL;
                        }
                    }
                    return BlockOperationResultType.SUCCESS_PARTIAL;
                }
                return BlockOperationResultType.SUCCESS;
            }
        }
        return BlockOperationResultType.CONSUME;
    }

    @Override
    public BlockStateUpdateOperationResult commit() {
        var entityExtrasBeforeOp = Extras.get(getPlayer());
        var blockStateBeforeOp = getBlockStateInWorld();
        var entityTagBeforeOp = getEntityTagInWorld();
        Extras.set(getPlayer(), getExtras());
        var result = updateBlock();
        Extras.set(getPlayer(), entityExtrasBeforeOp);
        var entityTagAfterOp = getEntityTagInWorld();
        var blockStateAfterOp = getBlockStateInWorld();

        if (getContext().isBuildClientType() && getBlockPosition().toVector3d().distance(getPlayer().getEyePosition()) <= 32) {
            if (result.success()) {
                getPlayer().getClient().getParticleEngine().destroy(getBlockPosition(), blockStateBeforeOp);
            }
            getPlayer().getClient().getParticleEngine().crack(getBlockPosition(), getInteraction().getDirection());
        }
        return new BlockStateUpdateOperationResult(this, result, blockStateBeforeOp, blockStateAfterOp, entityTagBeforeOp, entityTagAfterOp);

    }

    @Override
    public Operation move(MoveContext moveContext) {
        var movedInteraction = moveContext.move(interaction);
        var movedExtras = moveContext.move(extras);
        return new BlockStateUpdateOperation(session, context, storage, movedInteraction, template == null ? blockState : getPlacementState(template, movedInteraction, movedExtras), entityTag, movedExtras, template);
    }

    @Override
    public Operation mirror(MirrorContext mirrorContext) {
        if (!mirrorContext.isInBounds(getBlockPosition().getCenter())) {
            return new EmptyOperation(context);
        }
        var mirroredInteraction = mirrorContext.mirror(interaction);
        var mirroredExtras = mirrorContext.mirror(extras);
        return new BlockStateUpdateOperation(session, context, storage, mirroredInteraction, template == null ? mirrorContext.mirror(blockState) : getPlacementState(template, mirroredInteraction, mirroredExtras), entityTag, mirroredExtras, template);
    }

    @Override
    public Operation rotate(RotateContext rotateContext) {
        if (!rotateContext.isInBounds(getBlockPosition().getCenter())) {
            return new EmptyOperation(context);
        }
        var rotatedInteraction = rotateContext.rotate(interaction);
        var rotatedExtras = rotateContext.rotate(extras);
        return new BlockStateUpdateOperation(session, context, storage, rotatedInteraction, template == null ? rotateContext.rotate(blockState) : getPlacementState(template, rotatedInteraction, rotatedExtras), entityTag, rotatedExtras, template);
    }

    @Override
    public Operation refactor(RefactorContext refactorContext) {
        return new BlockStateUpdateOperation(session, context, storage, interaction, getPlacementState(refactorContext.template(), interaction, extras), entityTag, extras, refactorContext.template());
    }

    // the held item as a click at this spot would place it, with the player where it stands for this block
    private BlockState getPlacementState(ItemTemplate template, BlockInteraction interaction, Extras extras) {
        // as vanilla clicks: on the block the face belongs to, so the clicked face comes first and a torch on a floor stands
        var clickedBlockPosition = interaction.getBlockPosition().relative(interaction.getDirection().getOpposite());
        var clickedBlockState = getWorld().getBlockState(clickedBlockPosition);
        var clickedInteraction = clickedBlockState != null && !clickedBlockState.isReplaceable() ? interaction.withBlockPosition(clickedBlockPosition) : interaction;
        if (extras == null) {
            return RefactorContext.of(template).refactor(getPlayer(), clickedInteraction);
        }
        var current = Extras.get(getPlayer());
        Extras.set(getPlayer(), extras);
        var blockState = RefactorContext.of(template).refactor(getPlayer(), clickedInteraction);
        Extras.set(getPlayer(), current);
        return blockState;
    }

    @Override
    public Type getType() {
        return Type.UPDATE;
    }

    public int getItemCountEstimation() {
        return getBlockState().getRequiredItemCount();
//        return getBlockState().getBlock().getDrops(getWorld(), getPlayer(), getBlockPosition(), getBlockStateInWorld(), null, ItemStack.empty()).stream().filter(itemStack1 -> itemStack1.getItem().equals(getBlockState().getItem())).mapToInt(ItemStack::getCount).sum();
    }
}

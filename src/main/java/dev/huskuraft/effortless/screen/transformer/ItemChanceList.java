package dev.huskuraft.effortless.screen.transformer;

import java.util.ArrayList;
import java.util.List;

import dev.huskuraft.universal.api.core.ItemStack;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.gui.Dimens;
import dev.huskuraft.universal.api.gui.container.EditableEntryList;
import dev.huskuraft.universal.api.gui.input.NumberField;
import dev.huskuraft.universal.api.gui.slot.ItemSlot;
import dev.huskuraft.universal.api.gui.text.TextWidget;
import dev.huskuraft.universal.api.platform.Entrance;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.building.ItemTemplate;
import dev.huskuraft.effortless.building.pattern.randomize.Chance;

public final class ItemChanceList extends EditableEntryList<Chance<ItemTemplate>> {

    public ItemChanceList(Entrance entrance, int x, int y, int width, int height) {
        super(entrance, x, y, width, height);
    }

    @Override
    protected EditableEntryList.Entry<Chance<ItemTemplate>> createHolder(Chance<ItemTemplate> item) {
        return new Entry(getEntrance(), this, item);
    }

    public static class Entry extends EditableEntryList.Entry<Chance<ItemTemplate>> {

        private ItemSlot itemSlot;
        private TextWidget nameTextWidget;
        private TextWidget chanceTextWidget;
        private NumberField numberField;

        public Entry(Entrance entrance, ItemChanceList itemChanceList, Chance<ItemTemplate> chance) {
            super(entrance, itemChanceList, chance);
        }

        /** One of the entry, data included, so the slot and tooltip show a box's contents. */
        static ItemStack displayStack(Player player, ItemTemplate template) {
            return player == null ? template.item().getDefaultStack() : template.toStack(player.getWorld());
        }

        /** Whether builds here can use the entry; outside a world nothing can be checked. */
        static boolean isSupported(Player player, ItemTemplate template) {
            return player == null || template.isSupported(player.getWorld());
        }

        /**
         * Why an entry is unsupported (saved by a newer Minecraft, or its data no longer reads), and
         * that it makes the whole randomizer unsupported.
         */
        static List<Text> getUnsupportedTooltip(Player player, ItemTemplate template) {
            var reason = template.isFromNewerVersion(player.getWorld())
                    ? Text.translate("effortless.transformer.randomizer.unsupported.newer_version")
                    : Text.translate("effortless.transformer.randomizer.unsupported.unreadable");
            return List.of(
                    Text.translate("effortless.transformer.randomizer.unsupported.item_title").withStyle(ChatFormatting.RED),
                    reason.withStyle(ChatFormatting.GRAY),
                    Text.translate("effortless.transformer.randomizer.unsupported.skipped").withStyle(ChatFormatting.GRAY)
            );
        }

        public static List<Text> getRandomizerEntryTooltip(Player player, Chance<ItemTemplate> chance, int totalCount) {
            var components = new ArrayList<>(displayStack(player, chance.content()).getTooltips(player, ItemStack.TooltipType.ADVANCED_CREATIVE));
            var percentage = String.format("%.2f%%", 100.0 * chance.chance() / totalCount);
            components.add(
                    Text.empty()
            );
            components.add(
                    Text.translate("effortless.transformer.randomizer.edit.total_probability", ChatFormatting.GOLD + percentage + ChatFormatting.DARK_GRAY + " (" + chance.chance() + "/" + totalCount + ")").withStyle(ChatFormatting.GRAY)
            );
            return components;
        }

        public int totalCount() {
            return getEntryList().items().stream().mapToInt(Chance::chance).sum();
        }

        private boolean isSupported() {
            return isSupported(getEntrance().getClient().getPlayer(), getItem().content());
        }

        @Override
        public ItemChanceList getEntryList() {
            return (ItemChanceList) super.getEntryList();
        }

        @Override
        public List<Text> getTooltip() {
            if (!isSupported()) {
                var tooltip = new ArrayList<>(getUnsupportedTooltip(getEntrance().getClient().getPlayer(), getItem().content()));
                tooltip.addAll(super.getTooltip());
                return tooltip;
            }
            if (getEntrance().getClient().getWindow().isAltDown()) {
                return getRandomizerEntryTooltip(getEntrance().getClient().getPlayer(), getItem(), totalCount());
            } else {
                return super.getTooltip();
            }
        }

        @Override
        public void onCreate() {
            this.numberField = addWidget(new NumberField(getEntrance(), getX() + getWidth() - 48, getY() + 1, 48, 18, NumberField.TYPE_INTEGER));
            this.numberField.setValueRange(Chance.MIN_ITEM_COUNT, Chance.MAX_ITEM_COUNT);
            this.numberField.setValue(getItem().chance());
            this.numberField.setValueChangeListener(value -> {
                this.setItem(Chance.of(getItem().content(), value.intValue()));
            });
            this.itemSlot = addWidget(new ItemSlot(getEntrance(), getX() + 1, getY() + 1, Dimens.SLOT_WIDTH, Dimens.SLOT_HEIGHT, displayStack(getEntrance().getClient().getPlayer(), getItem().content()), Text.text(String.valueOf(getItem().chance()))));
            this.chanceTextWidget = addWidget(new TextWidget(getEntrance(), getX() + getWidth() - 48 - 4, getY() + 6, Text.empty(), TextWidget.Gravity.END));
            this.nameTextWidget = addWidget(new TextWidget(getEntrance(), getX() + 24, getY() + 6, getDisplayName(getItem()), TextWidget.Gravity.START));
        }

        @Override
        public void onReload() {
            this.chanceTextWidget.setMessage(String.format("%.2f%%", 100.0 * getItem().chance() / totalCount()));
            this.itemSlot.setItemStack(displayStack(getEntrance().getClient().getPlayer(), getItem().content()));
            this.itemSlot.setDescription(Text.text(String.valueOf(getItem().chance())));
            this.nameTextWidget.setMessage(getDisplayName(getItem()));
            this.nameTextWidget.setWidth(getWidth() - 48 - 4 - Dimens.SLOT_WIDTH - 4 - chanceTextWidget.getWidth() - 8);
        }

        // TODO: 8/2/23
        @Override
        public Text getNarration() {
            return Text.translate("narrator.select", getDisplayName(getItem()));
        }

        private Text getDisplayName(Chance<ItemTemplate> chance) {
            var player = getEntrance().getClient().getPlayer();
            var name = displayStack(player, chance.content()).getHoverName();
            if (isSupported(player, chance.content())) {
                return name;
            }
            return name.copy().withStyle(ChatFormatting.RED);
        }

        @Override
        public int getHeight() {
            return 24;
        }
    }
}

package dev.huskuraft.effortless.building;

import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.effortless.building.structure.BuildMode;

public enum BuildState {
    IDLE,
    BREAK_BLOCK,
    PLACE_BLOCK,
    INTERACT_BLOCK,
    COPY_STRUCTURE,
    PASTE_STRUCTURE;

    public boolean isIdle() {
        return this == IDLE;
    }

    public Text getDisplayName() {
        return Text.translate("effortless.state.%s".formatted(
                switch (this) {
                    case IDLE -> "idle";
                    case BREAK_BLOCK -> "breaking_block";
                    case PLACE_BLOCK -> "placing_block";
                    case INTERACT_BLOCK -> "interacting_block";
                    case COPY_STRUCTURE -> "copying_structure";
                    case PASTE_STRUCTURE -> "pasting_structure";
                }
        ));
    }

    public Text getDisplayName(BuildMode buildMode) {
        return Text.translate("effortless.state.%s.build_mode".formatted(
                switch (this) {
                    case IDLE -> "idle";
                    case BREAK_BLOCK -> "breaking_block";
                    case PLACE_BLOCK -> "placing_block";
                    case INTERACT_BLOCK -> "interacting_block";
                    case COPY_STRUCTURE -> "copying_structure";
                    case PASTE_STRUCTURE -> "pasting_structure";
                }
        ), buildMode.getDisplayName().withStyle(ChatFormatting.GOLD));
    }

    public Text getNoPermissionMessage() {
        return Text.translate("effortless.message.building.server.%s".formatted(
                switch (this) {
                    case IDLE -> throw new IllegalStateException("Idle needs no permission");
                    case BREAK_BLOCK -> "no_block_break_permission";
                    case PLACE_BLOCK -> "no_block_place_permission";
                    case INTERACT_BLOCK -> "no_block_interact_permission";
                    case COPY_STRUCTURE -> "no_structure_copy_permission";
                    case PASTE_STRUCTURE -> "no_structure_paste_permission";
                }
        ));
    }

    public Text getVolumeTooLargeMessage() {
        return Text.translate("effortless.message.building.server.%s".formatted(
                switch (this) {
                    case IDLE -> throw new IllegalStateException("Idle has no volume");
                    case BREAK_BLOCK -> "block_break_volume_too_large";
                    case PLACE_BLOCK -> "block_place_volume_too_large";
                    case INTERACT_BLOCK -> "block_interact_volume_too_large";
                    case COPY_STRUCTURE -> "structure_copy_volume_too_large";
                    case PASTE_STRUCTURE -> "structure_paste_volume_too_large";
                }
        ));
    }

}

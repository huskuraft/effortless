package dev.huskuraft.effortless.building.structure;

import dev.huskuraft.universal.api.core.ResourceLocation;

public enum PlaneLength implements BuildFeature {
    VARIABLE("plane_length_variable"),
    EQUAL("plane_length_equal"),
    ;

    private final String name;

    PlaneLength(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public BuildFeatures getType() {
        return BuildFeatures.PLANE_LENGTH;
    }

    @Override
    public ResourceLocation getIcon(BuildMode mode) {
        return mode == BuildMode.WALL || mode == BuildMode.DIAGONAL_WALL ? getIcon("wall") : getIcon();
    }
}

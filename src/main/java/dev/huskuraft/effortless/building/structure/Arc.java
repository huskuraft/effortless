package dev.huskuraft.effortless.building.structure;

public enum Arc implements BuildFeature {
    OFF("arc_off"),
    ON("arc_on"),
    ;

    private final String name;

    Arc(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public BuildFeatures getType() {
        return BuildFeatures.ARC;
    }
}

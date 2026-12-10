package dev.huskuraft.effortless.building.structure;

public enum Surface implements BuildFeature {
    OFF("surface_off"),
    ON("surface_on"),
    ;

    private final String name;

    Surface(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public BuildFeatures getType() {
        return BuildFeatures.SURFACE;
    }
}

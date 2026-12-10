package dev.huskuraft.effortless.building.structure;

public enum Dome implements BuildFeature {
    OFF("dome_off"),
    ON("dome_on"),
    ;

    private final String name;

    Dome(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public BuildFeatures getType() {
        return BuildFeatures.DOME;
    }
}

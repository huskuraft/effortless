package dev.huskuraft.effortless.building.structure;

public enum Connected implements BuildFeature {
    OFF("connected_off"),
    ON("connected_on"),
    ;

    private final String name;

    Connected(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public BuildFeatures getType() {
        return BuildFeatures.CONNECTED;
    }
}

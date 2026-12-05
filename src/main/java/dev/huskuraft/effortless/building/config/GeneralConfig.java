package dev.huskuraft.effortless.building.config;

public record GeneralConfig(
        boolean checkForUpdates
) {

    public static GeneralConfig DEFAULT = new GeneralConfig(
            Boolean.TRUE
    );

    public GeneralConfig withCheckForUpdates(boolean checkForUpdates) {
        return new GeneralConfig(checkForUpdates);
    }

}

package dev.huskuraft.effortless.building.structure;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.effortless.building.SingleSelectFeature;
import dev.huskuraft.universal.api.core.ResourceLocation;

public interface BuildFeature extends SingleSelectFeature {

    @Override
    default String getCategory() {
        return getType().getName();
    }

    BuildFeatures getType();

    default ResourceLocation getIcon(BuildMode mode) {
        return getIcon();
    }

    default ResourceLocation getIcon(String variant) {
        return ResourceLocation.of(Effortless.MOD_ID, "textures/option/%s_%s.png".formatted(getName(), variant));
    }

}

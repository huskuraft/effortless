package dev.huskuraft.effortless.building.operation.block;

import java.util.function.UnaryOperator;

import dev.huskuraft.effortless.Effortless;
import dev.huskuraft.universal.api.core.Entity;
import dev.huskuraft.universal.api.math.Vector3d;

public record Extras(
        Vector3d position,
        float rotationX,
        float rotationY
) {

    public static Extras get(Entity entity) {
        return new Extras(entity.getPosition(), entity.getXRot(), entity.getYRot());
    }

    public static void set(Entity entity, Extras extras) {
        if (extras == null) {
            Effortless.LOGGER.warn("Attempted to set entity data to null");
            return;
        }
        entity.setPosition(extras.position());
        entity.setXRot(extras.rotationX());
        entity.setYRot(extras.rotationY());
    }

    // the position and the direction looked in go through the transform that made a pattern copy
    public Extras transform(UnaryOperator<Vector3d> transform) {
        var position = transform.apply(position());
        var look = transform.apply(position().add(getLookDirection())).sub(position).normalize();
        var rotationX = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -look.y()))));
        var rotationY = (float) Math.toDegrees(Math.atan2(-look.x(), look.z()));
        return new Extras(position, rotationX, rotationY);
    }

    private Vector3d getLookDirection() {
        var pitch = Math.toRadians(rotationX());
        var yaw = Math.toRadians(-rotationY());
        return new Vector3d(Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }
}

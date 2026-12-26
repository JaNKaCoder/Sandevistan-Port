package net.minecraft.client.renderer.state.level;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Snapshot of the active camera for world-space effect renderers, populated once per frame. */
public class CameraRenderState {
    public Vec3 pos = Vec3.ZERO;
    public Quaternionf orientation = new Quaternionf();
    public Matrix4f projectionMatrix = new Matrix4f();
    public Matrix4f viewRotationMatrix = new Matrix4f();
}

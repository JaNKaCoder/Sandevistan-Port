package net.fabricmc.fabric.api.client.rendering.v1.level;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Compatibility port of Fabric's newer world-render collection hook to 1.21.1
 * {@link WorldRenderEvents#LAST}. Custom geometry is emitted immediately into the live buffers.
 */
public final class LevelRenderEvents {
    public static final Registration<CollectSubmits> COLLECT_SUBMITS = new Registration<>();
    private static boolean installed;

    private LevelRenderEvents() {
    }

    private static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        WorldRenderEvents.LAST.register(context -> {
            if (COLLECT_SUBMITS.listeners.isEmpty()) {
                return;
            }
            MultiBufferSource consumers = context.consumers();
            if (consumers == null) {
                return;
            }
            CameraRenderState cameraState = new CameraRenderState();
            Camera camera = context.camera();
            if (camera != null) {
                cameraState.pos = camera.getPosition();
                cameraState.orientation = new Quaternionf(camera.rotation());
                cameraState.viewRotationMatrix = new Matrix4f().rotation(camera.rotation());
            }
            if (context.projectionMatrix() != null) {
                cameraState.projectionMatrix = new Matrix4f(context.projectionMatrix());
            }
            SubmitNodeCollector collector = new SubmitNodeCollector(consumers);
            LevelState levelState = new LevelState(cameraState);
            CollectSubmitsContext collectContext = new CollectSubmitsContext(collector, levelState, new PoseStack(), context);
            for (CollectSubmits listener : COLLECT_SUBMITS.listeners) {
                try {
                    listener.onCollectSubmits(collectContext);
                } catch (RuntimeException e) {
                    org.slf4j.LoggerFactory.getLogger("sandevistan").error("World effect renderer failed", e);
                }
            }
            if (collector.used() && consumers instanceof MultiBufferSource.BufferSource bufferSource) {
                bufferSource.endBatch();
            }
        });
    }

    @FunctionalInterface
    public interface CollectSubmits {
        void onCollectSubmits(CollectSubmitsContext context);
    }

    public static final class Registration<T> {
        private final List<T> listeners = new CopyOnWriteArrayList<>();

        public void register(T listener) {
            LevelRenderEvents.install();
            this.listeners.add(listener);
        }
    }

    public static final class LevelState {
        public final CameraRenderState cameraRenderState;

        public LevelState(CameraRenderState cameraRenderState) {
            this.cameraRenderState = cameraRenderState;
        }
    }

    public static final class CollectSubmitsContext {
        private final SubmitNodeCollector collector;
        private final LevelState levelState;
        private final PoseStack poseStack;
        private final net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext context;

        public CollectSubmitsContext(SubmitNodeCollector collector, LevelState levelState, PoseStack poseStack,
                                     net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext context) {
            this.collector = collector;
            this.levelState = levelState;
            this.poseStack = poseStack;
            this.context = context;
        }

        public SubmitNodeCollector submitNodeCollector() {
            return this.collector;
        }

        public LevelState levelState() {
            return this.levelState;
        }

        public PoseStack poseStack() {
            return this.poseStack;
        }

        public net.minecraft.client.DeltaTracker deltaTracker() {
            return this.context.tickCounter();
        }

        public Camera camera() {
            return this.context.camera();
        }
    }
}

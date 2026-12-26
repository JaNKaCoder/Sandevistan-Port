package net.fabricmc.fabric.api.client.rendering.v1.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.resources.ResourceLocation;

/**
 * Ordered HUD layer registry backed by the 1.21.1 {@link HudRenderCallback}. The newer Fabric API
 * lets mods address vanilla layers individually; on 1.21.1 all registered layers are drawn from
 * one callback in registration order, which preserves the mod's overlay stack.
 */
public final class HudElementRegistry {
    private static final List<HudElement> ELEMENTS = new ArrayList<>();
    private static final Map<ResourceLocation, HudElement> BY_ID = new ConcurrentHashMap<>();
    private static boolean installed;

    private HudElementRegistry() {
    }

    private static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        HudRenderCallback.EVENT.register((graphics, deltaTracker) -> {
            // 1.21.1 still invokes this legacy callback while the debug HUD (F1) is hidden. Respect the
            // player's choice for every custom layer, otherwise the visor/panels remain over a clean view.
            if (ELEMENTS.isEmpty() || net.minecraft.client.Minecraft.getInstance().options.hideGui) {
                return;
            }
            // Flush the vanilla HUD layers first. 1.21.1's GuiGraphics batches by render type in a
            // frame-wide BufferSource; untouched hotbar sprite/text batches created earlier in the
            // frame would otherwise be flushed inside our own draw calls and paint over the mod
            // HUD (for example the hotbar covering the implant slot key hints).
            graphics.flush();
            // Vanilla's LayeredDraw pushes each HUD layer 200 units deeper in GUI z (hotbar ends
            // up around z=400, chat/title past z=2000) and RenderType.gui still depth-tests against
            // those layers. Draw the mod HUD on a stratum above every vanilla layer, otherwise the
            // hotbar sprites and items cover implant tiles/key hints even though our callback runs
            // last.
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 5000.0F);
            net.minecraft.client.gui.GuiGraphicsExtractor legacy =
                    new net.minecraft.client.gui.GuiGraphicsExtractor(graphics);
            // Copy to tolerate layers registering/removing during a frame.
            try {
                for (HudElement element : new ArrayList<>(ELEMENTS)) {
                    try {
                        element.render(legacy, deltaTracker);
                    } catch (RuntimeException | LinkageError e) {
                        org.slf4j.LoggerFactory.getLogger("sandevistan").error("HUD element failed: {}", element, e);
                    }
                }
            } finally {
                legacy.closeFrame();
                graphics.flush();
                graphics.pose().popPose();
            }
        });
    }

    public static void addFirst(ResourceLocation id, HudElement element) {
        install();
        synchronized (ELEMENTS) {
            ELEMENTS.remove(BY_ID.get(id));
            ELEMENTS.add(0, element);
            BY_ID.put(id, element);
        }
    }

    public static void addLast(ResourceLocation id, HudElement element) {
        install();
        synchronized (ELEMENTS) {
            ELEMENTS.remove(BY_ID.get(id));
            ELEMENTS.add(element);
            BY_ID.put(id, element);
        }
    }

    public static void attachElementBefore(ResourceLocation before, ResourceLocation id, HudElement element) {
        install();
        synchronized (ELEMENTS) {
            ELEMENTS.remove(BY_ID.get(id));
            // Vanilla layers are not in the list; mod layers registered before the same anchor keep order.
            ELEMENTS.add(element);
            BY_ID.put(id, element);
        }
    }

    public static void attachElementAfter(ResourceLocation after, ResourceLocation id, HudElement element) {
        addLast(id, element);
    }

    public static void replaceElement(ResourceLocation id, UnaryOperator<HudElement> replacer) {
        install();
        HudElement previous = BY_ID.get(id);
        HudElement original = previous != null ? previous : (graphics, deltaTracker) -> { };
        HudElement replacement = replacer.apply(original);
        synchronized (ELEMENTS) {
            int index = previous == null ? -1 : ELEMENTS.indexOf(previous);
            if (index >= 0) {
                ELEMENTS.set(index, replacement);
            } else {
                ELEMENTS.add(replacement);
            }
            BY_ID.put(id, replacement);
        }
    }

    public static void removeElement(ResourceLocation id) {
        synchronized (ELEMENTS) {
            HudElement removed = BY_ID.remove(id);
            if (removed != null) {
                ELEMENTS.remove(removed);
            }
        }
    }
}

package net.minecraft.client.renderer.rendertype;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Maps the 26.2 RenderTypes factory names onto 1.21.1's native RenderType factories. */
public final class RenderTypes {
    private RenderTypes() {
    }

    public static RenderType eyes(ResourceLocation texture) {
        return RenderType.eyes(texture);
    }

    public static RenderType entitySolid(ResourceLocation texture) {
        return RenderType.entitySolid(texture);
    }

    public static RenderType entityCutout(ResourceLocation texture) {
        // 26.2's custom-geometry cutout pipeline was double sided; the model JSON winding is opposite
        // to 1.21.1's front face, so generic VFX geometry is rendered double sided.
        return RenderType.entityCutoutNoCull(texture);
    }

    /** Back-face culled cutout for converted meshes whose winding matches 1.21.1 (MechModel). */
    public static RenderType entityCutoutCulled(ResourceLocation texture) {
        return RenderType.entityCutout(texture);
    }

    public static RenderType entityTranslucent(ResourceLocation texture) {
        return RenderType.entityTranslucent(texture);
    }

    public static RenderType entityTranslucentEmissive(ResourceLocation texture) {
        return RenderType.entityTranslucentEmissive(texture);
    }

    public static RenderType lightning() {
        return RenderType.lightning();
    }

    public static RenderType textBackground() {
        return RenderType.textBackground();
    }

    public static RenderType textBackgroundSeeThrough() {
        return RenderType.textBackgroundSeeThrough();
    }
}

package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.ModItems;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.Sandevistan;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import com.smi7i.sandevistan.shim.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 1.21.1 bridge for the 26.2 {@code ItemStackRenderState} custom item models used by cyberware
 * attachments (mantis blades, gorilla arms, monowire emitter, PLS arm segments, back implants).
 *
 * <p>26.2 lets a stack select any baked model through {@code DataComponents.ITEM_MODEL}. 1.21.1
 * only bakes item models for registered items, so {@code ModelBakeryExtraModelsMixin} registers the
 * extra {@code models/item/*.json} files as top-level models and this helper renders them with the
 * vanilla 1.21.1 item renderer (including its -0.5 centering) or as additive emissive quads.</p>
 */
public final class CyberwareModels {
    private static final int FULL_BRIGHT = 15728880;
    private static final Map<ResourceLocation, ItemStack> STACKS = new HashMap<>();
    private static final Map<ResourceLocation, BakedModel> MODELS = new HashMap<>();
    private static final Set<ResourceLocation> MISSING_LOGGED = new HashSet<>();
    private static final List<ResourceLocation> EXTRA_MODELS = buildExtraModels();

    private CyberwareModels() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("sandevistan", path);
    }

    private static List<ResourceLocation> buildExtraModels() {
        List<ResourceLocation> out = new ArrayList<>();
        for (MantisVariant v : MantisVariant.values()) {
            out.add(v.baseModel);
            out.add(v.armModel);
            out.add(v.edgeModel);
            if (v.edgeGlowModel != null) {
                out.add(v.edgeGlowModel);
            }
        }

        for (GorillaVariant v : GorillaVariant.values()) {
            out.add(v.gauntletModel);
            if (v.gauntletGlowModel != null) {
                out.add(v.gauntletGlowModel);
            }
        }

        for (MonowireVariant v : MonowireVariant.values()) {
            out.add(v.emitterModel);
            out.add(v.emitterGlowModel);
        }

        for (PlsVariant v : PlsVariant.values()) {
            String base = v.armModel.getPath();
            for (String part : new String[]{"base", "hatch", "barrel"}) {
                out.add(id(base + "_" + part));
                out.add(id(base + "_" + part + "_glow"));
            }
        }

        out.add(id("sandevistan"));
        out.add(id("sandevistan_glow"));
        out.add(id("sandevistan_david"));
        out.add(id("sandevistan_david_glow"));
        return List.copyOf(out);
    }

    /** Extra top-level item models baked by the {@code ModelBakery} mixin. */
    public static List<ResourceLocation> extraModelIds() {
        return EXTRA_MODELS;
    }

    public static BakedModel model(ResourceLocation modelId) {
        BakedModel cached = MODELS.get(modelId);
        if (cached != null) {
            return cached;
        }
        ModelManager manager = Minecraft.getInstance().getModelManager();
        BakedModel baked = manager.getModel(ModelResourceLocation.inventory(modelId));
        if (baked == manager.getMissingModel() && MISSING_LOGGED.add(modelId)) {
            Sandevistan.LOGGER.warn("Cyberware attachment model missing: {}", modelId);
        }
        MODELS.put(modelId, baked);
        return baked;
    }

    private static ItemStack templateStack(ResourceLocation modelId) {
        return STACKS.computeIfAbsent(modelId, k -> new ItemStack(ModItems.SANDEVISTAN));
    }

    public static void submit(ResourceLocation modelId, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        if (modelId == null) {
            return;
        }
        BakedModel baked = model(modelId);
        if (baked == null) {
            return;
        }
        Minecraft.getInstance()
                .getItemRenderer()
                .render(templateStack(modelId), ItemDisplayContext.NONE, false, poseStack, buffers, light, overlay, baked);
    }

    private static List<BakedQuad> collectQuads(BakedModel model) {
        List<BakedQuad> quads = new ArrayList<>();
        RandomSource random = RandomSource.create(42L);
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            quads.addAll(model.getQuads(null, direction, random));
        }
        random.setSeed(42L);
        quads.addAll(model.getQuads(null, null, random));
        return quads;
    }

    /** Additive emissive pass of a glow model, matching 26.2's eyes() multi-layer submit. */
    public static void submitEmissive(ResourceLocation glowModelId, PoseStack poseStack, MultiBufferSource buffers, float strength) {
        if (glowModelId == null) {
            return;
        }
        BakedModel baked = model(glowModelId);
        if (baked == null) {
            return;
        }
        List<BakedQuad> quads = collectQuads(baked);
        if (quads.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        // Same centering as ItemRenderer.render for normal (non-emissive) attachment parts.
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        var pose = poseStack.last();
        // Clamp to two additive passes: huge strengths (active Sandevistan / charged arms)
        // previously stacked 4-5 full-bright passes and turned implants into neon blobs.
        float passes = Mth.clamp(strength, 0.0F, 1.8F);
        for (float left = passes; left > 0.01F; left--) {
            float c = Mth.clamp(left, 0.0F, 1.0F);
            var buffer = buffers.getBuffer(RenderTypes.eyes(InventoryMenu.BLOCK_ATLAS));
            for (BakedQuad quad : quads) {
                buffer.putBulkData(pose, quad, c, c, c, 1.0F, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
        poseStack.popPose();
    }
}

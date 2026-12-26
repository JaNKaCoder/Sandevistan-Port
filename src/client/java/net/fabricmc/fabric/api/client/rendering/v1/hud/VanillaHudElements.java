package net.fabricmc.fabric.api.client.rendering.v1.hud;

import net.minecraft.resources.ResourceLocation;

/** Identifiers for the vanilla HUD layers referenced by the mod. */
public final class VanillaHudElements {
    public static final ResourceLocation CROSSHAIR = id("crosshair");
    public static final ResourceLocation HOTBAR = id("hotbar");
    public static final ResourceLocation CHAT = id("chat");
    public static final ResourceLocation ARMOR_BAR = id("armor_bar");
    public static final ResourceLocation HEALTH_BAR = id("health_bar");
    public static final ResourceLocation FOOD_BAR = id("food_bar");
    public static final ResourceLocation AIR_BAR = id("air_bar");
    public static final ResourceLocation MOUNT_HEALTH = id("mount_health");
    public static final ResourceLocation INFO_BAR = id("info_bar");
    public static final ResourceLocation EXPERIENCE_LEVEL = id("experience_level");
    public static final ResourceLocation HELD_ITEM_TOOLTIP = id("held_item_tooltip");
    public static final ResourceLocation MOB_EFFECTS = id("mob_effects");
    public static final ResourceLocation OVERLAY_MESSAGE = id("overlay_message");
    public static final ResourceLocation TITLE_AND_SUBTITLE = id("title_and_subtitle");
    public static final ResourceLocation BOSS_BAR = id("boss_bar");
    public static final ResourceLocation DEBUG = id("debug");
    public static final ResourceLocation SCOREBOARD = id("scoreboard");
    public static final ResourceLocation SLEEP = id("sleep");
    public static final ResourceLocation DEMO = id("demo");

    private VanillaHudElements() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("minecraft", path);
    }
}

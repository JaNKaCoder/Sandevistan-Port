package com.smi7i.sandevistan;

import com.smi7i.sandevistan.mob.ModEntities;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;

public class ModItems {
   public static final ResourceKey<Item> SANDEVISTAN_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("sandevistan"));
   public static final Item SANDEVISTAN = (Item)Registry.register(
      BuiltInRegistries.ITEM, SANDEVISTAN_KEY, new SandevistanItem(false, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> SANDEVISTAN_DAVID_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("sandevistan_david"));
   public static final Item SANDEVISTAN_DAVID = (Item)Registry.register(
      BuiltInRegistries.ITEM, SANDEVISTAN_DAVID_KEY, new SandevistanItem(true, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> IMMUNOBLOCKER_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("immunoblocker"));
   public static final Item IMMUNOBLOCKER = (Item)Registry.register(
      BuiltInRegistries.ITEM, IMMUNOBLOCKER_KEY, new ImmunoblockerItem(new Properties().stacksTo(16))
   );
   public static final ResourceKey<Item> KIROSHI_OPTICS_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("kiroshi_optics"));
   public static final Item KIROSHI_OPTICS = (Item)Registry.register(
      BuiltInRegistries.ITEM, KIROSHI_OPTICS_KEY, new KiroshiItem(KiroshiType.BASIC, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> KIROSHI_SENTRY_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("kiroshi_sentry"));
   public static final Item KIROSHI_SENTRY = (Item)Registry.register(
      BuiltInRegistries.ITEM, KIROSHI_SENTRY_KEY, new KiroshiItem(KiroshiType.SENTRY, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> KIROSHI_ORACLE_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("kiroshi_oracle"));
   public static final Item KIROSHI_ORACLE = (Item)Registry.register(
      BuiltInRegistries.ITEM, KIROSHI_ORACLE_KEY, new KiroshiItem(KiroshiType.ORACLE, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> KIROSHI_BASILISK_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("kiroshi_basilisk"));
   public static final Item KIROSHI_BASILISK = (Item)Registry.register(
      BuiltInRegistries.ITEM, KIROSHI_BASILISK_KEY, new KiroshiItem(KiroshiType.BASILISK, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> FORTIFIED_ANKLES_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("fortified_ankles"));
   public static final Item FORTIFIED_ANKLES = (Item)Registry.register(
      BuiltInRegistries.ITEM, FORTIFIED_ANKLES_KEY, new Item(new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> LEEROY_LIGAMENT_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("leeroy_ligament_system"));
   public static final Item LEEROY_LIGAMENT_SYSTEM = (Item)Registry.register(
      BuiltInRegistries.ITEM, LEEROY_LIGAMENT_KEY, new Item(new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> MANTIS_BLADES_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("mantis_blades"));
   public static final Item MANTIS_BLADES = (Item)Registry.register(
      BuiltInRegistries.ITEM, MANTIS_BLADES_KEY, new MantisBladesItem(MantisVariant.PHYSICAL, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> MANTIS_BLADES_THERMAL_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("mantis_blades_thermal"));
   public static final Item MANTIS_BLADES_THERMAL = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      MANTIS_BLADES_THERMAL_KEY,
      new MantisBladesItem(MantisVariant.THERMAL, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> MANTIS_BLADES_ELECTRIC_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("mantis_blades_electric"));
   public static final Item MANTIS_BLADES_ELECTRIC = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      MANTIS_BLADES_ELECTRIC_KEY,
      new MantisBladesItem(MantisVariant.ELECTRIC, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> GORILLA_ARMS_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("gorilla_arms"));
   public static final Item GORILLA_ARMS = (Item)Registry.register(
      BuiltInRegistries.ITEM, GORILLA_ARMS_KEY, new GorillaArmsItem(GorillaVariant.PHYSICAL, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> GORILLA_ARMS_THERMAL_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("gorilla_arms_thermal"));
   public static final Item GORILLA_ARMS_THERMAL = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      GORILLA_ARMS_THERMAL_KEY,
      new GorillaArmsItem(GorillaVariant.THERMAL, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> GORILLA_ARMS_ELECTRIC_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("gorilla_arms_electric"));
   public static final Item GORILLA_ARMS_ELECTRIC = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      GORILLA_ARMS_ELECTRIC_KEY,
      new GorillaArmsItem(GorillaVariant.ELECTRIC, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> MONOWIRE_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("monowire"));
   public static final Item MONOWIRE = (Item)Registry.register(
      BuiltInRegistries.ITEM, MONOWIRE_KEY, new MonowireItem(MonowireVariant.PHYSICAL, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> MONOWIRE_THERMAL_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("monowire_thermal"));
   public static final Item MONOWIRE_THERMAL = (Item)Registry.register(
      BuiltInRegistries.ITEM, MONOWIRE_THERMAL_KEY, new MonowireItem(MonowireVariant.THERMAL, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> MONOWIRE_ELECTRIC_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("monowire_electric"));
   public static final Item MONOWIRE_ELECTRIC = (Item)Registry.register(
      BuiltInRegistries.ITEM, MONOWIRE_ELECTRIC_KEY, new MonowireItem(MonowireVariant.ELECTRIC, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> PLS_PHYSICAL_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("pls_physical"));
   public static final Item PLS_PHYSICAL = (Item)Registry.register(
      BuiltInRegistries.ITEM, PLS_PHYSICAL_KEY, new PlsItem(PlsVariant.PHYSICAL, new Properties().stacksTo(1).rarity(Rarity.RARE))
   );
   public static final ResourceKey<Item> PLS_THERMAL_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("pls_thermal"));
   public static final Item PLS_THERMAL = (Item)Registry.register(
      BuiltInRegistries.ITEM, PLS_THERMAL_KEY, new PlsItem(PlsVariant.THERMAL, new Properties().stacksTo(1).rarity(Rarity.RARE))
   );
   public static final ResourceKey<Item> PLS_ELECTRIC_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("pls_electric"));
   public static final Item PLS_ELECTRIC = (Item)Registry.register(
      BuiltInRegistries.ITEM, PLS_ELECTRIC_KEY, new PlsItem(PlsVariant.ELECTRIC, new Properties().stacksTo(1).rarity(Rarity.RARE))
   );
   public static final ResourceKey<Item> PLS_MAINE_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("pls_maine"));
   public static final Item PLS_MAINE = (Item)Registry.register(
      BuiltInRegistries.ITEM, PLS_MAINE_KEY, new PlsItem(PlsVariant.MAINE, new Properties().stacksTo(1).rarity(Rarity.EPIC))
   );
   public static final ResourceKey<Item> CYBERDECK_PARALINE_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("cyberdeck_paraline"));
   public static final Item CYBERDECK_PARALINE = (Item)Registry.register(
      BuiltInRegistries.ITEM, CYBERDECK_PARALINE_KEY, new CyberdeckItem(CyberdeckTier.PARALINE, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> CYBERDECK_RIPPLER_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("cyberdeck_rippler"));
   public static final Item CYBERDECK_RIPPLER = (Item)Registry.register(
      BuiltInRegistries.ITEM, CYBERDECK_RIPPLER_KEY, new CyberdeckItem(CyberdeckTier.RIPPLER, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> CYBERDECK_CAPRI_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("cyberdeck_capri"));
   public static final Item CYBERDECK_CAPRI = (Item)Registry.register(
      BuiltInRegistries.ITEM, CYBERDECK_CAPRI_KEY, new CyberdeckItem(CyberdeckTier.CAPRI, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> COGNITIVE_MESH_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("cognitive_mesh"));
   public static final Item COGNITIVE_MESH = (Item)Registry.register(
      BuiltInRegistries.ITEM, COGNITIVE_MESH_KEY, new SkinImplantItem(SkinImplantType.COGNITIVE_MESH, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> CARAPACE_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("carapace"));
   public static final Item CARAPACE = (Item)Registry.register(
      BuiltInRegistries.ITEM, CARAPACE_KEY, new SkinImplantItem(SkinImplantType.CARAPACE, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> NANO_PLATING_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("nano_plating"));
   public static final Item NANO_PLATING = (Item)Registry.register(
      BuiltInRegistries.ITEM, NANO_PLATING_KEY, new SkinImplantItem(SkinImplantType.NANO_PLATING, new Properties().stacksTo(1))
   );
   public static final ResourceKey<Item> ITEM_COMPONENT_TIER1_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("item_component_tier1"));
   public static final Item ITEM_COMPONENT_TIER1 = (Item)Registry.register(
      BuiltInRegistries.ITEM, ITEM_COMPONENT_TIER1_KEY, new Item(new Properties().stacksTo(64).rarity(Rarity.COMMON))
   );
   public static final ResourceKey<Item> ITEM_COMPONENT_TIER2_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("item_component_tier2"));
   public static final Item ITEM_COMPONENT_TIER2 = (Item)Registry.register(
      BuiltInRegistries.ITEM, ITEM_COMPONENT_TIER2_KEY, new Item(new Properties().stacksTo(64).rarity(Rarity.UNCOMMON))
   );
   public static final ResourceKey<Item> ITEM_COMPONENT_TIER3_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("item_component_tier3"));
   public static final Item ITEM_COMPONENT_TIER3 = (Item)Registry.register(
      BuiltInRegistries.ITEM, ITEM_COMPONENT_TIER3_KEY, new Item(new Properties().stacksTo(64).rarity(Rarity.RARE))
   );
   public static final ResourceKey<Item> ITEM_COMPONENT_TIER4_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("item_component_tier4"));
   public static final Item ITEM_COMPONENT_TIER4 = (Item)Registry.register(
      BuiltInRegistries.ITEM, ITEM_COMPONENT_TIER4_KEY, new Item(new Properties().stacksTo(64).rarity(Rarity.EPIC))
   );
   public static final ResourceKey<Item> ITEM_COMPONENT_TIER5_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("item_component_tier5"));
   public static final Item ITEM_COMPONENT_TIER5 = (Item)Registry.register(
      BuiltInRegistries.ITEM, ITEM_COMPONENT_TIER5_KEY, new Item(new Properties().stacksTo(64).rarity(Rarity.EPIC))
   );
   public static final ResourceKey<JukeboxSong> SONG_YOU_CANT_RUN_FROM_ME = ResourceKey.create(Registries.JUKEBOX_SONG, Sandevistan.id("you_cant_run_from_me"));
   public static final ResourceKey<JukeboxSong> SONG_WHOS_READY_FOR_TOMORROW = ResourceKey.create(
      Registries.JUKEBOX_SONG, Sandevistan.id("whos_ready_for_tomorrow")
   );
   public static final ResourceKey<JukeboxSong> SONG_I_REALLY_WANT_TO_STAY_AT_YOUR_HOUSE = ResourceKey.create(
      Registries.JUKEBOX_SONG, Sandevistan.id("i_really_want_to_stay_at_your_house")
   );
   public static final ResourceKey<JukeboxSong> SONG_HIGH_FOREVER = ResourceKey.create(Registries.JUKEBOX_SONG, Sandevistan.id("high_forever"));
   public static final ResourceKey<JukeboxSong> SONG_IN_LOVE_WITH_MYSELF = ResourceKey.create(Registries.JUKEBOX_SONG, Sandevistan.id("in_love_with_myself"));
   public static final ResourceKey<JukeboxSong> SONG_DAJ_MI_JESZCZE_JEDNA_SZANSE = ResourceKey.create(
      Registries.JUKEBOX_SONG, Sandevistan.id("daj_mi_jeszcze_jedna_szanse")
   );
   public static final Item MUSIC_DISC_YOU_CANT_RUN_FROM_ME = registerMusicDisc("music_disc_you_cant_run_from_me", SONG_YOU_CANT_RUN_FROM_ME);
   public static final Item MUSIC_DISC_WHOS_READY_FOR_TOMORROW = registerMusicDisc("music_disc_whos_ready_for_tomorrow", SONG_WHOS_READY_FOR_TOMORROW);
   public static final Item MUSIC_DISC_I_REALLY_WANT_TO_STAY_AT_YOUR_HOUSE = registerMusicDisc(
      "music_disc_i_really_want_to_stay_at_your_house", SONG_I_REALLY_WANT_TO_STAY_AT_YOUR_HOUSE
   );
   public static final Item MUSIC_DISC_HIGH_FOREVER = registerMusicDisc("music_disc_high_forever", SONG_HIGH_FOREVER);
   public static final Item MUSIC_DISC_IN_LOVE_WITH_MYSELF = registerMusicDisc("music_disc_in_love_with_myself", SONG_IN_LOVE_WITH_MYSELF);
   public static final Item MUSIC_DISC_DAJ_MI_JESZCZE_JEDNA_SZANSE = registerMusicDisc(
      "music_disc_daj_mi_jeszcze_jedna_szanse", SONG_DAJ_MI_JESZCZE_JEDNA_SZANSE
   );
   public static final ResourceKey<Item> MAELSTROM_GANGER_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("maelstrom_ganger_spawn_egg"));
   public static final Item MAELSTROM_GANGER_SPAWN_EGG = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      MAELSTROM_GANGER_SPAWN_EGG_KEY,
      new SpawnEggItem(ModEntities.MAELSTROM_GANGER, 0x8B0000, 0x1A1A1A, new Properties())
   );
   public static final ResourceKey<Item> ARASAKA_OPERATIVE_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("arasaka_operative_spawn_egg"));
   public static final Item ARASAKA_OPERATIVE_SPAWN_EGG = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      ARASAKA_OPERATIVE_SPAWN_EGG_KEY,
      new SpawnEggItem(ModEntities.ARASAKA_OPERATIVE, 0xB22222, 0x2B2B2B, new Properties())
   );
   public static final ResourceKey<Item> CYBERPSYCHO_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("cyberpsycho_spawn_egg"));
   public static final Item CYBERPSYCHO_SPAWN_EGG = (Item)Registry.register(
      BuiltInRegistries.ITEM, CYBERPSYCHO_SPAWN_EGG_KEY, new SpawnEggItem(ModEntities.CYBERPSYCHO, 0x8A2BE2, 0x111111, new Properties())
   );
   public static final ResourceKey<Item> RIPPERDOC_NPC_SPAWN_EGG_KEY = ResourceKey.create(Registries.ITEM, Sandevistan.id("ripperdoc_npc_spawn_egg"));
   public static final Item RIPPERDOC_NPC_SPAWN_EGG = (Item)Registry.register(
      BuiltInRegistries.ITEM,
      RIPPERDOC_NPC_SPAWN_EGG_KEY,
      new SpawnEggItem(ModEntities.RIPPERDOC_NPC, 0x20B2AA, 0x222222, new Properties())
   );
   public static final ResourceKey<CreativeModeTab> CYBERWARE_TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Sandevistan.id("cyberware"));
   public static final CreativeModeTab CYBERWARE_TAB = (CreativeModeTab)Registry.register(
      BuiltInRegistries.CREATIVE_MODE_TAB,
      CYBERWARE_TAB_KEY,
      FabricItemGroup.builder()
         .title(Component.translatable("itemGroup.sandevistan.cyberware"))
         .icon(() -> new ItemStack(SANDEVISTAN))
         .displayItems((parameters, output) -> {
            output.accept(SANDEVISTAN);
            output.accept(SANDEVISTAN_DAVID);
            output.accept(CYBERDECK_PARALINE);
            output.accept(CYBERDECK_RIPPLER);
            output.accept(CYBERDECK_CAPRI);
            output.accept(KIROSHI_OPTICS);
            output.accept(KIROSHI_SENTRY);
            output.accept(KIROSHI_ORACLE);
            output.accept(KIROSHI_BASILISK);
            output.accept(COGNITIVE_MESH);
            output.accept(CARAPACE);
            output.accept(NANO_PLATING);
            output.accept(FORTIFIED_ANKLES);
            output.accept(LEEROY_LIGAMENT_SYSTEM);
            output.accept(MANTIS_BLADES);
            output.accept(MANTIS_BLADES_THERMAL);
            output.accept(MANTIS_BLADES_ELECTRIC);
            output.accept(GORILLA_ARMS);
            output.accept(GORILLA_ARMS_THERMAL);
            output.accept(GORILLA_ARMS_ELECTRIC);
            output.accept(MONOWIRE);
            output.accept(MONOWIRE_THERMAL);
            output.accept(MONOWIRE_ELECTRIC);
            output.accept(PLS_PHYSICAL);
            output.accept(PLS_THERMAL);
            output.accept(PLS_ELECTRIC);
            output.accept(PLS_MAINE);
            output.accept(ITEM_COMPONENT_TIER1);
            output.accept(ITEM_COMPONENT_TIER2);
            output.accept(ITEM_COMPONENT_TIER3);
            output.accept(ITEM_COMPONENT_TIER4);
            output.accept(ITEM_COMPONENT_TIER5);
            output.accept(ModBlocks.RIPPERDOC_TABLE_ITEM);
            output.accept(ModBlocks.ARASAKA_CASE_ITEM);
            output.accept(IMMUNOBLOCKER);
            output.accept(ModBlocks.SKY_SHARD_ITEM);
            output.accept(MAELSTROM_GANGER_SPAWN_EGG);
            output.accept(ARASAKA_OPERATIVE_SPAWN_EGG);
            output.accept(CYBERPSYCHO_SPAWN_EGG);
            output.accept(RIPPERDOC_NPC_SPAWN_EGG);
            output.accept(MUSIC_DISC_YOU_CANT_RUN_FROM_ME);
            output.accept(MUSIC_DISC_WHOS_READY_FOR_TOMORROW);
            output.accept(MUSIC_DISC_I_REALLY_WANT_TO_STAY_AT_YOUR_HOUSE);
            output.accept(MUSIC_DISC_HIGH_FOREVER);
            output.accept(MUSIC_DISC_IN_LOVE_WITH_MYSELF);
            output.accept(MUSIC_DISC_DAJ_MI_JESZCZE_JEDNA_SZANSE);
         })
         .build()
   );

   public static void init() {
      ModCreativeCategory.assign(SANDEVISTAN, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(CYBERDECK_PARALINE, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(CYBERDECK_RIPPLER, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(KIROSHI_OPTICS, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(KIROSHI_SENTRY, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(KIROSHI_ORACLE, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(KIROSHI_BASILISK, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(COGNITIVE_MESH, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(CARAPACE, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(NANO_PLATING, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(FORTIFIED_ANKLES, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(LEEROY_LIGAMENT_SYSTEM, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(MANTIS_BLADES, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(MANTIS_BLADES_THERMAL, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(MANTIS_BLADES_ELECTRIC, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(GORILLA_ARMS, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(GORILLA_ARMS_THERMAL, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(GORILLA_ARMS_ELECTRIC, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(MONOWIRE, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(MONOWIRE_THERMAL, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(MONOWIRE_ELECTRIC, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(PLS_PHYSICAL, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(PLS_THERMAL, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(PLS_ELECTRIC, ModCreativeCategory.CYBERWARE);
      ModCreativeCategory.assign(SANDEVISTAN_DAVID, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(CYBERDECK_CAPRI, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(PLS_MAINE, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(MUSIC_DISC_YOU_CANT_RUN_FROM_ME, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(MUSIC_DISC_WHOS_READY_FOR_TOMORROW, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(MUSIC_DISC_I_REALLY_WANT_TO_STAY_AT_YOUR_HOUSE, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(MUSIC_DISC_HIGH_FOREVER, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(MUSIC_DISC_IN_LOVE_WITH_MYSELF, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(MUSIC_DISC_DAJ_MI_JESZCZE_JEDNA_SZANSE, ModCreativeCategory.EDGERUNNERS);
      ModCreativeCategory.assign(ITEM_COMPONENT_TIER1, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ITEM_COMPONENT_TIER2, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ITEM_COMPONENT_TIER3, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ITEM_COMPONENT_TIER4, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ITEM_COMPONENT_TIER5, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ModBlocks.RIPPERDOC_TABLE_ITEM, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ModBlocks.ARASAKA_CASE_ITEM, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(IMMUNOBLOCKER, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ModBlocks.SKY_SHARD_ITEM, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(MAELSTROM_GANGER_SPAWN_EGG, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(ARASAKA_OPERATIVE_SPAWN_EGG, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(CYBERPSYCHO_SPAWN_EGG, ModCreativeCategory.MISC);
      ModCreativeCategory.assign(RIPPERDOC_NPC_SPAWN_EGG, ModCreativeCategory.MISC);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
         entries.accept(MUSIC_DISC_YOU_CANT_RUN_FROM_ME);
         entries.accept(MUSIC_DISC_WHOS_READY_FOR_TOMORROW);
         entries.accept(MUSIC_DISC_I_REALLY_WANT_TO_STAY_AT_YOUR_HOUSE);
         entries.accept(MUSIC_DISC_HIGH_FOREVER);
         entries.accept(MUSIC_DISC_IN_LOVE_WITH_MYSELF);
         entries.accept(MUSIC_DISC_DAJ_MI_JESZCZE_JEDNA_SZANSE);
      });
   }

   private static Item registerMusicDisc(String id, ResourceKey<JukeboxSong> songKey) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Sandevistan.id(id));
      return (Item)Registry.register(
         BuiltInRegistries.ITEM, key, new Item(new Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(songKey))
      );
   }
}

package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.smi7i.sandevistan.CapriEmotion;
import com.smi7i.sandevistan.CyberdeckServer;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.AllowChat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import net.minecraft.network.chat.Component;

public final class CapriCommandsClient {
   public static KeyMapping CHAT_KEY;
   public static KeyMapping RADIAL_KEY;

   private CapriCommandsClient() {
   }

   public static void init(String category) {
      CapriConfig.load();
      // 1.21.1 keeps a single mapping per key, so optional Capri shortcuts must not share H/G with
      // the mech suit's injector and vortex. M and ; are unbound by the rest of the mod.
      CHAT_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.sandevistan.capri_chat", Type.KEYSYM, 293, category));
      RADIAL_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.sandevistan.capri_radial", Type.KEYSYM, 59, category));
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (mc.player != null) {
            if (CHAT_KEY != null) {
               while (CHAT_KEY.consumeClick()) {
                  if (mc.screen == null && !mc.player.isSpectator() && CyberdeckServer.hasCapri(mc.player) && !ClientSandevistanState.psychosis()) {
                     CompletableFuture<String> screenshotFuture = CapriAiBrain.captureScreenAsync(mc);
                     mc.setScreen(new CapriPromptScreen(screenshotFuture));
                  }
               }
            }

            if (RADIAL_KEY != null) {
               while (RADIAL_KEY.consumeClick()) {
                  if (mc.screen == null && !mc.player.isSpectator() && CyberdeckServer.hasCapri(mc.player) && !ClientSandevistanState.psychosis()) {
                     mc.setScreen(new CapriRadialMenuScreen());
                  }
               }
            }
         }
      });
      ClientSendMessageEvents.ALLOW_CHAT.register((AllowChat)message -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && CyberdeckServer.hasCapri(mc.player)) {
            String trimmed = message == null ? "" : message.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            String question = null;
            if (lower.startsWith("@капри ")) {
               question = trimmed.substring(7).trim();
            } else if (lower.startsWith("@capri ")) {
               question = trimmed.substring(7).trim();
            } else if (lower.equals("@капри") || lower.equals("@capri")) {
               question = lower.equals("@капри") ? "привет" : "hey";
            }

            if (question != null) {
               CapriDialogueManager.askCapri(question);
               return false;
            } else {
               return true;
            }
         } else {
            return true;
         }
      });
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, registryAccess) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal(
                                 "capri"
                              )
                              .then(ClientCommandManager.literal("ask").then(ClientCommandManager.argument("question", StringArgumentType.greedyString()).executes(ctx -> {
                                 String q = StringArgumentType.getString(ctx, "question");
                                 CapriDialogueManager.askCapri(q);
                                 return 1;
                              }))))
                           .then(((LiteralArgumentBuilder)ClientCommandManager.literal("scan").then(ClientCommandManager.literal("clear").executes(ctx -> {
                              CapriRadarClient.clear();
                              sendLocalChat("§d[CAPRI RADAR]§r Подсветка сканера очищена.");
                              return 1;
                           }))).then(((RequiredArgumentBuilder)ClientCommandManager.argument("target", StringArgumentType.word()).executes(ctx -> {
                              String target = StringArgumentType.getString(ctx, "target");
                              CapriRadarClient.requestScan(target, 32);
                              return 1;
                           })).then(ClientCommandManager.argument("radius", IntegerArgumentType.integer(12, 44)).executes(ctx -> {
                              String target = StringArgumentType.getString(ctx, "target");
                              int r = IntegerArgumentType.getInteger(ctx, "radius");
                              CapriRadarClient.requestScan(target, r);
                              return 1;
                           })))))
                        .then(ClientCommandManager.literal("test").executes(ctx -> {
                           CapriAiBrain.runDiagnosticTest(CapriCommandsClient::sendLocalChat);
                           return 1;
                        })))
                     .then(
                        ClientCommandManager.literal("clear")
                           .executes(
                              ctx -> {
                                 CapriAiBrain.clearHistory();
                                 boolean ru = CapriAiBrain.isRussianLocale(Minecraft.getInstance());
                                 String notice = ru
                                    ? "Память диалога очищена. Начинаем с чистого буфера, партнёр!"
                                    : "Dialog memory wiped. Starting from a clean buffer, partner!";
                                 sendLocalChat("§d[CAPRI]§r " + notice);
                                 CapriDialogueManager.showConfigNotice(notice, CapriEmotion.WINK);
                                 return 1;
                              }
                           )
                     ))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal("config")
                                    .then(
                                       ClientCommandManager.literal("url").then(ClientCommandManager.argument("value", StringArgumentType.greedyString()).executes(ctx -> {
                                          String v = CapriAiBrain.normalizeEndpointUrl(StringArgumentType.getString(ctx, "value"));
                                          CapriConfig cfg = CapriConfig.get();
                                          cfg.apiUrl = v;
                                          cfg.apiConfigured = !v.isBlank();
                                          CapriConfig.save();
                                          String notice = Component.translatable("capri.sandevistan.cmd.url_set", new Object[]{v}).getString();
                                          sendLocalChat("§d[CAPRI]§r " + notice);
                                          CapriDialogueManager.showConfigNotice(notice, CapriEmotion.WINK);
                                          return 1;
                                       }))
                                    ))
                                 .then(ClientCommandManager.literal("key").then(ClientCommandManager.argument("value", StringArgumentType.greedyString()).executes(ctx -> {
                                    String v = StringArgumentType.getString(ctx, "value").trim();
                                    CapriConfig cfg = CapriConfig.get();
                                    cfg.apiKey = !v.equalsIgnoreCase("none") && !v.equalsIgnoreCase("clear") ? v : "";
                                    cfg.apiConfigured = !cfg.apiKey.isBlank()
                                       || cfg.apiUrl != null && (cfg.apiUrl.contains("localhost") || cfg.apiUrl.contains("127.0.0.1"));
                                    CapriConfig.save();
                                    String notice = Component.translatable("capri.sandevistan.cmd.key_set").getString();
                                    sendLocalChat("§d[CAPRI]§r " + notice + " §7(" + CapriAiBrain.maskApiKey(cfg.apiKey) + ")");
                                    CapriDialogueManager.showConfigNotice(notice, CapriEmotion.STEALTH);
                                    return 1;
                                 }))))
                              .then(ClientCommandManager.literal("model").then(ClientCommandManager.argument("value", StringArgumentType.greedyString()).executes(ctx -> {
                                 String v = StringArgumentType.getString(ctx, "value").trim();
                                 CapriConfig cfg = CapriConfig.get();
                                 cfg.model = v;
                                 CapriConfig.save();
                                 String notice = Component.translatable("capri.sandevistan.cmd.model_set", new Object[]{v}).getString();
                                 sendLocalChat("§d[CAPRI]§r " + notice);
                                 CapriDialogueManager.showConfigNotice(notice, CapriEmotion.SMIRK);
                                 return 1;
                              }))))
                           .then(ClientCommandManager.literal("offline").executes(ctx -> {
                              CapriConfig cfg = CapriConfig.get();
                              cfg.apiConfigured = false;
                              cfg.apiKey = "";
                              CapriConfig.save();
                              String notice = Component.translatable("capri.sandevistan.cmd.offline").getString();
                              sendLocalChat("§d[CAPRI]§r " + notice);
                              CapriDialogueManager.showConfigNotice(notice, CapriEmotion.WINK);
                              return 1;
                           })))
                        .then(ClientCommandManager.literal("status").executes(ctx -> {
                           CapriConfig cfg = CapriConfig.get();
                           String mode = cfg.shouldUseLlm() ? "LLM: " + cfg.model : "OFFLINE";
                           String notice = Component.translatable("capri.sandevistan.cmd.status", new Object[]{mode}).getString();
                           sendLocalChat("§d[CAPRI]§r " + notice + " §7| URL: " + cfg.apiUrl + " | Key: " + CapriAiBrain.maskApiKey(cfg.apiKey));
                           CapriDialogueManager.showConfigNotice(notice, CapriEmotion.SMIRK);
                           return 1;
                        }))
                  )
            )
         );
   }

   private static void sendLocalChat(String message) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.sendSystemMessage(Component.literal(message));
      }
   }
}

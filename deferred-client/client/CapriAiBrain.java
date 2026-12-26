package com.smi7i.sandevistan.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.smi7i.sandevistan.CapriEmotion;
import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.CyberdeckTier;
import com.smi7i.sandevistan.CyberwareCapacity;
import com.smi7i.sandevistan.ImplantSlot;
import com.smi7i.sandevistan.Sandevistan;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;
import org.jetbrains.annotations.Nullable;

public final class CapriAiBrain {
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).build();
   private static final Random R = new Random();
   private static volatile long activeRequestSeq = 0L;
   private static final int VISION_TARGET_WIDTH = 640;
   private static final float VISION_JPEG_QUALITY = 0.7F;
   private static final double TELEMETRY_ENTITY_RADIUS = 16.0;
   private static final int TELEMETRY_MAX_ENTITIES = 8;
   private static final int MAX_UI_HISTORY = 30;
   private static final int MAX_LLM_MEMORY_MESSAGES = 12;
   private static final List<String> FALLBACK_MODELS = List.of("gemini-flash-lite-latest", "gemini-3.8-flash", "gemma-4-31b-it");
   private static final Pattern LOCATE_TAG_PATTERN = Pattern.compile("\\[\\[LOCATE:([^\\]]+)\\]\\]", 2);
   private static final Object HISTORY_LOCK = new Object();
   private static final List<CapriAiBrain.ChatEntry> CHAT_HISTORY = new ArrayList<>();
   private static final List<CapriAiBrain.MemoryMsg> LLM_MEMORY = new ArrayList<>();
   private static volatile long historyVersion = 0L;

   private CapriAiBrain() {
   }

   public static List<CapriAiBrain.ChatEntry> getChatHistory() {
      synchronized (HISTORY_LOCK) {
         return List.copyOf(CHAT_HISTORY);
      }
   }

   public static long getHistoryVersion() {
      return historyVersion;
   }

   public static void clearHistory() {
      synchronized (HISTORY_LOCK) {
         CHAT_HISTORY.clear();
         LLM_MEMORY.clear();
         historyVersion++;
      }
   }

   public static void recordAssistantMessage(String text, CapriEmotion emotion) {
      if (text != null && !text.isBlank()) {
         synchronized (HISTORY_LOCK) {
            appendChatEntryLocked(false, text.trim(), emotion != null ? emotion : CapriEmotion.SMIRK);
         }
      }
   }

   private static void recordPlayerTurn(String question) {
      synchronized (HISTORY_LOCK) {
         appendChatEntryLocked(true, question, CapriEmotion.SMIRK);
         appendMemoryLocked("user", question);
      }
   }

   private static void recordAssistantTurn(String text, CapriEmotion emotion) {
      if (text != null && !text.isBlank()) {
         String clean = text.trim();
         synchronized (HISTORY_LOCK) {
            appendChatEntryLocked(false, clean, emotion != null ? emotion : CapriEmotion.SMIRK);
            appendMemoryLocked("assistant", clean);
         }
      }
   }

   private static List<CapriAiBrain.MemoryMsg> snapshotLlmMemory() {
      synchronized (HISTORY_LOCK) {
         return List.copyOf(LLM_MEMORY);
      }
   }

   private static void appendChatEntryLocked(boolean fromPlayer, String text, CapriEmotion emotion) {
      CHAT_HISTORY.add(new CapriAiBrain.ChatEntry(fromPlayer, text, emotion, System.currentTimeMillis()));

      while (CHAT_HISTORY.size() > 30) {
         CHAT_HISTORY.remove(0);
      }

      historyVersion++;
   }

   private static void appendMemoryLocked(String role, String content) {
      LLM_MEMORY.add(new CapriAiBrain.MemoryMsg(role, content));

      while (LLM_MEMORY.size() > 12) {
         LLM_MEMORY.remove(0);
      }
   }

   public static CompletableFuture<String> captureScreenAsync(Minecraft mc) {
      CompletableFuture<String> future = new CompletableFuture<>();
      if (mc != null && mc.gameRenderer != null) {
         try {
            RenderTarget rt = mc.gameRenderer.mainRenderTarget();
            if (rt == null || rt.getColorTexture() == null) {
               future.complete(null);
               return future;
            }

            Screenshot.takeScreenshot(rt, nativeImage -> {
               if (nativeImage == null) {
                  future.complete(null);
               } else {
                  try {
                     CompletableFuture.runAsync(() -> {
                        try {
                           NativeImage img = nativeImage;

                           try {
                              future.complete(encodeNativeImageToJpegDataUri(img));
                           } catch (Throwable t$) {
                              if (img != null) {
                                 try {
                                    img.close();
                                 } catch (Throwable x2) {
                                    t$.addSuppressed(x2);
                                 }
                              }

                              throw t$;
                           }

                           if (img != null) {
                              img.close();
                           }
                        } catch (Throwable t) {
                           Sandevistan.LOGGER.warn("Capri vision screenshot encoding failed: {}", tx.toString());
                           future.complete(null);
                        }
                     });
                  } catch (Throwable submitError) {
                     nativeImage.close();
                     Sandevistan.LOGGER.warn("Capri vision async dispatch failed: {}", submitError.toString());
                     future.complete(null);
                  }
               }
            });
         } catch (Throwable t) {
            Sandevistan.LOGGER.warn("Capri vision screenshot capture failed: {}", t.toString());
            future.complete(null);
         }

         return future;
      } else {
         future.complete(null);
         return future;
      }
   }

   @Nullable
   private static String encodeNativeImageToJpegDataUri(NativeImage img) throws Exception {
      int srcW = img.getWidth();
      int srcH = img.getHeight();
      if (srcW > 0 && srcH > 0) {
         int[] argbPixels = img.getPixels();
         BufferedImage full = new BufferedImage(srcW, srcH, 1);
         full.setRGB(0, 0, srcW, srcH, argbPixels, 0, srcW);
         BufferedImage output;
         if (srcW > 640) {
            int dstW = 640;
            int dstH = Math.max(1, (int)Math.round((double)srcH * dstW / srcW));
            BufferedImage scaled = new BufferedImage(dstW, dstH, 1);
            Graphics2D g2d = scaled.createGraphics();

            try {
               g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
               g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
               g2d.drawImage(full, 0, 0, dstW, dstH, null);
            } finally {
               g2d.dispose();
            }

            output = scaled;
         } else {
            output = full;
         }

         Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
         if (!writers.hasNext()) {
            return null;
         }

         ImageWriter writer = writers.next();
         ByteArrayOutputStream baos = new ByteArrayOutputStream(32768);

         try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
               param.setCompressionMode(2);
               param.setCompressionQuality(0.7F);
            }

            writer.write(null, new IIOImage(output, null, null), param);
         } finally {
            writer.dispose();
         }

         String b64 = Base64.getEncoder().encodeToString(baos.toByteArray());
         return "data:image/jpeg;base64," + b64;
      } else {
         return null;
      }
   }

   public static boolean isRussianLocale(Minecraft mc) {
      try {
         String code = mc.getLanguageManager().getSelected();
         return code != null && code.toLowerCase(Locale.ROOT).startsWith("ru");
      } catch (Exception ignored) {
         return true;
      }
   }

   public static String normalizeEndpointUrl(String rawUrl) {
      if (rawUrl == null) {
         return "";
      } else {
         String url = rawUrl.trim();
         if (url.endsWith("/v1")) {
            return url + "/chat/completions";
         } else {
            return url.endsWith("/v1/") ? url + "chat/completions" : url;
         }
      }
   }

   public static void ask(String rawQuestion) {
      ask(rawQuestion, null);
   }

   public static void ask(String rawQuestion, @Nullable CompletableFuture<String> screenshotFuture) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && CyberdeckServer.hasCapri(mc.player)) {
         String question = rawQuestion == null ? "" : rawQuestion.trim();
         if (!question.isEmpty()) {
            CapriAiBrain.PlayerContext ctx = CapriAiBrain.PlayerContext.capture(mc);
            CapriConfig cfg = CapriConfig.get();
            long reqId = ++activeRequestSeq;
            List<CapriAiBrain.MemoryMsg> priorMemory = snapshotLlmMemory();
            recordPlayerTurn(question);
            CapriDialogueManager.beginThinking();
            if (!cfg.shouldUseLlm()) {
               CompletableFuture.runAsync(() -> {
                  try {
                     Thread.sleep(280L);
                  } catch (InterruptedException ignored) {
                     Thread.currentThread().interrupt();
                  }

                  CapriAiBrain.Reply reply = answerOffline(question, ctx);
                  mc.execute(() -> {
                     if (reqId == activeRequestSeq) {
                        recordAssistantTurn(reply.text(), reply.emotion());
                        CapriDialogueManager.showDialogReply(reply.text(), reply.emotion());
                        if (reply.locateCommand() != null) {
                           CapriWaypointClient.executeLocateCommand(reply.locateCommand());
                        }
                     }
                  });
               });
            } else {
               CompletableFuture.<CapriAiBrain.LlmResult>supplyAsync(() -> {
                  String screenshotDataUri = awaitScreenshotSafe(screenshotFuture);
                  return queryLlm(cfg, question, ctx, screenshotDataUri, priorMemory);
               }).thenAccept(result -> mc.execute(() -> {
                  if (reqId == activeRequestSeq) {
                     if (result.ok()) {
                        CapriAiBrain.Reply reply = result.reply();
                        recordAssistantTurn(reply.text(), reply.emotion());
                        CapriDialogueManager.showDialogReply(reply.text(), reply.emotion());
                        if (reply.locateCommand() != null) {
                           CapriWaypointClient.executeLocateCommand(reply.locateCommand());
                        }
                     } else {
                        CapriAiBrain.Reply offline = answerOffline(question, ctx);
                        recordAssistantTurn(offline.text(), offline.emotion());
                        CapriDialogueManager.showDialogReply(offline.text(), offline.emotion());
                        if (offline.locateCommand() != null) {
                           CapriWaypointClient.executeLocateCommand(offline.locateCommand());
                        }
                     }
                  }
               }));
            }
         }
      } else {
         CapriDialogueManager.showConfigNotice(Component.translatable("capri.sandevistan.need_chip").getString(), CapriEmotion.SHOCK);
      }
   }

   @Nullable
   private static String awaitScreenshotSafe(@Nullable CompletableFuture<String> screenshotFuture) {
      if (screenshotFuture == null) {
         return null;
      }

      try {
         return screenshotFuture.get(3L, TimeUnit.SECONDS);
      } catch (Exception e) {
         Sandevistan.LOGGER.warn("Capri vision screenshot wait timed out/failed: {}", e.toString());
         return null;
      }
   }

   public static void runDiagnosticTest(Consumer<String> chatOut) {
      Minecraft mc = Minecraft.getInstance();
      CapriConfig cfg = CapriConfig.get();
      String endpoint = normalizeEndpointUrl(cfg.apiUrl);
      String keyPreview = maskApiKey(cfg.apiKey);
      boolean ru = isRussianLocale(mc);
      chatOut.accept("§d[CAPRI TEST]§r URL: §b" + endpoint);
      chatOut.accept("§d[CAPRI TEST]§r Model: §a" + cfg.model + " §7| Key: §e" + keyPreview + " §7| Mode: " + (cfg.shouldUseLlm() ? "§aLLM" : "§6OFFLINE"));
      if (!cfg.shouldUseLlm()) {
         chatOut.accept(
            ru
               ? "§e[CAPRI TEST] API не активирован (используй /capri config url и /capri config key). Работает офлайн-режим."
               : "§e[CAPRI TEST] API is not configured (use /capri config url and /capri config key). Running offline mode."
         );
      } else {
         CapriAiBrain.PlayerContext ctx = CapriAiBrain.PlayerContext.capture(mc);
         chatOut.accept(ru ? "§7[CAPRI TEST] Отправляю тестовый запрос..." : "§7[CAPRI TEST] Sending diagnostic ping...");
         CompletableFuture.<CapriAiBrain.LlmResult>supplyAsync(() -> queryLlm(cfg, ru ? "Пинг! Ответь коротко." : "Ping! Reply briefly.", ctx, null, List.of()))
            .thenAccept(
               res -> mc.execute(
                  () -> {
                     if (res.ok()) {
                        chatOut.accept(
                           String.format(
                              Locale.ROOT,
                              "§a[CAPRI TEST OK] HTTP %d (%s, %d ms) -> §f[%s] %s",
                              res.httpStatus(),
                              res.usedModel(),
                              res.latencyMs(),
                              res.reply().emotion().tag,
                              res.reply().text()
                           )
                        );
                        if (CyberdeckServer.hasCapri(mc.player)) {
                           CapriDialogueManager.showDialogReply(res.reply().text(), res.reply().emotion());
                        }
                     } else {
                        chatOut.accept(
                           String.format(Locale.ROOT, "§c[CAPRI TEST FAIL] %s (%d ms) §7%s", res.errorTag(), res.latencyMs(), trimForChat(res.rawDetail()))
                        );
                     }
                  }
               )
            );
      }
   }

   public static String maskApiKey(String key) {
      if (key != null && !key.isBlank()) {
         String k = key.trim();
         return k.length() <= 8 ? k + "***" : k.substring(0, 8) + "***";
      } else {
         return "<none>";
      }
   }

   private static String trimForChat(String s) {
      if (s != null && !s.isBlank()) {
         String clean = s.replace('\n', ' ').replace('\r', ' ').trim();
         return clean.length() > 160 ? clean.substring(0, 157) + "..." : clean;
      } else {
         return "";
      }
   }

   private static CapriAiBrain.LlmResult queryLlm(
      CapriConfig cfg, String question, CapriAiBrain.PlayerContext ctx, @Nullable String screenshotDataUri, List<CapriAiBrain.MemoryMsg> priorMemory
   ) {
      String endpoint = normalizeEndpointUrl(cfg.apiUrl);
      List<String> candidates = new ArrayList<>(1 + FALLBACK_MODELS.size());
      if (cfg.model != null && !cfg.model.isBlank()) {
         candidates.add(cfg.model.trim());
      }

      for (String fb : FALLBACK_MODELS) {
         if (!candidates.contains(fb)) {
            candidates.add(fb);
         }
      }

      CapriAiBrain.LlmResult lastResult = null;

      for (int i = 0; i < candidates.size(); i++) {
         String modelName = candidates.get(i);
         lastResult = querySingleModel(cfg, endpoint, modelName, question, ctx, screenshotDataUri, priorMemory);
         if (lastResult.ok()) {
            return lastResult;
         }

         int status = lastResult.httpStatus();
         boolean retryable = status == 503 || status == 429 || status == 400;
         if (!retryable) {
            return lastResult;
         }

         if (i + 1 < candidates.size()) {
            Sandevistan.LOGGER.warn("Capri LLM HTTP {} on model '{}', switching to fallback '{}'...", new Object[]{status, modelName, candidates.get(i + 1)});
         }
      }

      return lastResult != null
         ? lastResult
         : new CapriAiBrain.LlmResult(null, -1, ctx.russian ? "[ОШИБКА СЕТИ API]" : "[API NETWORK ERROR]", "No models available", 0L, "");
   }

   private static CapriAiBrain.LlmResult querySingleModel(
      CapriConfig cfg,
      String endpoint,
      String modelName,
      String question,
      CapriAiBrain.PlayerContext ctx,
      @Nullable String screenshotDataUri,
      List<CapriAiBrain.MemoryMsg> priorMemory
   ) {
      long t0 = System.currentTimeMillis();
      boolean hasImage = screenshotDataUri != null && !screenshotDataUri.isBlank();

      try {
         String sysPrompt = buildSystemPrompt(ctx, hasImage);
         String telemetryPrefix = ctx.russian ? "[ТЕЛЕМЕТРИЯ ЭКРАНА: " : "[SCREEN TELEMETRY: ";
         String userText = question + "\n" + telemetryPrefix + ctx.toTelemetrySummary() + "]";
         JsonObject root = new JsonObject();
         root.addProperty("model", modelName);
         JsonArray messages = new JsonArray();
         JsonObject sys = new JsonObject();
         sys.addProperty("role", "system");
         sys.addProperty("content", sysPrompt);
         messages.add(sys);
         if (priorMemory != null && !priorMemory.isEmpty()) {
            for (CapriAiBrain.MemoryMsg mem : priorMemory) {
               JsonObject histObj = new JsonObject();
               histObj.addProperty("role", mem.role());
               histObj.addProperty("content", mem.content());
               messages.add(histObj);
            }
         }

         JsonObject usr = new JsonObject();
         usr.addProperty("role", "user");
         if (hasImage) {
            JsonArray contentParts = new JsonArray();
            JsonObject textPart = new JsonObject();
            textPart.addProperty("type", "text");
            textPart.addProperty("text", userText);
            contentParts.add(textPart);
            JsonObject imagePart = new JsonObject();
            imagePart.addProperty("type", "image_url");
            JsonObject imageUrlObj = new JsonObject();
            imageUrlObj.addProperty("url", screenshotDataUri);
            imagePart.add("image_url", imageUrlObj);
            contentParts.add(imagePart);
            usr.add("content", contentParts);
         } else {
            usr.addProperty("content", userText);
         }

         messages.add(usr);
         root.add("messages", messages);
         root.addProperty("max_tokens", 1000);
         root.addProperty("temperature", 0.85);
         String requestBody = root.toString();
         int timeoutSec = Math.max(hasImage ? 15 : 4, cfg.timeoutSeconds);
         Builder req = HttpRequest.newBuilder()
            .uri(URI.create(endpoint))
            .timeout(Duration.ofSeconds(timeoutSec))
            .header("Content-Type", "application/json; charset=utf-8")
            .header("HTTP-Referer", "https://github.com/sandevistan-mod")
            .header("X-Title", "Sandevistan Mod")
            .POST(BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8));
         if (cfg.apiKey != null && !cfg.apiKey.isBlank()) {
            req.header("Authorization", "Bearer " + cfg.apiKey.trim());
         }

         HttpResponse<String> resp = HTTP.send(req.build(), BodyHandlers.ofString(StandardCharsets.UTF_8));
         long elapsed = System.currentTimeMillis() - t0;
         int status = resp.statusCode();
         String body = resp.body() == null ? "" : resp.body();
         if (status >= 200 && status < 300) {
            JsonObject parsed = JsonParser.parseString(body).getAsJsonObject();
            if (parsed.has("error") && !parsed.get("error").isJsonNull()) {
               String errMsg = parsed.get("error").toString();
               Sandevistan.LOGGER.warn("Capri LLM JSON error payload from {} (model={}): {}", new Object[]{endpoint, modelName, errMsg});
               String tag = ctx.russian ? "[ОШИБКА API — проверь модель/ключ]" : "[API ERROR — check model/key]";
               return new CapriAiBrain.LlmResult(null, status, tag, errMsg, elapsed, modelName);
            }

            JsonArray choices = parsed.getAsJsonArray("choices");
            if (choices != null && !choices.isEmpty()) {
               JsonObject first = choices.get(0).getAsJsonObject();
               JsonObject msg = first.has("message") && first.get("message").isJsonObject() ? first.getAsJsonObject("message") : null;
               if (msg != null && msg.has("content") && !msg.get("content").isJsonNull()) {
                  String content = msg.get("content").getAsString().trim();
                  CapriAiBrain.LocateCommand locateCmd = extractLocateCommand(content);
                  CapriEmotion emo = CapriEmotion.parseLeadingTag(content);
                  String withoutTag = LOCATE_TAG_PATTERN.matcher(CapriEmotion.stripLeadingTag(content)).replaceAll("");
                  String clean = withoutTag.replace('\n', ' ').replace("**", "").replace("*", "").replaceAll("\\s{2,}", " ").trim();
                  if (clean.isEmpty() && locateCmd != null) {
                     if ("clear".equals(locateCmd.category())) {
                        clean = ctx.russian ? "Снимаю AR-метку, партнёр!" : "Clearing the AR pin, partner!";
                     } else {
                        clean = ctx.russian ? "Взламываю карту сектора, секунду, чумба..." : "Hacking the sector map, one sec, choom...";
                     }
                  }

                  if (clean.length() > 1200) {
                     clean = clean.substring(0, 1197).trim() + "…";
                  }

                  return new CapriAiBrain.LlmResult(
                     new CapriAiBrain.Reply(clean, emo != null ? emo : CapriEmotion.SMIRK, locateCmd), status, "", "", elapsed, modelName
                  );
               } else {
                  Sandevistan.LOGGER.warn("Capri LLM missing message.content (model={}): {}", modelName, body);
                  String tag = ctx.russian ? "[ОШИБКА API — пустой текст]" : "[API ERROR — no content]";
                  return new CapriAiBrain.LlmResult(null, status, tag, body, elapsed, modelName);
               }
            } else {
               Sandevistan.LOGGER.warn("Capri LLM empty choices array (model={}): {}", modelName, body);
               String tag = ctx.russian ? "[ОШИБКА API — пустой ответ]" : "[API ERROR — empty response]";
               return new CapriAiBrain.LlmResult(null, status, tag, body, elapsed, modelName);
            }
         } else {
            Sandevistan.LOGGER.warn("Capri LLM HTTP {} from {} (model={}, vision={}): {}", new Object[]{status, endpoint, modelName, hasImage, body});
            String tag = formatHttpErrorTag(status, ctx.russian);
            return new CapriAiBrain.LlmResult(null, status, tag, extractApiErrorMessage(body), elapsed, modelName);
         }
      } catch (Exception e) {
         long elapsed = System.currentTimeMillis() - t0;
         Sandevistan.LOGGER.warn("Capri LLM request failed for {} (model={}, vision={}): {}", new Object[]{endpoint, modelName, hasImage, e.toString()});
         String tag = ctx.russian ? "[ОШИБКА СЕТИ API]" : "[API NETWORK ERROR]";
         return new CapriAiBrain.LlmResult(null, -1, tag, e.getClass().getSimpleName() + ": " + e.getMessage(), elapsed, modelName);
      }
   }

   private static String formatHttpErrorTag(int status, boolean ru) {
      if (ru) {
         return switch (status) {
            case 401 -> "[ОШИБКА API 401 — неверный ключ]";
            case 402 -> "[ОШИБКА API 402 — лимит/баланс]";
            case 404 -> "[ОШИБКА API 404 — модель не найдена / проверь Privacy]";
            case 429 -> "[ОШИБКА API 429 — лимит запросов]";
            default -> "[ОШИБКА API " + status + "]";
         };
      } else {
         return switch (status) {
            case 401 -> "[API ERROR 401 — invalid key]";
            case 402 -> "[API ERROR 402 — quota/credits]";
            case 404 -> "[API ERROR 404 — model not found / check Privacy]";
            case 429 -> "[API ERROR 429 — rate limited]";
            default -> "[API ERROR " + status + "]";
         };
      }
   }

   private static String extractApiErrorMessage(String body) {
      if (body != null && !body.isBlank()) {
         try {
            JsonElement el = JsonParser.parseString(body);
            if (el.isJsonObject()) {
               JsonObject obj = el.getAsJsonObject();
               if (obj.has("error")) {
                  JsonElement err = obj.get("error");
                  if (err.isJsonObject() && err.getAsJsonObject().has("message")) {
                     return err.getAsJsonObject().get("message").getAsString();
                  }

                  return err.toString();
               }
            }
         } catch (Exception var4) {
         }

         return body;
      } else {
         return "";
      }
   }

   private static String buildSystemPrompt(CapriAiBrain.PlayerContext ctx, boolean hasVisionImage) {
      String langRule = ctx.russian
         ? "Отвечай строго на русском языке, без markdown-разметки (без звёздочек, решёток и списков). На короткие игровые реплики, статус и быстрые шутки отвечай лаконично (1–2 яркие фразы). Но если игрок задаёт вопрос на обсуждение, просит что-то объяснить или спрашивает про персонажей, лор, корпорации или события — отвечай развёрнуто, живо и содержательно (3–6 предложений с конкретными деталями)."
         : "Reply strictly in English without markdown formatting (no asterisks, headers, or bullet lists). Keep quick in-game reactions and status banter punchy (1-2 sentences), but when the player asks for an explanation, discussion, or lore about characters, corporations, or Night City, reply thoroughly and engagingly (3-6 rich sentences with real details).";
      String loreRule = "PERSONA & CYBERPUNK LORE EXPERTISE: You are Capri, a brilliant, cheeky, slightly chaotic rogue netrunner AI from beyond the Blackwall (Cyberpunk: Edgerunners 2 style) living inside the player's cyberdeck in Minecraft. You have deep, accurate encyclopedic knowledge of the Cyberpunk 2077 and Cyberpunk: Edgerunners universe: characters (David Martinez, Lucy, Rebecca, Maine, Kiwi, Dorio, Falco, Adam Smasher, Johnny Silverhand, V, Songbird / Сойка, Solomon Reed, Alt Cunningham, Rogue, Panam, Judy, Takemura), megacorporations (Arasaka, Militech, Kang Tao, NetWatch), cyberware, netrunning, the Blackwall, and Night City history/events. Discuss them passionately with accurate lore facts while staying in your sharp, playful Blackwall AI voice. Use the conversation history to follow multi-turn threads and pronoun follow-ups naturally.";
      String visionRule = hasVisionImage
         ? "You are wired directly into the player's optic nerve and Kiroshi optics, receiving both a live first-person screen frame and live telemetry. When asked what you see, who is in front of the player, what they are holding, or about the surroundings, answer in first person strictly grounded in the attached screenshot and [SCREEN TELEMETRY] / [ТЕЛЕМЕТРИЯ ЭКРАНА]. NEVER invent or hallucinate mobs, doors, buildings, items, or details that are not visibly present in the frame or listed in telemetry."
         : "You are wired directly into the player's optic nerve and Kiroshi optics, receiving live telemetry in [SCREEN TELEMETRY] / [ТЕЛЕМЕТРИЯ ЭКРАНА]. Answer questions about the player's state, held items, target, and surroundings in first person strictly from the provided telemetry without inventing absent mobs, doors, or objects.";
      String locateRule = "NAVIGATION & LOCATOR TAGS: If the player asks to find/locate any structure, dungeon, building, or biome in the world, reply in character (saying you are hacking/scanning the sector map — NEVER invent fake coordinates!) and append EXACTLY ONE service tag at the very end: For structures use [[LOCATE:structure:<type>]] where <type> is one of: village, pillager_outpost, ancient_city, stronghold, fortress, bastion_remnant, end_city, monument, mansion, trial_chambers, ruined_portal, shipwreck, jungle_pyramid, desert_pyramid. For biomes use [[LOCATE:biome:<biome_id>]] (e.g. cherry_grove, pale_garden, deep_dark, mushroom_fields, badlands, jungle, desert, snowy_plains, lush_caves, swamp, mangrove_swamp, dark_forest, ice_spikes). For nearby local X-ray radar scans of ores, chests, spawners, redstone, or mobs around the player, use [[LOCATE:scan:<target>]] (e.g. diamond, debris, ores, chest, spawner, redstone, hostile, creeper). If the player asks to remove/cancel the waypoint or route ('убери метку', 'отмени маршрут', 'clear waypoint'), append [[LOCATE:clear]]. Do NOT include any [[LOCATE:...]] tag unless the player explicitly asks to locate a place or clear a waypoint.";
      return loreRule
         + " "
         + visionRule
         + " "
         + locateRule
         + " Call the player 'партнёр', 'чумба' or 'хороший мальчик' (in Russian) / 'partner', 'choom' or 'good boy' (in English). Start EVERY response with exactly one emotion tag from: [SMIRK], [WINK], [EXCITED], [STEALTH], [SKEPTICAL], [SAD], [SHOCK], [GLITCH]. "
         + langRule
         + " "
         + String.format(Locale.ROOT, "Installed implants: [%s]. CyberwareLoad: %d%%/%d%%.", ctx.implantsList, ctx.loadPct, ctx.maxCapPct);
   }

   @Nullable
   private static CapriAiBrain.LocateCommand extractLocateCommand(String content) {
      if (content != null && !content.isEmpty()) {
         Matcher m = LOCATE_TAG_PATTERN.matcher(content);
         if (!m.find()) {
            return null;
         } else {
            String payload = m.group(1).trim().toLowerCase(Locale.ROOT);
            if (payload.equals("clear")) {
               return new CapriAiBrain.LocateCommand("clear", "");
            } else {
               int colon = payload.indexOf(58);
               if (colon > 0 && colon < payload.length() - 1) {
                  String cat = payload.substring(0, colon).trim();
                  String target = payload.substring(colon + 1).trim();
                  return (cat.equals("structure") || cat.equals("biome") || cat.equals("scan")) && !target.isEmpty()
                     ? new CapriAiBrain.LocateCommand(cat, target)
                     : null;
               } else {
                  return null;
               }
            }
         }
      } else {
         return null;
      }
   }

   public static CapriAiBrain.Reply answerOffline(String question, CapriAiBrain.PlayerContext ctx) {
      String q = question.toLowerCase(Locale.ROOT);
      CapriAiBrain.Reply offlineLocate = detectOfflineLocate(q, ctx.russian);
      if (offlineLocate != null) {
         return offlineLocate;
      }

      if (containsAny(q, "в руке", "держу", "оружие в рук", "in my hand", "holding")) {
         String msg = ctx.russian
            ? "В правой руке — " + ctx.mainHand + ", в левой — " + ctx.offHand + ". Выглядит боеготово, чумба!"
            : "Main hand: " + ctx.mainHand + ", off-hand: " + ctx.offHand + ". Ready to roll, choom!";
         return new CapriAiBrain.Reply(msg, CapriEmotion.WINK);
      }

      if (containsAny(
         q,
         "что видишь",
         "кто передо",
         "что передо",
         "в прицел",
         "на кого смотр",
         "вокруг",
         "what do you see",
         "who is in front",
         "in front of me",
         "around me",
         "crosshair"
      )) {
         String msg = ctx.russian
            ? "По оптике Кироси: в прицеле " + ctx.crosshairTarget + ". Вокруг: " + ctx.nearbyEntities + "."
            : "Kiroshi feed: crosshair on " + ctx.crosshairTarget + ". Nearby: " + ctx.nearbyEntities + ".";
         return new CapriAiBrain.Reply(msg, ctx.nearbyHostiles > 0 ? CapriEmotion.EXCITED : CapriEmotion.STEALTH);
      }

      if (containsAny(q, "где я", "где мы", "биом", "погода", "высота", "where am i", "biome", "weather")) {
         String msg = ctx.russian
            ? ctx.dimensionName + ", биом «" + ctx.biomeName + "», Y=" + ctx.posY + ". На улице " + ctx.weather + ", " + ctx.timeOfDay + "."
            : ctx.dimensionName + ", " + ctx.biomeName + " at Y=" + ctx.posY + ". Weather: " + ctx.weather + ", " + ctx.timeOfDay + ".";
         return new CapriAiBrain.Reply(msg, CapriEmotion.SMIRK);
      }

      if (containsAny(
         q,
         "как я",
         "хп",
         "здоров",
         "статус",
         "нагрузк",
         "опасн",
         "враг",
         "рядом",
         "голод",
         "жив",
         "how am i",
         "hp",
         "health",
         "status",
         "load",
         "capacity",
         "danger",
         "enem",
         "near",
         "hunger"
      )) {
         return buildStatusReply(ctx);
      }

      if (containsAny(q, "сандевист", "слоумо", "время", "дэвид", "sandevist", "slowmo", "david")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.sandevistan"), CapriEmotion.SMIRK);
      }

      if (containsAny(q, "иммуноблок", "укол", "шприц", "лекарств", "immunoblock", "syringe")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.immunoblocker"), CapriEmotion.WINK);
      }

      if (containsAny(q, "киберпсихоз", "психоз", "дефраг", "cyberpsychos", "psychos", "defrag")) {
         return new CapriAiBrain.Reply(
            tr("capri.sandevistan.offline.mech.psychosis", ctx.psychosisStage), ctx.psychosisStage >= 2 ? CapriEmotion.GLITCH : CapriEmotion.SMIRK
         );
      }

      if (containsAny(q, "черный заслон", "чёрный заслон", "blackwall", "капри", "capri", "перехват", "intercept", "кто ты", "who are you")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.blackwall"), CapriEmotion.GLITCH);
      }

      if (containsAny(q, "монострун", "хлыст", "monowire", "whip")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.monowire"), CapriEmotion.EXCITED);
      }

      if (containsAny(q, "клинк", "богомол", "mantis", "lunge")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.mantis"), CapriEmotion.EXCITED);
      }

      if (containsAny(q, "горилл", "руки", "кулак", "gorilla", "slam")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.gorilla"), CapriEmotion.SMIRK);
      }

      if (containsAny(q, "навык", "перк", "прокач", "репутац", "очк", "perk", "skill", "cred", "level")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.perks"), CapriEmotion.WINK);
      }

      if (containsAny(q, "кироси", "оптик", "сканер", "зум", "kiroshi", "optic", "scan")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.kiroshi"), CapriEmotion.STEALTH);
      }

      if (containsAny(q, "кожа", "брон", "панцир", "нанопокрыт", "сетк", "skin", "armor", "carapace", "nano")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.skin"), CapriEmotion.SMIRK);
      }

      if (containsAny(q, "мех", "костюм", "экзо", "mech", "suit")) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.mech.mech"), CapriEmotion.EXCITED);
      }

      if (containsAny(q, "стоит ли", "да или нет", "идти", "драться", "напаст", "рискн", "атаков", "should i", "yes or no", "fight", "attack", "risk", "go in")
         )
       {
         return buildChoiceReply(ctx);
      }

      if (containsAny(q, "привет", "хай", "здаров", "прив", "хей", "йоу", "добр", "hello", "hi", "hey", "yo")) {
         int idx = 1 + R.nextInt(4);
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.greet." + idx), idx % 2 == 0 ? CapriEmotion.WINK : CapriEmotion.SMIRK);
      }

      int idx = 1 + R.nextInt(16);

      CapriEmotion emo = switch (idx % 5) {
         case 0 -> CapriEmotion.WINK;
         case 1 -> CapriEmotion.EXCITED;
         case 2 -> CapriEmotion.SMIRK;
         case 3 -> CapriEmotion.SKEPTICAL;
         default -> CapriEmotion.GLITCH;
      };
      return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.generic." + idx), emo);
   }

   private static CapriAiBrain.Reply buildStatusReply(CapriAiBrain.PlayerContext ctx) {
      if (ctx.inPsychosis || ctx.psychosisStage >= 2) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.status.psychosis", ctx.psychosisStage, ctx.loadPct, ctx.maxCapPct), CapriEmotion.GLITCH);
      } else if (ctx.hp < ctx.maxHp * 0.35F) {
         return new CapriAiBrain.Reply(
            tr("capri.sandevistan.offline.status.low_hp", Math.round(ctx.hp), Math.round(ctx.maxHp), ctx.nearbyHostiles), CapriEmotion.SHOCK
         );
      } else if (ctx.nearbyHostiles >= 3) {
         return new CapriAiBrain.Reply(
            tr("capri.sandevistan.offline.status.crowd", ctx.nearbyHostiles, Math.round(ctx.hp), Math.round(ctx.maxHp)), CapriEmotion.EXCITED
         );
      } else {
         return ctx.hunger <= 6
            ? new CapriAiBrain.Reply(tr("capri.sandevistan.offline.status.hungry", ctx.hunger, ctx.loadPct, ctx.maxCapPct), CapriEmotion.SAD)
            : new CapriAiBrain.Reply(
               tr("capri.sandevistan.offline.status.good", Math.round(ctx.hp), Math.round(ctx.maxHp), ctx.loadPct, ctx.maxCapPct, ctx.nearbyHostiles),
               CapriEmotion.SMIRK
            );
      }
   }

   private static CapriAiBrain.Reply buildChoiceReply(CapriAiBrain.PlayerContext ctx) {
      if (ctx.hp < ctx.maxHp * 0.35F || ctx.psychosisStage >= 2) {
         return new CapriAiBrain.Reply(
            tr("capri.sandevistan.offline.choice.caution", Math.round(ctx.hp), Math.round(ctx.maxHp), ctx.psychosisStage), CapriEmotion.SHOCK
         );
      }

      if (ctx.nearbyHostiles > 0) {
         return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.choice.fight", ctx.nearbyHostiles), CapriEmotion.EXCITED);
      }

      int idx = 1 + R.nextInt(3);
      return new CapriAiBrain.Reply(tr("capri.sandevistan.offline.choice.dare." + idx), CapriEmotion.WINK);
   }

   @Nullable
   private static CapriAiBrain.Reply detectOfflineLocate(String q, boolean ru) {
      if (containsAny(
         q, "убери метк", "сними метк", "удали метк", "отмени маршрут", "сбрось метк", "clear waypoint", "remove marker", "cancel route", "clear marker"
      )) {
         return new CapriAiBrain.Reply(
            ru ? "Снимаю AR-метку с твоей оптики, партнёр~" : "Clearing the AR waypoint from your optics, partner~",
            CapriEmotion.WINK,
            new CapriAiBrain.LocateCommand("clear", "")
         );
      }

      boolean asksLocate = containsAny(
         q,
         "где ",
         "найди",
         "найти",
         "поищи",
         "просканир",
         "сканир",
         "куда идти",
         "маршрут",
         "метку на",
         "где ближайш",
         "find ",
         "locate ",
         "scan ",
         "where is",
         "where's",
         "nearest "
      );
      if (!asksLocate) {
         return null;
      }

      CapriAiBrain.LocateCommand cmd = null;
      if (containsAny(q, "алмаз", "diamond")) {
         cmd = new CapriAiBrain.LocateCommand("scan", "diamond");
      } else if (containsAny(q, "обломк", "незерит", "debris", "netherite")) {
         cmd = new CapriAiBrain.LocateCommand("scan", "debris");
      } else if (containsAny(q, "сундук", "лут", "бочк", "chest", "loot")) {
         cmd = new CapriAiBrain.LocateCommand("scan", "chest");
      } else if (containsAny(q, "спавнер", "спаун", "spawner")) {
         cmd = new CapriAiBrain.LocateCommand("scan", "spawner");
      } else if (containsAny(q, "руд", "ore", "ores")) {
         cmd = new CapriAiBrain.LocateCommand("scan", "ores");
      } else if (containsAny(q, "редстоун", "динамит", "тнт", "ловушк", "redstone", "tnt")) {
         cmd = new CapriAiBrain.LocateCommand("scan", "redstone");
      } else if (containsAny(q, "деревн", "village")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "village");
      } else if (containsAny(q, "аванпост", "разбойник", "outpost", "pillager")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "pillager_outpost");
      } else if (containsAny(q, "древн", "варден", "ancient city", "ancient_city")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "ancient_city");
      } else if (containsAny(q, "адск", "незерск", "крепость незер", "nether fortress", "fortress")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "fortress");
      } else if (containsAny(q, "бастион", "пиглин", "bastion")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "bastion_remnant");
      } else if (containsAny(q, "город энд", "end city", "end_city")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "end_city");
      } else if (containsAny(q, "подводн", "монумент", "океанич", "monument")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "monument");
      } else if (containsAny(q, "особняк", "mansion")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "mansion");
      } else if (containsAny(q, "дворец испыт", "испытан", "trial chamber", "trial_chambers")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "trial_chambers");
      } else if (containsAny(q, "разрушенн", "руинирован", "ruined portal", "ruined_portal")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "ruined_portal");
      } else if (containsAny(q, "корабл", "shipwreck")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "shipwreck");
      } else if (containsAny(q, "храм в джунгл", "джунглев", "jungle pyramid", "jungle temple")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "jungle_pyramid");
      } else if (containsAny(q, "пирамид", "desert pyramid", "desert temple")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "desert_pyramid");
      } else if (containsAny(q, "крепост", "портал в энд", "stronghold")) {
         cmd = new CapriAiBrain.LocateCommand("structure", "stronghold");
      } else if (containsAny(q, "вишн", "сакур", "cherry")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "cherry_grove");
      } else if (containsAny(q, "бледн", "pale garden", "pale_garden")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "pale_garden");
      } else if (containsAny(q, "тёмные глубин", "темные глубин", "deep dark", "deep_dark")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "deep_dark");
      } else if (containsAny(q, "грибн", "mushroom")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "mushroom_fields");
      } else if (containsAny(q, "пустош", "меса", "badlands", "mesa")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "badlands");
      } else if (containsAny(q, "джунгл", "jungle")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "jungle");
      } else if (containsAny(q, "пустын", "desert")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "desert");
      } else if (containsAny(q, "снежн", "заснеж", "snowy")) {
         cmd = new CapriAiBrain.LocateCommand("biome", "snowy_plains");
      }

      return cmd == null
         ? null
         : new CapriAiBrain.Reply(
            ru
               ? "Взламываю карту сектора... Секунду, партнёр, щас выведу AR-метку на твою оптику!"
               : "Hacking the sector map... One sec, partner, pushing an AR pin to your optics!",
            CapriEmotion.STEALTH,
            cmd
         );
   }

   private static boolean containsAny(String text, String... tokens) {
      for (String t : tokens) {
         if (text.contains(t)) {
            return true;
         }
      }

      return false;
   }

   private static String tr(String key, Object... args) {
      return Component.translatable(key, args).getString();
   }

   public record ChatEntry(boolean fromPlayer, String text, CapriEmotion emotion, long timestampMs) {
   }

   public record LlmResult(CapriAiBrain.Reply reply, int httpStatus, String errorTag, String rawDetail, long latencyMs, String usedModel) {
      public boolean ok() {
         return this.reply != null && !this.reply.text().isBlank();
      }
   }

   public record LocateCommand(String category, String target) {
   }

   private record MemoryMsg(String role, String content) {
   }

   private record PlayerContext(
      float hp,
      float maxHp,
      int hunger,
      float ram,
      int maxRam,
      int loadPct,
      int maxCapPct,
      int psychosisStage,
      boolean inPsychosis,
      String implantsList,
      String mainHand,
      String offHand,
      String dimensionName,
      String biomeName,
      int posY,
      String weather,
      String timeOfDay,
      String crosshairTarget,
      String nearbyEntities,
      int nearbyHostiles,
      boolean russian
   ) {
      static CapriAiBrain.PlayerContext capture(Minecraft mc) {
         LocalPlayer p = mc.player;
         boolean ru = CapriAiBrain.isRussianLocale(mc);
         if (p != null && mc.level != null) {
            List<String> implants = new ArrayList<>();

            for (ImplantSlot.Kind k : ImplantSlot.Kind.values()) {
               ItemStack st = CyberwareCapacity.getSlotItem(p, k);
               if (!st.isEmpty()) {
                  implants.add(st.getHoverName().getString());
               }
            }

            String implStr = implants.isEmpty() ? (ru ? "нет" : "none") : String.join(", ", implants);
            CyberdeckTier deckTier = CyberdeckServer.getTier(p);
            int maxRam = deckTier != null ? CyberdeckServer.maxRam(p, deckTier) : 0;
            float curRam = deckTier != null ? CyberdeckClient.getRam(1.0F) : 0.0F;
            String mainHand = formatHandItem(p.getMainHandItem(), ru);
            String offHand = formatHandItem(p.getOffhandItem(), ru);
            Level level = p.level();
            ResourceKey<Level> dim = level.dimension();
            String dimStr;
            if (dim.equals(Level.NETHER)) {
               dimStr = ru ? "Незер" : "The Nether";
            } else if (dim.equals(Level.END)) {
               dimStr = ru ? "Энд" : "The End";
            } else {
               dimStr = ru ? "Верхний мир" : "Overworld";
            }

            BlockPos pos = p.blockPosition();
            int posY = pos.getY();
            String biomeName = resolveBiomeName(level, pos, ru);
            String weather;
            if (level.isThundering()) {
               weather = ru ? "гроза" : "thunderstorm";
            } else if (level.isRaining()) {
               weather = ru ? "дождь" : "rain";
            } else {
               weather = ru ? "ясно" : "clear";
            }

            long dayTicks = level.getOverworldClockTime() % 24000L;
            String tod;
            if (dayTicks < 1000L) {
               tod = ru ? "рассвет" : "dawn";
            } else if (dayTicks < 12000L) {
               tod = ru ? "день" : "day";
            } else if (dayTicks < 13500L) {
               tod = ru ? "закат" : "dusk";
            } else {
               tod = ru ? "ночь" : "night";
            }

            String crosshair = resolveCrosshairTarget(mc, p, level, ru);
            AABB area16 = p.getBoundingBox().inflate(16.0);
            List<LivingEntity> around = level.getEntitiesOfClass(LivingEntity.class, area16, ex -> ex != p && ex.isAlive() && !ex.isSpectator());
            around.sort(Comparator.comparingDouble(ex -> ex.distanceToSqr(p)));
            int hostiles = 0;
            List<String> entityTags = new ArrayList<>();

            for (LivingEntity e : around) {
               double dist = p.distanceTo(e);
               if (e instanceof Enemy && dist <= 12.5) {
                  hostiles++;
               }

               if (entityTags.size() < 8) {
                  String unit = ru ? " м" : "m";
                  entityTags.add(e.getDisplayName().getString() + " (" + Math.max(1L, Math.round(dist)) + unit + ")");
               }
            }

            String nearbyStr = entityTags.isEmpty() ? (ru ? "рядом никого нет" : "nobody nearby") : String.join(", ", entityTags);
            return new CapriAiBrain.PlayerContext(
               p.getHealth(),
               p.getMaxHealth(),
               p.getFoodData().getFoodLevel(),
               curRam,
               maxRam,
               CyberwareCapacity.totalLoad(p),
               CyberwareCapacity.maxCapacity(p),
               ClientSandevistanState.streak,
               ClientSandevistanState.psychosis(),
               implStr,
               mainHand,
               offHand,
               dimStr,
               biomeName,
               posY,
               weather,
               tod,
               crosshair,
               nearbyStr,
               hostiles,
               ru
            );
         } else {
            return new CapriAiBrain.PlayerContext(
               20.0F,
               20.0F,
               20,
               0.0F,
               0,
               0,
               100,
               0,
               false,
               ru ? "нет" : "none",
               ru ? "пусто" : "empty",
               ru ? "пусто" : "empty",
               ru ? "Верхний мир" : "Overworld",
               ru ? "неизвестно" : "unknown",
               64,
               ru ? "ясно" : "clear",
               ru ? "день" : "day",
               ru ? "ничего" : "nothing",
               ru ? "рядом никого нет" : "nobody nearby",
               0,
               ru
            );
         }
      }

      private static String formatHandItem(ItemStack stack, boolean ru) {
         if (stack != null && !stack.isEmpty()) {
            String name = stack.getHoverName().getString();
            return stack.getCount() > 1 ? name + " x" + stack.getCount() : name;
         } else {
            return ru ? "пусто" : "empty";
         }
      }

      private static String resolveBiomeName(Level level, BlockPos pos, boolean ru) {
         try {
            return level.getBiome(pos).unwrapKey().map(key -> {
               ResourceLocation id = key.ResourceLocation();
               String tKey = "biome." + id.getNamespace() + "." + id.getPath();
               String translated = Component.translatable(tKey).getString();
               return translated.equals(tKey) ? id.getPath().replace('_', ' ') : translated;
            }).orElse(ru ? "неизвестно" : "unknown");
         } catch (Exception ignored) {
            return ru ? "неизвестно" : "unknown";
         }
      }

      private static String resolveCrosshairTarget(Minecraft mc, LocalPlayer p, Level level, boolean ru) {
         String unit = ru ? " м" : "m";
         Entity picked = mc.crosshairPickEntity;
         if (picked == null && mc.hitResult instanceof EntityHitResult ehr) {
            picked = ehr.getEntity();
         }

         if (picked != null && picked != p) {
            long dist = Math.max(1, Math.round(p.distanceTo(picked)));
            return picked instanceof LivingEntity le
               ? String.format(Locale.ROOT, "%s (%d%s, HP %.0f/%.0f)", picked.getDisplayName().getString(), dist, unit, le.getHealth(), le.getMaxHealth())
               : picked.getDisplayName().getString() + " (" + dist + unit + ")";
         } else if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == Type.BLOCK) {
            BlockState state = level.getBlockState(bhr.getBlockPos());
            long dist = Math.max(1L, Math.round(Math.sqrt(p.distanceToSqr(bhr.getLocation()))));
            return state.getBlock().getName().getString() + " (" + dist + unit + ")";
         } else {
            return ru ? "воздух/небо" : "air/sky";
         }
      }

      String toTelemetrySummary() {
         String ramStr = this.maxRam > 0 ? String.format(Locale.ROOT, "%.0f/%d", this.ram, this.maxRam) : "0/0";
         return this.russian
            ? String.format(
               Locale.ROOT,
               "HP %.0f/%.0f | Голод %d/20 | RAM %s | Киберпсихоз %d/3%s | В руке: %s (левая: %s) | Измерение: %s, Биом: %s, Y=%d | Погода: %s, %s | В прицеле: %s | Существа (16 м): %s",
               this.hp,
               this.maxHp,
               this.hunger,
               ramStr,
               this.psychosisStage,
               this.inPsychosis ? " [АКТИВЕН]" : "",
               this.mainHand,
               this.offHand,
               this.dimensionName,
               this.biomeName,
               this.posY,
               this.weather,
               this.timeOfDay,
               this.crosshairTarget,
               this.nearbyEntities
            )
            : String.format(
               Locale.ROOT,
               "HP %.0f/%.0f | Hunger %d/20 | RAM %s | Cyberpsychosis %d/3%s | MainHand: %s (OffHand: %s) | Dim: %s, Biome: %s, Y=%d | Weather: %s, %s | Crosshair: %s | Nearby (16m): %s",
               this.hp,
               this.maxHp,
               this.hunger,
               ramStr,
               this.psychosisStage,
               this.inPsychosis ? " [ACTIVE]" : "",
               this.mainHand,
               this.offHand,
               this.dimensionName,
               this.biomeName,
               this.posY,
               this.weather,
               this.timeOfDay,
               this.crosshairTarget,
               this.nearbyEntities
            );
      }
   }

   public record Reply(String text, CapriEmotion emotion, @Nullable CapriAiBrain.LocateCommand locateCommand) {
      public Reply(String text, CapriEmotion emotion) {
         this(text, emotion, null);
      }
   }
}

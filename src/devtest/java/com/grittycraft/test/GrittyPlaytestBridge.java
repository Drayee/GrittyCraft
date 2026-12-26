package com.grittycraft.test;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.grittycraft.compat.GrittyInventoryScreen;
import com.grittycraft.menu.GrindScreen;
import com.grittycraft.menu.WorkbenchScreen;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Lightweight dev-only HTTP control bridge bound strictly to 127.0.0.1.
 * Used during live runClient verification to create worlds, run commands, open screens,
 * inspect player state, and save screenshots into build/playtest-reports/screenshots/.
 */
public final class GrittyPlaytestBridge {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static HttpServer server;

    private GrittyPlaytestBridge() {
    }

    public static void start() {
        if (server != null) return;
        try {
            int port = Integer.getInteger("grittycraft.bridgePort", 0);
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
            int actualPort = server.getAddress().getPort();

            server.createContext("/state", GrittyPlaytestBridge::handleState);
            server.createContext("/create_world", GrittyPlaytestBridge::handleCreateWorld);
            server.createContext("/cmd", GrittyPlaytestBridge::handleCommand);
            server.createContext("/open_inventory", GrittyPlaytestBridge::handleOpenInventory);
            server.createContext("/close_screen", GrittyPlaytestBridge::handleCloseScreen);
            server.createContext("/screenshot", GrittyPlaytestBridge::handleScreenshot);
            server.createContext("/stop", GrittyPlaytestBridge::handleStop);
            server.start();

            String dir = System.getProperty("grittycraft.playtestReportDir", "build/playtest-reports");
            Path outDir = Path.of(dir);
            Files.createDirectories(outDir);
            Files.writeString(outDir.resolve("bridge-port.txt"), String.valueOf(actualPort), StandardCharsets.UTF_8);
            GrittyDevTestMod.LOGGER.info("GrittyPlaytestBridge listening on http://127.0.0.1:{}", actualPort);
        } catch (Exception e) {
            GrittyDevTestMod.LOGGER.error("Failed to start GrittyPlaytestBridge", e);
        }
    }

    private static <T> T onClient(java.util.function.Supplier<T> task) throws Exception {
        CompletableFuture<T> fut = new CompletableFuture<>();
        Minecraft.getInstance().execute(() -> {
            try {
                fut.complete(task.get());
            } catch (Throwable t) {
                fut.completeExceptionally(t);
            }
        });
        return fut.get(30, TimeUnit.SECONDS);
    }

    private static void sendJson(HttpExchange ex, int code, Object payload) throws IOException {
        byte[] bytes = GSON.toJson(payload).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(HttpExchange ex) {
        Map<String, String> map = new LinkedHashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = java.net.URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
                String v = java.net.URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
                map.put(k, v);
            }
        }
        return map;
    }

    private static void handleState(HttpExchange ex) throws IOException {
        try {
            Map<String, Object> state = onClient(() -> {
                Minecraft mc = Minecraft.getInstance();
                Map<String, Object> m = new LinkedHashMap<>();
                Screen screen = mc.screen;
                m.put("screen", screen == null ? "NONE" : screen.getClass().getName());
                m.put("isGrittyInventory", screen instanceof GrittyInventoryScreen);
                m.put("isWorkbench", screen instanceof WorkbenchScreen);
                m.put("isGrind", screen instanceof GrindScreen);
                m.put("inWorld", mc.level != null && mc.player != null);
                if (mc.player != null) {
                    LocalPlayer p = mc.player;
                    m.put("x", p.getX());
                    m.put("y", p.getY());
                    m.put("z", p.getZ());
                    m.put("yaw", p.getYRot());
                    m.put("pitch", p.getXRot());
                    m.put("health", p.getHealth());
                    m.put("food", p.getFoodData().getFoodLevel());
                    m.put("mainHand", BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString());
                    List<String> inv = new ArrayList<>();
                    for (int i = 0; i < 9; i++) {
                        var st = p.getInventory().getItem(i);
                        if (!st.isEmpty()) {
                            inv.add(i + ":" + BuiltInRegistries.ITEM.getKey(st.getItem()) + "x" + st.getCount());
                        }
                    }
                    m.put("hotbar", inv);
                }
                return m;
            });
            sendJson(ex, 200, state);
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", String.valueOf(e)));
        }
    }

    private static void handleCreateWorld(HttpExchange ex) throws IOException {
        try {
            Map<String, String> q = parseQuery(ex);
            String name = q.getOrDefault("name", "playtest_" + System.currentTimeMillis());
            long seed = Long.parseLong(q.getOrDefault("seed", System.getProperty("grittycraft.playtestSeed", "1001")));
            boolean ok = onClient(() -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null) return false;
                LevelSettings ls = new LevelSettings(
                        name, GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                WorldOptions opts = new WorldOptions(seed, true, false);
                mc.createWorldOpenFlows().createFreshLevel(
                        name, ls, opts, WorldPresets::createNormalWorldDimensions, mc.screen);
                return true;
            });
            sendJson(ex, 200, Map.of("ok", ok, "name", name, "seed", seed));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", String.valueOf(e)));
        }
    }

    private static void handleCommand(HttpExchange ex) throws IOException {
        try {
            Map<String, String> q = parseQuery(ex);
            String cmd = q.getOrDefault("cmd", "");
            if (cmd.startsWith("/")) cmd = cmd.substring(1);
            final String finalCmd = cmd;
            boolean ok = onClient(() -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null || mc.player.connection == null) return false;
                mc.player.connection.sendCommand(finalCmd);
                return true;
            });
            sendJson(ex, 200, Map.of("ok", ok, "cmd", finalCmd));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", String.valueOf(e)));
        }
    }

    private static void handleOpenInventory(HttpExchange ex) throws IOException {
        try {
            String screenClass = onClient(() -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player == null) return "NO_PLAYER";
                mc.setScreen(new InventoryScreen(mc.player));
                return mc.screen == null ? "NONE" : mc.screen.getClass().getName();
            });
            sendJson(ex, 200, Map.of("screen", screenClass));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", String.valueOf(e)));
        }
    }

    private static void handleCloseScreen(HttpExchange ex) throws IOException {
        try {
            onClient(() -> {
                Minecraft.getInstance().setScreen(null);
                return true;
            });
            sendJson(ex, 200, Map.of("ok", true));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", String.valueOf(e)));
        }
    }

    private static void handleScreenshot(HttpExchange ex) throws IOException {
        try {
            Map<String, String> q = parseQuery(ex);
            String name = q.getOrDefault("name", "shot_" + System.currentTimeMillis() + ".png");
            String dir = System.getProperty("grittycraft.playtestReportDir", "build/playtest-reports");
            Path shotDir = Path.of(dir, "screenshots");
            Files.createDirectories(shotDir);
            Path target = shotDir.resolve(name);

            CompletableFuture<String> done = new CompletableFuture<>();
            Minecraft.getInstance().execute(() -> {
                try {
                    Minecraft mc = Minecraft.getInstance();
                    var img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
                    img.writeToFile(target);
                    img.close();
                    done.complete(target.toAbsolutePath().toString());
                } catch (Throwable t) {
                    done.completeExceptionally(t);
                }
            });
            String savedPath = done.get(15, TimeUnit.SECONDS);
            sendJson(ex, 200, Map.of("ok", true, "path", savedPath));
        } catch (Exception e) {
            sendJson(ex, 500, Map.of("error", String.valueOf(e)));
        }
    }

    private static void handleStop(HttpExchange ex) throws IOException {
        sendJson(ex, 200, Map.of("ok", true));
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().stop());
    }
}

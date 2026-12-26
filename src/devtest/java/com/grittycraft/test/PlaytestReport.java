package com.grittycraft.test;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Records structured test results for each playtest round and writes JSON to build/playtest-reports/.
 */
public final class PlaytestReport {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Map<String, Object>> TESTS = new ArrayList<>();
    private static final List<String> FINDINGS = new ArrayList<>();
    private static final long START_MS = System.currentTimeMillis();

    private PlaytestReport() {
    }

    public static synchronized void recordPass(String testName, String detail, long durationMs) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("test", testName);
        entry.put("status", "PASS");
        entry.put("durationMs", durationMs);
        entry.put("detail", detail);
        TESTS.add(entry);
        flush();
    }

    public static synchronized void recordFail(String testName, String error, long durationMs) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("test", testName);
        entry.put("status", "FAIL");
        entry.put("durationMs", durationMs);
        entry.put("error", error);
        TESTS.add(entry);
        flush();
    }

    public static synchronized void recordFinding(String finding) {
        FINDINGS.add(finding);
        flush();
    }

    public static synchronized void flush() {
        try {
            String dir = System.getProperty("grittycraft.playtestReportDir", "build/playtest-reports");
            String round = System.getProperty("grittycraft.playtestRound", "dev");
            Path outDir = Path.of(dir);
            Files.createDirectories(outDir);
            Path outFile = outDir.resolve("round-" + round + ".json");

            long passed = TESTS.stream().filter(m -> "PASS".equals(m.get("status"))).count();
            long failed = TESTS.stream().filter(m -> "FAIL".equals(m.get("status"))).count();

            Map<String, Object> root = new LinkedHashMap<>();
            root.put("round", round);
            root.put("seed", System.getProperty("grittycraft.playtestSeed", "1001"));
            root.put("standalone", Boolean.parseBoolean(System.getProperty("grittycraft.playtestStandalone", "false")));
            root.put("timestamp", Instant.now().toString());
            root.put("elapsedMs", System.currentTimeMillis() - START_MS);
            root.put("passed", passed);
            root.put("failed", failed);
            root.put("total", TESTS.size());
            root.put("findings", FINDINGS);
            root.put("tests", TESTS);

            Files.writeString(outFile, GSON.toJson(root), StandardCharsets.UTF_8);
        } catch (Exception e) {
            GrittyDevTestMod.LOGGER.warn("Failed to flush playtest report: {}", e.getMessage());
        }
    }
}

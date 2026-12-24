package com.grittycraft.compat;

import net.neoforged.fml.ModList;

/**
 * Central place for optional-mod detection.
 *
 * <p>Rules for weak dependencies in GrittyCraft:
 * <ul>
 *   <li>Never reference optional-mod classes from this class (or from any code that runs without that mod).</li>
 *   <li>Always guard calls to an adapter with one of the {@code isXxx()} checks below.</li>
 *   <li>Each adapter lives in its own class so the JVM only loads it when the mod is present.</li>
 * </ul>
 */
public final class CompatHooks {
    public static final String EXDEORUM = "exdeorum";

    public static boolean isLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    public static boolean exDeorum() {
        return isLoaded(EXDEORUM);
    }

    private CompatHooks() {
    }
}

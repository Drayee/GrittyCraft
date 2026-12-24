package com.grittycraft.compat;

import com.grittycraft.compat.exdeorum.ExDeorumSieveCompat;
import com.grittycraft.processing.sieve.SieveDrop;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Gate for external sieve recipe sources. The actual Ex Deorum adapter is only loaded
 * when the {@code exdeorum} mod is present; otherwise everything falls back to the
 * internal {@code grittycraft:sieve} recipe type.
 */
public final class SieveCompat {
    /**
     * Returns sieve drops contributed by installed optional mods (currently Ex Deorum).
     * Safe to call on both client and server; returns an empty list when no optional mod is loaded.
     */
    public static List<SieveDrop> findExternalDrops(Level level, ItemStack input) {
        if (CompatHooks.exDeorum()) {
            return ExDeorumSieveCompat.findDrops(level, input);
        }
        return List.of();
    }

    private SieveCompat() {
    }
}

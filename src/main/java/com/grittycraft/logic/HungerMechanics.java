package com.grittycraft.logic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/**
 * Central hunger tuning for GrittyCraft:
 * <ul>
 *   <li>All activity exhaustion (sprinting, jumping, mining, combat, healing) is scaled by
 *       {@value #EXHAUSTION_MULTIPLIER}x via {@code FoodDataMixin}.</li>
 *   <li>Players also experience a light passive metabolic drain every second while alive
 *       in Survival/Adventure mode so resting still slowly consumes energy.</li>
 * </ul>
 */
public final class HungerMechanics {
    public static final float EXHAUSTION_MULTIPLIER = 2.5F;
    /** Added every 20 ticks (1 second) directly without multiplying: 0.08F/s -> ~1 point / 50s idle. */
    public static final float PASSIVE_EXHAUSTION_PER_SECOND = 0.08F;

    private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private HungerMechanics() {
    }

    public static boolean isBypassActive() {
        return BYPASS.get();
    }

    /**
     * Adds food exhaustion without applying {@link #EXHAUSTION_MULTIPLIER} (used for explicit
     * crafting costs so a 0.5 hunger recipe actually costs 0.5 points instead of 1.25).
     */
    public static void addUnscaledExhaustion(net.minecraft.world.food.FoodData foodData, float amount) {
        if (amount <= 0.0F) {
            return;
        }
        BYPASS.set(Boolean.TRUE);
        try {
            foodData.addExhaustion(amount);
        } finally {
            BYPASS.set(Boolean.FALSE);
        }
    }

    /** Returns true if the player is in Creative mode or has at least {@code foodPoints} food level (2 = 1 drumstick). */
    public static boolean hasFood(Player player, int foodPoints) {
        return player.isCreative() || player.getFoodData().getFoodLevel() >= foodPoints;
    }

    /** Directly deducts {@code foodPoints} from the player's food level (2 = 1 full drumstick / 1 格饱食度). */
    public static void consumeFood(Player player, int foodPoints) {
        if (player.isCreative() || foodPoints <= 0) {
            return;
        }
        FoodData food = player.getFoodData();
        int next = Math.max(0, food.getFoodLevel() - foodPoints);
        food.setFoodLevel(next);
        if (food.getSaturationLevel() > next) {
            food.setSaturation(next);
        }
    }

    public static void tick(ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            BYPASS.set(Boolean.TRUE);
            try {
                player.getFoodData().addExhaustion(PASSIVE_EXHAUSTION_PER_SECOND);
            } finally {
                BYPASS.set(Boolean.FALSE);
            }
        }
    }
}

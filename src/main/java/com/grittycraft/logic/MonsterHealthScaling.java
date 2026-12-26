package com.grittycraft.logic;

import com.grittycraft.GrittyCraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/**
 * Scales hostile monster max health on spawn to at least 5x its base value, with a skewed
 * random roll up to a rare cap of 1200 HP, and scales dropped XP proportionally to health.
 */
public final class MonsterHealthScaling {
    private static final double MIN_MULTIPLIER = 5.0D;
    private static final double MAX_HP_CAP = 1200.0D;
    private static final String TAG_SCALED = "grittycraft_hp_scaled";
    private static final String TAG_BASE_HP = "grittycraft_base_hp";
    private static final String TAG_TARGET_HP = "grittycraft_target_hp";
    private static final ResourceLocation HP_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "monster_health_scaling");

    private MonsterHealthScaling() {
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk()) {
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity entity) || !(entity instanceof Enemy)) {
            return;
        }
        CompoundTag data = entity.getPersistentData();
        if (data.getBoolean(TAG_SCALED)) {
            return;
        }
        AttributeInstance maxHealth = entity.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null || maxHealth.getModifier(HP_MODIFIER_ID) != null) {
            return;
        }

        double baseMax = maxHealth.getBaseValue();
        double minHp = Math.min(MAX_HP_CAP, baseMax * MIN_MULTIPLIER);
        double targetHp = rollTargetHp(entity.getRandom(), minHp);
        double delta = targetHp - baseMax;

        if (delta > 0.0D) {
            maxHealth.addPermanentModifier(new AttributeModifier(
                    HP_MODIFIER_ID,
                    delta,
                    AttributeModifier.Operation.ADD_VALUE
            ));
            entity.setHealth((float) targetHp);
        }

        data.putBoolean(TAG_SCALED, true);
        data.putDouble(TAG_BASE_HP, baseMax);
        data.putDouble(TAG_TARGET_HP, Math.max(baseMax, targetHp));
    }

    private static double rollTargetHp(RandomSource random, double minHp) {
        if (minHp >= MAX_HP_CAP) {
            return MAX_HP_CAP;
        }
        double roll = random.nextDouble();
        double value;
        if (roll < 0.80D) {
            // 80% common: 5x ~ 8x base HP
            value = minHp * (1.0D + random.nextDouble() * 0.6D);
        } else if (roll < 0.96D) {
            // 16% tough: 8x ~ 15x base HP
            value = minHp * (1.6D + random.nextDouble() * 1.4D);
        } else if (roll < 0.995D) {
            // 3.5% champion: 15x ~ 30x base HP
            value = minHp * (3.0D + random.nextDouble() * 3.0D);
        } else {
            // 0.5% rare: high roll up to 1200 HP
            double low = Math.min(MAX_HP_CAP, minHp * 6.0D);
            double t = random.nextDouble();
            value = low + (MAX_HP_CAP - low) * t;
        }
        return Math.round(Math.min(MAX_HP_CAP, Math.max(minHp, value)));
    }

    public static void onLivingExperienceDrop(LivingExperienceDropEvent event) {
        LivingEntity entity = event.getEntity();
        CompoundTag data = entity.getPersistentData();
        if (!data.getBoolean(TAG_SCALED)) {
            return;
        }
        int baseXp = event.getDroppedExperience();
        if (baseXp <= 0) {
            return;
        }
        double baseHp = Math.max(1.0D, data.getDouble(TAG_BASE_HP));
        double targetHp = Math.max(baseHp, data.getDouble(TAG_TARGET_HP));
        double hpRatio = targetHp / baseHp;
        // 5x HP -> 2x XP, 20x HP -> 8x XP, 60x HP (1200 HP zombie) -> 24x XP
        int scaledXp = Math.max(baseXp, (int) Math.round(baseXp * (hpRatio / 2.5D)));
        event.setDroppedExperience(scaledXp);
    }
}

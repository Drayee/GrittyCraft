package com.grittycraft.logic;

import com.grittycraft.GrittyCraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Scales friendly / passive (non-{@link Enemy}) mobs on spawn to 5x max health
 * and 1.5x movement speed.
 */
public final class PassiveMobScaling {
    private static final String TAG_SCALED = "grittycraft_passive_scaled";
    private static final ResourceLocation HP_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "passive_health_scaling");
    private static final ResourceLocation SPEED_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "passive_speed_scaling");

    private PassiveMobScaling() {
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || mob instanceof Enemy) {
            return;
        }
        CompoundTag data = mob.getPersistentData();
        if (data.getBoolean(TAG_SCALED)) {
            return;
        }

        AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null && maxHealth.getModifier(HP_MODIFIER_ID) == null) {
            // +400% -> 5x max health
            maxHealth.addPermanentModifier(new AttributeModifier(
                    HP_MODIFIER_ID,
                    4.0D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE
            ));
            mob.setHealth(mob.getMaxHealth());
        }

        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SPEED_MODIFIER_ID) == null) {
            // +50% -> 1.5x movement speed
            speed.addPermanentModifier(new AttributeModifier(
                    SPEED_MODIFIER_ID,
                    0.5D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE
            ));
        }

        data.putBoolean(TAG_SCALED, true);
    }
}

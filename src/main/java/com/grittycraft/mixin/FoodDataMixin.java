package com.grittycraft.mixin;

import com.grittycraft.logic.HungerMechanics;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Scales all incoming food exhaustion by {@link HungerMechanics#EXHAUSTION_MULTIPLIER}
 * so sprinting, jumping, mining, fighting, and healing drain hunger faster.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float grittycraft$scaleExhaustion(float exhaustion) {
        if (exhaustion <= 0.0F || HungerMechanics.isBypassActive()) {
            return exhaustion;
        }
        return exhaustion * HungerMechanics.EXHAUSTION_MULTIPLIER;
    }
}

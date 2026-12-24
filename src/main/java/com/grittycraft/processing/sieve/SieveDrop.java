package com.grittycraft.processing.sieve;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

/**
 * One possible sieve drop. {@code amount} uses vanilla loot number providers
 * (constant / uniform / binomial, plus modded providers such as Ex Deorum's summation).
 */
public record SieveDrop(ItemStack result, NumberProvider amount) {
}

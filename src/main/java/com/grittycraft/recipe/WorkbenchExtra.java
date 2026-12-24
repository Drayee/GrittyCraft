package com.grittycraft.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * An extra ingredient (auxiliary material) consumed by a workbench recipe.
 * It is taken from the workbench's auxiliary material slots.
 */
public record WorkbenchExtra(Ingredient ingredient, int count) {
    public static final MapCodec<WorkbenchExtra> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(WorkbenchExtra::ingredient),
            Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(WorkbenchExtra::count)
    ).apply(instance, WorkbenchExtra::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WorkbenchExtra> STREAM_CODEC = StreamCodec.of(
            (buffer, extra) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, extra.ingredient());
                buffer.writeVarInt(extra.count());
            },
            buffer -> new WorkbenchExtra(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer), buffer.readVarInt())
    );
}

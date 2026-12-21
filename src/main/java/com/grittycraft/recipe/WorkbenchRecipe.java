package com.grittycraft.recipe;

import com.grittycraft.registry.GrittyRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class WorkbenchRecipe implements Recipe<CraftingInput> {
    public static final MapCodec<WorkbenchRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ShapedRecipePattern.MAP_CODEC.forGetter(WorkbenchRecipe::pattern),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(WorkbenchRecipe::result),
            Codec.INT.optionalFieldOf("time", 100).forGetter(WorkbenchRecipe::time),
            ExtraIngredient.CODEC.codec().listOf().optionalFieldOf("extras", List.of()).forGetter(WorkbenchRecipe::extras)
    ).apply(instance, WorkbenchRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WorkbenchRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.pattern);
                ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
                buffer.writeVarInt(recipe.time);
                buffer.writeVarInt(recipe.extras.size());
                for (ExtraIngredient extra : recipe.extras) {
                    ExtraIngredient.STREAM_CODEC.encode(buffer, extra);
                }
            },
            buffer -> {
                ShapedRecipePattern pattern = ShapedRecipePattern.STREAM_CODEC.decode(buffer);
                ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                int time = buffer.readVarInt();
                int extraCount = buffer.readVarInt();
                List<ExtraIngredient> extras = new ArrayList<>(extraCount);
                for (int i = 0; i < extraCount; i++) {
                    extras.add(ExtraIngredient.STREAM_CODEC.decode(buffer));
                }
                return new WorkbenchRecipe(pattern, result, time, extras);
            }
    );

    private final ShapedRecipePattern pattern;
    private final ItemStack result;
    private final int time;
    private final List<ExtraIngredient> extras;

    public WorkbenchRecipe(ShapedRecipePattern pattern, ItemStack result, int time, List<ExtraIngredient> extras) {
        this.pattern = pattern;
        this.result = result;
        this.time = time;
        this.extras = List.copyOf(extras);
    }

    public ShapedRecipePattern pattern() {
        return this.pattern;
    }

    public ItemStack result() {
        return this.result;
    }

    public int time() {
        return this.time;
    }

    public List<ExtraIngredient> extras() {
        return this.extras;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return this.pattern.matches(input);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return this.result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= this.pattern.width() && height >= this.pattern.height();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return this.pattern.ingredients();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return GrittyRecipes.WORKBENCH_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return GrittyRecipes.WORKBENCH_TYPE.get();
    }

    public record ExtraIngredient(Ingredient ingredient, int count) {
        public static final MapCodec<ExtraIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ExtraIngredient::ingredient),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(ExtraIngredient::count)
        ).apply(instance, ExtraIngredient::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, ExtraIngredient> STREAM_CODEC = StreamCodec.of(
                (buffer, extra) -> {
                    Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, extra.ingredient());
                    buffer.writeVarInt(extra.count());
                },
                buffer -> new ExtraIngredient(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer), buffer.readVarInt())
        );
    }

    public static class Serializer implements RecipeSerializer<WorkbenchRecipe> {
        @Override
        public MapCodec<WorkbenchRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WorkbenchRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}

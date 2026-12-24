package com.grittycraft.recipe;

import com.grittycraft.registry.GrittyRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A shapeless workbench recipe. It is a subclass of the vanilla {@link ShapelessRecipe} and adds
 * the GrittyCraft fields: crafting time, required tool tag, hunger cost, workbench tier and
 * auxiliary extras.
 */
public class WorkbenchShapelessRecipe extends ShapelessRecipe implements WorkbenchCraftingRecipe {
    public static final MapCodec<WorkbenchShapelessRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(WorkbenchShapelessRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(WorkbenchShapelessRecipe::category),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(WorkbenchShapelessRecipe::resultStack),
            Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").flatXmap(list -> {
                Ingredient[] ingredients = list.stream().filter(ingredient -> !ingredient.isEmpty()).toArray(Ingredient[]::new);
                if (ingredients.length == 0) {
                    return DataResult.error(() -> "No ingredients for workbench shapeless recipe");
                }
                return ingredients.length > 9
                        ? DataResult.error(() -> "Too many ingredients for workbench shapeless recipe")
                        : DataResult.success(NonNullList.of(Ingredient.EMPTY, ingredients));
            }, DataResult::success).forGetter(WorkbenchShapelessRecipe::ingredientsList),
            Codec.INT.optionalFieldOf("time", 100).forGetter(WorkbenchShapelessRecipe::time),
            ResourceLocation.CODEC.optionalFieldOf("tool").forGetter(WorkbenchShapelessRecipe::toolTagId),
            Codec.DOUBLE.optionalFieldOf("hunger", 0.0).forGetter(WorkbenchShapelessRecipe::hunger),
            Codec.intRange(1, 5).optionalFieldOf("tier", 1).forGetter(WorkbenchShapelessRecipe::tier),
            WorkbenchExtra.CODEC.codec().listOf().optionalFieldOf("extras", List.of()).forGetter(WorkbenchShapelessRecipe::extras)
    ).apply(instance, WorkbenchShapelessRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WorkbenchShapelessRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                buffer.writeUtf(recipe.getGroup());
                buffer.writeEnum(recipe.category());
                ItemStack.STREAM_CODEC.encode(buffer, recipe.resultStack);
                buffer.writeVarInt(recipe.ingredientsList().size());
                for (Ingredient ingredient : recipe.ingredientsList()) {
                    Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, ingredient);
                }
                buffer.writeVarInt(recipe.time());
                buffer.writeOptional(recipe.toolTagId(), ResourceLocation.STREAM_CODEC);
                buffer.writeDouble(recipe.hunger());
                buffer.writeVarInt(recipe.tier());
                buffer.writeVarInt(recipe.extras().size());
                for (WorkbenchExtra extra : recipe.extras()) {
                    WorkbenchExtra.STREAM_CODEC.encode(buffer, extra);
                }
            },
            buffer -> {
                String group = buffer.readUtf();
                CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
                ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                int ingredientCount = buffer.readVarInt();
                NonNullList<Ingredient> ingredients = NonNullList.withSize(ingredientCount, Ingredient.EMPTY);
                for (int i = 0; i < ingredientCount; i++) {
                    ingredients.set(i, Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                }
                int time = buffer.readVarInt();
                Optional<ResourceLocation> tool = buffer.readOptional(ResourceLocation.STREAM_CODEC);
                double hunger = buffer.readDouble();
                int tier = buffer.readVarInt();
                int extraCount = buffer.readVarInt();
                List<WorkbenchExtra> extras = new ArrayList<>(extraCount);
                for (int i = 0; i < extraCount; i++) {
                    extras.add(WorkbenchExtra.STREAM_CODEC.decode(buffer));
                }
                return new WorkbenchShapelessRecipe(group, category, result, ingredients, time, tool, hunger, tier, extras);
            }
    );

    private final ItemStack resultStack;
    private final NonNullList<Ingredient> ingredients;
    private final int time;
    private final Optional<ResourceLocation> tool;
    private final double hunger;
    private final int tier;
    private final List<WorkbenchExtra> extras;

    public WorkbenchShapelessRecipe(String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients,
                                    int time, Optional<ResourceLocation> tool, double hunger, int tier, List<WorkbenchExtra> extras) {
        super(group, category, result, ingredients);
        this.resultStack = result;
        this.ingredients = ingredients;
        this.time = time;
        this.tool = tool;
        this.hunger = hunger;
        this.tier = tier;
        this.extras = List.copyOf(extras);
    }

    public ItemStack resultStack() {
        return this.resultStack;
    }

    public NonNullList<Ingredient> ingredientsList() {
        return this.ingredients;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.resultStack;
    }

    @Override
    public int time() {
        return this.time;
    }

    @Override
    public Optional<ResourceLocation> toolTagId() {
        return this.tool;
    }

    @Override
    public double hunger() {
        return this.hunger;
    }

    @Override
    public int tier() {
        return this.tier;
    }

    @Override
    public List<WorkbenchExtra> extras() {
        return this.extras;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return GrittyRecipes.WORKBENCH_SHAPELESS_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<WorkbenchShapelessRecipe> {
        @Override
        public MapCodec<WorkbenchShapelessRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WorkbenchShapelessRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}

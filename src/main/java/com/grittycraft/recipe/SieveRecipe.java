package com.grittycraft.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.grittycraft.registry.GrittyRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

/**
 * Data-driven sieve recipe ({@code grittycraft:sieve}) used when Ex Deorum is absent,
 * and additionally always available alongside it.
 *
 * <p>JSON schema (result_amount mirrors {@code exdeorum:sieve}):
 * <pre>
 * {
 *   "type": "grittycraft:sieve",
 *   "ingredient": { "item": "minecraft:gravel" },
 *   "result": { "id": "minecraft:flint", "count": 1 },
 *   "result_amount": { "type": "minecraft:binomial", "n": 1.0, "p": 0.12 },
 *   "min_mesh_level": 1,          // required mesh tier, 1..4, default 1
 *   "by_hand_only": false         // optional, default false
 * }
 * </pre>
 * A sieve mesh of tier {@code N} can sift every recipe with {@code min_mesh_level <= N}.
 */
public class SieveRecipe implements Recipe<SingleRecipeInput> {
    public static final MapCodec<SieveRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(SieveRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SieveRecipe::result),
            NumberProviders.CODEC.fieldOf("result_amount").forGetter(SieveRecipe::resultAmount),
            Codec.intRange(1, 4).optionalFieldOf("min_mesh_level", 1).forGetter(SieveRecipe::minMeshLevel),
            Codec.BOOL.optionalFieldOf("by_hand_only", Boolean.FALSE).forGetter(SieveRecipe::byHandOnly)
    ).apply(instance, SieveRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SieveRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, recipe.ingredient);
                ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
                buffer.writeUtf(encodeNumberProvider(recipe.resultAmount));
                buffer.writeVarInt(recipe.minMeshLevel);
                buffer.writeBoolean(recipe.byHandOnly);
            },
            buffer -> {
                Ingredient ingredient = Ingredient.CONTENTS_STREAM_CODEC.decode(buffer);
                ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                NumberProvider resultAmount = decodeNumberProvider(buffer.readUtf());
                int minMeshLevel = buffer.readVarInt();
                boolean byHandOnly = buffer.readBoolean();
                return new SieveRecipe(ingredient, result, resultAmount, minMeshLevel, byHandOnly);
            }
    );

    private final Ingredient ingredient;
    private final ItemStack result;
    private final NumberProvider resultAmount;
    private final int minMeshLevel;
    private final boolean byHandOnly;

    public SieveRecipe(Ingredient ingredient, ItemStack result, NumberProvider resultAmount, int minMeshLevel, boolean byHandOnly) {
        this.ingredient = ingredient;
        this.result = result;
        this.resultAmount = resultAmount;
        this.minMeshLevel = minMeshLevel;
        this.byHandOnly = byHandOnly;
    }

    public Ingredient ingredient() {
        return this.ingredient;
    }

    public ItemStack result() {
        return this.result;
    }

    public NumberProvider resultAmount() {
        return this.resultAmount;
    }

    public int minMeshLevel() {
        return this.minMeshLevel;
    }

    public boolean byHandOnly() {
        return this.byHandOnly;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return this.ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return this.result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return GrittyRecipes.SIEVE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return GrittyRecipes.SIEVE_TYPE.get();
    }

    private static String encodeNumberProvider(NumberProvider provider) {
        JsonElement json = NumberProviders.CODEC.encodeStart(JsonOps.INSTANCE, provider)
                .getOrThrow(error -> new IllegalStateException("Failed to encode sieve result_amount: " + error));
        return json.toString();
    }

    private static NumberProvider decodeNumberProvider(String json) {
        JsonElement element = JsonParser.parseString(json);
        return NumberProviders.CODEC.parse(JsonOps.INSTANCE, element)
                .getOrThrow(error -> new IllegalStateException("Failed to decode sieve result_amount: " + error));
    }

    public static class Serializer implements RecipeSerializer<SieveRecipe> {
        @Override
        public MapCodec<SieveRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SieveRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}

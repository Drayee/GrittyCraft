package com.grittycraft.recipe;

import com.grittycraft.registry.GrittyRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A shaped workbench recipe. It is a subclass of the vanilla {@link ShapedRecipe} and adds
 * the GrittyCraft fields: crafting time, required tool tag, hunger cost, workbench tier and
 * auxiliary extras.
 */
public class WorkbenchShapedRecipe extends ShapedRecipe implements WorkbenchCraftingRecipe {
    public static final MapCodec<WorkbenchShapedRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(WorkbenchShapedRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(WorkbenchShapedRecipe::category),
            ShapedRecipePattern.MAP_CODEC.forGetter(WorkbenchShapedRecipe::pattern),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(WorkbenchShapedRecipe::resultStack),
            Codec.BOOL.optionalFieldOf("show_notification", Boolean.TRUE).forGetter(WorkbenchShapedRecipe::showNotification),
            Codec.INT.optionalFieldOf("time", 100).forGetter(WorkbenchShapedRecipe::time),
            ResourceLocation.CODEC.optionalFieldOf("tool").forGetter(WorkbenchShapedRecipe::toolTagId),
            Codec.DOUBLE.optionalFieldOf("hunger", 0.0).forGetter(WorkbenchShapedRecipe::hunger),
            Codec.intRange(1, 5).optionalFieldOf("tier", 1).forGetter(WorkbenchShapedRecipe::tier),
            WorkbenchExtra.CODEC.codec().listOf().optionalFieldOf("extras", List.of()).forGetter(WorkbenchShapedRecipe::extras)
    ).apply(instance, WorkbenchShapedRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WorkbenchShapedRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                buffer.writeUtf(recipe.getGroup());
                buffer.writeEnum(recipe.category());
                ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.pattern);
                ItemStack.STREAM_CODEC.encode(buffer, recipe.resultStack);
                buffer.writeBoolean(recipe.showNotification());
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
                ShapedRecipePattern pattern = ShapedRecipePattern.STREAM_CODEC.decode(buffer);
                ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
                boolean showNotification = buffer.readBoolean();
                int time = buffer.readVarInt();
                Optional<ResourceLocation> tool = buffer.readOptional(ResourceLocation.STREAM_CODEC);
                double hunger = buffer.readDouble();
                int tier = buffer.readVarInt();
                int extraCount = buffer.readVarInt();
                List<WorkbenchExtra> extras = new ArrayList<>(extraCount);
                for (int i = 0; i < extraCount; i++) {
                    extras.add(WorkbenchExtra.STREAM_CODEC.decode(buffer));
                }
                return new WorkbenchShapedRecipe(group, category, pattern, result, showNotification, time, tool, hunger, tier, extras);
            }
    );

    private final ShapedRecipePattern pattern;
    private final ItemStack resultStack;
    private final int time;
    private final Optional<ResourceLocation> tool;
    private final double hunger;
    private final int tier;
    private final List<WorkbenchExtra> extras;

    public WorkbenchShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result,
                                 boolean showNotification, int time, Optional<ResourceLocation> tool, double hunger, int tier,
                                 List<WorkbenchExtra> extras) {
        super(group, category, pattern, result, showNotification);
        this.pattern = pattern;
        this.resultStack = result;
        this.time = time;
        this.tool = tool;
        this.hunger = hunger;
        this.tier = tier;
        this.extras = List.copyOf(extras);
    }

    public ShapedRecipePattern pattern() {
        return this.pattern;
    }

    public ItemStack resultStack() {
        return this.resultStack;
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
        return GrittyRecipes.WORKBENCH_SHAPED_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<WorkbenchShapedRecipe> {
        @Override
        public MapCodec<WorkbenchShapedRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WorkbenchShapedRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}

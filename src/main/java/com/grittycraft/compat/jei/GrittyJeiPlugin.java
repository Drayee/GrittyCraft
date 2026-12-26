package com.grittycraft.compat.jei;

import com.grittycraft.GrittyCraft;
import com.grittycraft.cooking.CookingCatalog;
import com.grittycraft.processing.HandSieveData;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.processing.SieveBlock;
import com.grittycraft.recipe.SieveRecipe;
import com.grittycraft.recipe.WorkbenchCraftingRecipe;
import com.grittycraft.registry.GrittyItems;
import com.grittycraft.registry.GrittyRecipes;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.Handles;
import com.grittycraft.wood.ModWoodData;
import com.grittycraft.wood.ModdedWoodCatalog;
import com.grittycraft.workbench.WorkbenchCatalog;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * JEI integration for the GrittyCraft workbench recipes: custom category showing time, tool,
 * hunger cost and workbench tier, plus recipe transfer into the workbench menu.
 */
@JeiPlugin
public class GrittyJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        ISubtypeInterpreter<ItemStack> bladeInterpreter = new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack ingredient, UidContext context) {
                return Blades.getMaterialId(ingredient).toString();
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack ingredient, UidContext context) {
                return Blades.getMaterialId(ingredient).toString();
            }
        };
        for (Item blade : List.of(
                GrittyItems.AXE_BLADE.get(),
                GrittyItems.SHOVEL_BLADE.get(),
                GrittyItems.PICKAXE_BLADE.get(),
                GrittyItems.HOE_BLADE.get(),
                GrittyItems.SPEAR_BLADE.get(),
                GrittyItems.DAGGER_BLADE.get(),
                GrittyItems.HAMMER_HEAD.get())) {
            registration.registerSubtypeInterpreter(blade, bladeInterpreter);
        }

        ISubtypeInterpreter<ItemStack> handleInterpreter = new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack ingredient, UidContext context) {
                return Handles.getMaterialId(ingredient).toString();
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack ingredient, UidContext context) {
                return Handles.getMaterialId(ingredient).toString();
            }
        };
        registration.registerSubtypeInterpreter(GrittyItems.SOFT_BRANCH.get(), handleInterpreter);

        ISubtypeInterpreter<ItemStack> handSieveInterpreter = new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack ingredient, UidContext context) {
                return HandSieveData.getMesh(ingredient).getSerializedName();
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack ingredient, UidContext context) {
                return HandSieveData.getMesh(ingredient).getSerializedName();
            }
        };
        registration.registerSubtypeInterpreter(ProcessingCatalog.HAND_SIEVE.get(), handSieveInterpreter);

        ISubtypeInterpreter<ItemStack> modWoodInterpreter = new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack ingredient, UidContext context) {
                ResourceLocation id = ModWoodData.getWoodId(ingredient);
                return id != null ? id.toString() : "none";
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack ingredient, UidContext context) {
                ResourceLocation id = ModWoodData.getWoodId(ingredient);
                return id != null ? id.toString() : "none";
            }
        };
        registration.registerSubtypeInterpreter(ModdedWoodCatalog.MODDED_ROUGH_PLANK.get(), modWoodInterpreter);
        registration.registerSubtypeInterpreter(ModdedWoodCatalog.MODDED_PLANED_PLANK.get(), modWoodInterpreter);
        registration.registerSubtypeInterpreter(ModdedWoodCatalog.MODDED_MORTISE_PLANK.get(), modWoodInterpreter);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new WorkbenchRecipeCategory(guiHelper),
                new ChoppingJeiCategory(guiHelper),
                new CookingPotJeiCategory(guiHelper),
                new SieveJeiCategory(guiHelper),
                new CrucibleJeiCategory(guiHelper),
                new SimpleFurnaceJeiCategory(guiHelper),
                new MultiblockFurnaceJeiCategory(guiHelper),
                new SeedExtractorJeiCategory(guiHelper),
                new WoodDisassemblerJeiCategory(guiHelper),
                new WorldAcquisitionJeiCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        // Dynamically scan ALL mod recipes (loaded before JEI opens)
        com.grittycraft.machine.SeedExtractorRecipes.rebuild(
                minecraft.level.getRecipeManager(), minecraft.level.registryAccess());
        com.grittycraft.machine.WoodDisassemblerRecipes.rebuild(
                minecraft.level.getRecipeManager(), minecraft.level.registryAccess());

        List<WorkbenchCraftingRecipe> recipes = minecraft.level.getRecipeManager()
                .getAllRecipesFor(GrittyRecipes.WORKBENCH_TYPE.get()).stream()
                .map(holder -> holder.value())
                .toList();
        registration.addRecipes(WorkbenchRecipeCategory.RECIPE_TYPE, recipes);

        List<SieveRecipe> sieveRecipes = minecraft.level.getRecipeManager()
                .getAllRecipesFor(GrittyRecipes.SIEVE_TYPE.get()).stream()
                .map(holder -> holder.value())
                .toList();
        registration.addRecipes(SieveJeiCategory.RECIPE_TYPE, sieveRecipes);

        registration.addRecipes(ChoppingJeiCategory.RECIPE_TYPE, ChoppingJeiCategory.buildRecipes());
        registration.addRecipes(CookingPotJeiCategory.RECIPE_TYPE, CookingPotJeiCategory.buildRecipes());
        registration.addRecipes(CrucibleJeiCategory.RECIPE_TYPE, CrucibleJeiCategory.buildRecipes());
        registration.addRecipes(SimpleFurnaceJeiCategory.RECIPE_TYPE, SimpleFurnaceJeiCategory.buildRecipes());
        registration.addRecipes(MultiblockFurnaceJeiCategory.RECIPE_TYPE, MultiblockFurnaceJeiCategory.buildRecipes());
        registration.addRecipes(SeedExtractorJeiCategory.RECIPE_TYPE, com.grittycraft.machine.SeedExtractorRecipes.getAll());
        registration.addRecipes(WoodDisassemblerJeiCategory.RECIPE_TYPE, com.grittycraft.machine.WoodDisassemblerRecipes.getAll());
        registration.addRecipes(WorldAcquisitionJeiCategory.RECIPE_TYPE, WorldAcquisitionJeiCategory.buildRecipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(GrittyItems.DIRT_WORKBENCH.get()),
                WorkbenchRecipeCategory.RECIPE_TYPE);
        for (DeferredHolder<Item, Item> item : WorkbenchCatalog.allItems()) {
            registration.addRecipeCatalyst(new ItemStack(item.get()), WorkbenchRecipeCategory.RECIPE_TYPE);
        }

        // Chopping Block catalyst
        registration.addRecipeCatalyst(new ItemStack(StationCatalog.CHOPPING_BLOCK.get()),
                ChoppingJeiCategory.RECIPE_TYPE);

        // Cooking Pot catalysts
        registration.addRecipeCatalyst(new ItemStack(CookingCatalog.STONE_POT.get()), CookingPotJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(CookingCatalog.IRON_POT.get()), CookingPotJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(CookingCatalog.POT_STAND.get()), CookingPotJeiCategory.RECIPE_TYPE);

        // Sieve catalysts (hand sieve + placed sieve + all 13 meshes)
        registration.addRecipeCatalyst(new ItemStack(ProcessingCatalog.HAND_SIEVE.get()), SieveJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ProcessingCatalog.SIEVE.get()), SieveJeiCategory.RECIPE_TYPE);
        for (SieveBlock.MeshType type : SieveBlock.MeshType.values()) {
            if (type != SieveBlock.MeshType.NONE) {
                registration.addRecipeCatalyst(SieveBlock.meshStack(type), SieveJeiCategory.RECIPE_TYPE);
            }
        }

        // Crucible catalysts
        registration.addRecipeCatalyst(new ItemStack(CookingCatalog.CRUCIBLE.get()), CrucibleJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(CookingCatalog.POT_STAND.get()), CrucibleJeiCategory.RECIPE_TYPE);

        // Grinding / Mortar / Quern catalysts
        registration.addRecipeCatalyst(new ItemStack(ProcessingCatalog.MORTAR.get()), WorldAcquisitionJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ProcessingCatalog.QUERN.get()), WorldAcquisitionJeiCategory.RECIPE_TYPE);

        // Single-block furnace catalysts (vanilla smelting + molten bucket smelting)
        for (var furnace : List.of(
                StationCatalog.MUD_BRICK_FURNACE.get(),
                StationCatalog.SANDSTONE_BRICK_FURNACE.get(),
                StationCatalog.STONE_BRICK_FURNACE.get(),
                StationCatalog.BRICK_FURNACE.get(),
                StationCatalog.OBSIDIAN_FURNACE.get(),
                StationCatalog.BASALT_FURNACE.get(),
                StationCatalog.TIN_FURNACE.get(),
                StationCatalog.LEAD_FURNACE.get(),
                StationCatalog.COPPER_FURNACE.get(),
                StationCatalog.BRASS_FURNACE.get(),
                StationCatalog.BRONZE_FURNACE.get(),
                StationCatalog.ALUMINUM_FURNACE.get(),
                StationCatalog.IRON_FURNACE.get(),
                StationCatalog.NICKEL_FURNACE.get(),
                StationCatalog.STEEL_FURNACE.get(),
                StationCatalog.STAINLESS_STEEL_FURNACE.get(),
                StationCatalog.TITANIUM_FURNACE.get(),
                StationCatalog.TUNGSTEN_STEEL_FURNACE.get())) {
            registration.addRecipeCatalyst(new ItemStack(furnace), mezz.jei.api.constants.RecipeTypes.SMELTING);
        }
        for (var highFurnace : List.of(
                StationCatalog.OBSIDIAN_FURNACE.get(),
                StationCatalog.BASALT_FURNACE.get(),
                StationCatalog.TIN_FURNACE.get(),
                StationCatalog.LEAD_FURNACE.get(),
                StationCatalog.COPPER_FURNACE.get(),
                StationCatalog.BRASS_FURNACE.get(),
                StationCatalog.BRONZE_FURNACE.get(),
                StationCatalog.ALUMINUM_FURNACE.get(),
                StationCatalog.IRON_FURNACE.get(),
                StationCatalog.NICKEL_FURNACE.get(),
                StationCatalog.STEEL_FURNACE.get(),
                StationCatalog.STAINLESS_STEEL_FURNACE.get(),
                StationCatalog.TITANIUM_FURNACE.get(),
                StationCatalog.TUNGSTEN_STEEL_FURNACE.get())) {
            registration.addRecipeCatalyst(new ItemStack(highFurnace), SimpleFurnaceJeiCategory.RECIPE_TYPE);
        }

        // Multiblock furnace catalysts
        registration.addRecipeCatalyst(new ItemStack(StationCatalog.COKE_OVEN_CONTROLLER.get()), MultiblockFurnaceJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(StationCatalog.BLAST_FURNACE_CONTROLLER.get()), MultiblockFurnaceJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(com.grittycraft.multiblock.MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get()),
                MultiblockFurnaceJeiCategory.RECIPE_TYPE);

        // Seed Extractor & Wood Disassembler catalysts
        registration.addRecipeCatalyst(new ItemStack(com.grittycraft.station.FurnitureCatalog.SEED_EXTRACTOR.get()),
                SeedExtractorJeiCategory.RECIPE_TYPE);
        registration.addRecipeCatalyst(new ItemStack(com.grittycraft.station.FurnitureCatalog.WOOD_DISASSEMBLER.get()),
                WoodDisassemblerJeiCategory.RECIPE_TYPE);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
                new WorkbenchRecipeTransferHandler(registration.getTransferHelper()),
                WorkbenchRecipeCategory.RECIPE_TYPE);
    }
}

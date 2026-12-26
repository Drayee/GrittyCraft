package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.material.ByproductCatalog;
import com.grittycraft.multiblock.MultiblockCatalog;
import com.grittycraft.processing.CraftingToolCatalog;
import com.grittycraft.processing.ProcessingCatalog;
import com.grittycraft.station.StationCatalog;
import com.grittycraft.tool.ModularToolItem;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.HandleType;
import com.grittycraft.tool.Handles;
import com.grittycraft.tool.ToolMaterial;
import com.grittycraft.tool.ToolMaterials;
import com.grittycraft.tool.ToolPartType;
import com.grittycraft.tool.ToolPartsComponent;
import com.grittycraft.tool.ToolType;
import com.grittycraft.workbench.WorkbenchCatalog;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class GrittyCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GrittyCraft.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> WORKBENCHES = TABS.register(
            "workbenches",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.workbenches"))
                    .icon(() -> new ItemStack(GrittyItems.DIRT_WORKBENCH.get()))
                    .displayItems((params, out) -> {
                        out.accept(GrittyItems.DIRT_WORKBENCH.get());
                        WorkbenchCatalog.allItems().forEach(item -> out.accept(item.get()));
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MACHINES = TABS.register(
            "machines",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.machines"))
                    .icon(() -> new ItemStack(StationCatalog.STONE_BRICK_FURNACE.get()))
                    .displayItems((params, out) -> {
                        out.accept(StationCatalog.MUD_BRICK_FURNACE.get());
                        out.accept(StationCatalog.STONE_BRICK_FURNACE.get());
                        out.accept(StationCatalog.SANDSTONE_BRICK_FURNACE.get());
                        out.accept(StationCatalog.BRICK_FURNACE.get());
                        out.accept(StationCatalog.OBSIDIAN_FURNACE.get());
                        out.accept(StationCatalog.BASALT_FURNACE.get());
                        out.accept(StationCatalog.TIN_FURNACE.get());
                        out.accept(StationCatalog.LEAD_FURNACE.get());
                        out.accept(StationCatalog.COPPER_FURNACE.get());
                        out.accept(StationCatalog.BRASS_FURNACE.get());
                        out.accept(StationCatalog.BRONZE_FURNACE.get());
                        out.accept(StationCatalog.ALUMINUM_FURNACE.get());
                        out.accept(StationCatalog.IRON_FURNACE.get());
                        out.accept(StationCatalog.NICKEL_FURNACE.get());
                        out.accept(StationCatalog.STEEL_FURNACE.get());
                        out.accept(StationCatalog.STAINLESS_STEEL_FURNACE.get());
                        out.accept(StationCatalog.TITANIUM_FURNACE.get());
                        out.accept(StationCatalog.TUNGSTEN_STEEL_FURNACE.get());
                        out.accept(StationCatalog.COKE_OVEN_CONTROLLER.get());
                        out.accept(StationCatalog.BLAST_FURNACE_CONTROLLER.get());
                        out.accept(StationCatalog.CHOPPING_BLOCK.get());
                        StumpCatalog.allItems().forEach(item -> out.accept(item.get()));
                        out.accept(StationCatalog.MEAT_RACK.get());
                        out.accept(StationCatalog.TOOL_RACK.get());
                        out.accept(ProcessingCatalog.MORTAR.get());
                        out.accept(ProcessingCatalog.QUERN.get());
                        out.accept(ProcessingCatalog.SIEVE.get());
                        com.grittycraft.cooking.CookingCatalog.stationItems().forEach(item -> out.accept(item.get()));
                        out.accept(com.grittycraft.station.FurnitureCatalog.GLUE_MAKER.get());
                        out.accept(com.grittycraft.station.FurnitureCatalog.SEED_EXTRACTOR.get());
                        out.accept(com.grittycraft.station.FurnitureCatalog.WOOD_DISASSEMBLER.get());
                        out.accept(com.grittycraft.butchery.ButcheryCatalog.BUTCHERY_TABLE.get());
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TOOLS = TABS.register(
            "tools",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.tools"))
                    .icon(() -> ModularToolItem.createWithParts(GrittyItems.MODULAR_AXE.get(), ToolPartsComponent.DEFAULT))
                    .displayItems((params, out) -> {
                        out.accept(ModularToolItem.createWithParts(GrittyItems.MODULAR_AXE.get(), ToolPartsComponent.DEFAULT));
                        out.accept(ModularToolItem.createWithParts(GrittyItems.MODULAR_SHOVEL.get(), ToolPartsComponent.DEFAULT));
                        out.accept(ModularToolItem.createWithParts(GrittyItems.MODULAR_PICKAXE.get(), ToolPartsComponent.DEFAULT));
                        out.accept(ModularToolItem.createWithParts(GrittyItems.MODULAR_HOE.get(), ToolPartsComponent.DEFAULT));
                        out.accept(ModularToolItem.createWithParts(GrittyItems.MODULAR_SPEAR.get(), ToolPartsComponent.DEFAULT));
                        out.accept(ModularToolItem.createWithParts(GrittyItems.MODULAR_DAGGER.get(), ToolPartsComponent.DEFAULT));
                        out.accept(ModularToolItem.createWithParts(GrittyItems.MODULAR_HAMMER.get(), ToolPartsComponent.DEFAULT));
                        out.accept(ProcessingCatalog.HAND_SIEVE.get());
                        out.accept(GrittyItems.ORE_PROSPECTOR.get());
                        out.accept(GrittyItems.MAGNETIC_COMPASS.get());
                        ItemStack chargedCompass = new ItemStack(GrittyItems.MAGNETIC_COMPASS.get());
                        com.grittycraft.item.MagneticCompassItem.setEnergy(chargedCompass, com.grittycraft.item.MagneticCompassItem.MAX_ENERGY);
                        out.accept(chargedCompass);
                        CraftingToolCatalog.TOOLS.values().forEach(item -> out.accept(item.get()));
                        // Every material variant of every blade and handle part, following the Tinkers part design
                        // (one item per part type, material stored in a data component).
                        for (ToolMaterial material : ToolMaterials.all()) {
                            if (material.supports(ToolPartType.HEAD)) {
                                for (ToolType type : ToolType.values()) {
                                    out.accept(Blades.create(type, material));
                                }
                            }
                            if (material.supports(ToolPartType.HANDLE)) {
                                for (HandleType type : HandleType.values()) {
                                    out.accept(Handles.create(type, material));
                                }
                            }
                        }
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MATERIALS = TABS.register(
            "materials",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.materials"))
                    .icon(() -> new ItemStack(GrittyItems.GRASS_ROPE.get()))
                    .displayItems((params, out) -> {
                        out.accept(GrittyItems.GRASS_FIBER.get());
                        out.accept(GrittyItems.GRASS_ROPE.get());
                        out.accept(GrittyItems.VINE_ROPE.get());
                        out.accept(GrittyItems.SPIDER_ROPE.get());
                        out.accept(GrittyItems.ROPE_NET.get());
                        out.accept(GrittyItems.TREE_RESIN.get());
                        out.accept(GrittyItems.BLOOD_GLUE.get());
                        out.accept(GrittyItems.GLUE.get());
                        out.accept(GrittyItems.SAWDUST.get());
                        out.accept(GrittyItems.STONE_CHUNK.get());
                        out.accept(GrittyItems.SANDSTONE_CHUNK.get());
                        ProcessingCatalog.MESH_IDS.forEach(id -> out.accept(ProcessingCatalog.meshItem(id)));
                        WoodworkingCatalog.allItems().forEach(item -> out.accept(item.get()));
                        ByproductCatalog.all().forEach(item -> out.accept(item.get()));
                        com.grittycraft.cooking.CookingCatalog.foodItems().forEach(item -> out.accept(item.get()));
                        StoneCatalog.allItems().forEach(item -> out.accept(item.get()));
                        BrickCatalog.allItems().forEach(item -> out.accept(item.get()));
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MULTIBLOCKS = TABS.register(
            "multiblocks",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.multiblocks"))
                    .icon(() -> new ItemStack(MultiblockCatalog.ADVANCED_BLAST_FURNACE_CONTROLLER.get()))
                    .displayItems((params, out) -> {
                        out.accept(StationCatalog.COKE_OVEN_CONTROLLER.get());
                        out.accept(StationCatalog.BLAST_FURNACE_CONTROLLER.get());
                        MultiblockCatalog.allItems().forEach(item -> out.accept(item.get()));
                        com.grittycraft.metallurgy.FoundryCatalog.allItems().forEach(item -> {
                            if (item != com.grittycraft.metallurgy.FoundryCatalog.CREOSOTE_BUCKET
                                    && item != com.grittycraft.metallurgy.FoundryCatalog.METAL_BUCKET
                                    && item != com.grittycraft.metallurgy.FoundryCatalog.MOLTEN_METAL_BUCKET) {
                                out.accept(item.get());
                            }
                        });
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ORES = TABS.register(
            "ores",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.ores"))
                    .icon(() -> new ItemStack(findItem("hematite_ore")))
                    .displayItems((params, out) -> {
                        for (String oreId : ProcessingCatalog.ORE_VEIN_IDS) {
                            Item oreItem = findItem(oreId + "_ore");
                            if (oreItem != null) {
                                out.accept(oreItem);
                            }
                        }
                        for (String oreId : ProcessingCatalog.ORE_VEIN_IDS) {
                            Item rawItem = findItem("raw_" + oreId);
                            if (rawItem != null) {
                                out.accept(rawItem);
                            }
                        }
                        for (String oreId : ProcessingCatalog.ORE_VEIN_IDS) {
                            Item deepslateItem = findItem("deepslate_" + oreId + "_ore");
                            if (deepslateItem != null) {
                                out.accept(deepslateItem);
                            }
                            Item rawBlockItem = findItem("raw_" + oreId + "_block");
                            if (rawBlockItem != null) {
                                out.accept(rawBlockItem);
                            }
                        }
                        for (String oreId : ProcessingCatalog.ORE_VEIN_IDS) {
                            Item shardItem = findItem(oreId + "_shard");
                            if (shardItem != null) {
                                out.accept(shardItem);
                            }
                        }
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BUCKETS = TABS.register(
            "buckets",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.buckets"))
                    .icon(() -> com.grittycraft.metallurgy.MetalBucketItem.createLiquid("copper", "water"))
                    .displayItems((params, out) -> {
                        // Iron uses vanilla buckets; only register non-iron metal buckets here
                        String[] metals = {"copper", "gold", "tin", "lead", "silver", "nickel", "zinc", "aluminum", "bronze", "brass", "steel", "titanium", "tungsten"};
                        for (String m : metals) {
                            out.accept(com.grittycraft.metallurgy.MetalBucketItem.createEmpty(m));
                        }
                        out.accept(com.grittycraft.metallurgy.FoundryCatalog.CREOSOTE_BUCKET.get());
                        for (String kind : new String[]{"water", "lava", "creosote", "milk", "cod", "salmon", "pufferfish", "tropical_fish", "axolotl", "tadpole"}) {
                            out.accept(com.grittycraft.metallurgy.MetalBucketItem.createLiquid("copper", kind));
                        }
                        for (com.grittycraft.metallurgy.MoltenMetal metal : com.grittycraft.metallurgy.MoltenMetalCatalog.all()) {
                            out.accept(com.grittycraft.metallurgy.MetalBucketItem.createMolten("steel", metal, 1000));
                        }
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FURNITURE = TABS.register(
            "furniture",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.furniture"))
                    .icon(() -> new ItemStack(com.grittycraft.station.FurnitureCatalog.WOODEN_TABLE.get()))
                    .displayItems((params, out) -> {
                        // Tables, work tables, cabinets, chairs, benches, glue maker, seed extractor, wood disassembler
                        com.grittycraft.station.FurnitureCatalog.allBlocks().forEach(b -> out.accept(b.get()));
                        // Workbenches
                        out.accept(GrittyItems.DIRT_WORKBENCH.get());
                        WorkbenchCatalog.allItems().forEach(item -> out.accept(item.get()));
                        // Furnaces & multiblock controllers
                        out.accept(StationCatalog.MUD_BRICK_FURNACE.get());
                        out.accept(StationCatalog.STONE_BRICK_FURNACE.get());
                        out.accept(StationCatalog.SANDSTONE_BRICK_FURNACE.get());
                        out.accept(StationCatalog.BRICK_FURNACE.get());
                        out.accept(StationCatalog.OBSIDIAN_FURNACE.get());
                        out.accept(StationCatalog.BASALT_FURNACE.get());
                        out.accept(StationCatalog.TIN_FURNACE.get());
                        out.accept(StationCatalog.LEAD_FURNACE.get());
                        out.accept(StationCatalog.COPPER_FURNACE.get());
                        out.accept(StationCatalog.BRASS_FURNACE.get());
                        out.accept(StationCatalog.BRONZE_FURNACE.get());
                        out.accept(StationCatalog.ALUMINUM_FURNACE.get());
                        out.accept(StationCatalog.IRON_FURNACE.get());
                        out.accept(StationCatalog.NICKEL_FURNACE.get());
                        out.accept(StationCatalog.STEEL_FURNACE.get());
                        out.accept(StationCatalog.STAINLESS_STEEL_FURNACE.get());
                        out.accept(StationCatalog.TITANIUM_FURNACE.get());
                        out.accept(StationCatalog.TUNGSTEN_STEEL_FURNACE.get());
                        out.accept(StationCatalog.COKE_OVEN_CONTROLLER.get());
                        out.accept(StationCatalog.BLAST_FURNACE_CONTROLLER.get());
                    })
                    .build()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ALLOYS = TABS.register(
            "alloys",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft.alloys"))
                    .icon(() -> new ItemStack(AlloyCatalog.ingot("stainless_steel_304").get()))
                    .displayItems((params, out) -> {
                        for (MetalCatalog.BaseMetalEntries entries : MetalCatalog.baseMetals()) {
                            out.accept(entries.ingot().get());
                            out.accept(entries.plate().get());
                            out.accept(entries.nugget().get());
                            out.accept(entries.powder().get());
                            out.accept(entries.blockItem().get());
                        }
                        for (MetalCatalog.ExtraFormEntry extra : MetalCatalog.vanillaExtras()) {
                            out.accept(extra.item().get());
                        }
                        for (AlloyCatalog.Entries entries : AlloyCatalog.all()) {
                            out.accept(entries.ingot().get());
                            out.accept(entries.plate().get());
                            out.accept(entries.nugget().get());
                            out.accept(entries.powder().get());
                            out.accept(entries.blockItem().get());
                        }
                    })
                    .build()
    );

    private GrittyCreativeTabs() {
    }

    private static Item findItem(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, path));
    }
}

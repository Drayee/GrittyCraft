package com.grittycraft.metallurgy;

import com.grittycraft.GrittyCraft;
import com.grittycraft.material.AlloyMaterial;
import com.grittycraft.material.AlloyMaterials;
import com.grittycraft.registry.AlloyCatalog;
import com.grittycraft.registry.MetalCatalog;
import com.grittycraft.tool.Blades;
import com.grittycraft.tool.ToolMaterial;
import com.grittycraft.tool.ToolMaterials;
import com.grittycraft.tool.ToolType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of all 20 molten fluids (13 base metals, 6 foundry alloys, 1 molten slag),
 * plus smelting input mappings, molten alloying ratios, and casting output resolution.
 */
public final class MoltenMetalCatalog {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, GrittyCraft.MODID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, GrittyCraft.MODID);

    private static final Map<String, MoltenMetal> BY_ID = new LinkedHashMap<>();
    private static final Map<Fluid, MoltenMetal> BY_FLUID = new LinkedHashMap<>();

    // --- 13 Base Metals ---
    public static final MoltenMetal IRON = reg("iron", "熔融铁", 0xFFD94A2B, 1100, false, false);
    public static final MoltenMetal COPPER = reg("copper", "熔融铜", 0xFFEA7C3C, 900, false, false);
    public static final MoltenMetal GOLD = reg("gold", "熔融金", 0xFFFFD84D, 850, false, false);
    public static final MoltenMetal TIN = reg("tin", "熔融锡", 0xFFD0D8E0, 500, false, false);
    public static final MoltenMetal LEAD = reg("lead", "熔融铅", 0xFF7D8596, 600, false, false);
    public static final MoltenMetal ZINC = reg("zinc", "熔融锌", 0xFFB8CAD6, 680, false, false);
    public static final MoltenMetal SILVER = reg("silver", "熔融银", 0xFFEAEFF5, 920, false, false);
    public static final MoltenMetal ALUMINUM = reg("aluminum", "熔融铝", 0xFFD8E0E8, 720, false, false);
    public static final MoltenMetal NICKEL = reg("nickel", "熔融镍", 0xFFD2C8A0, 1200, false, false);
    public static final MoltenMetal CHROMIUM = reg("chromium", "熔融铬", 0xFFC5D0DB, 1450, false, false);
    public static final MoltenMetal TUNGSTEN = reg("tungsten", "熔融钨", 0xFF5D6570, 1700, false, false);
    public static final MoltenMetal MANGANESE = reg("manganese", "熔融锰", 0xFF9F92AB, 1250, false, false);
    public static final MoltenMetal TITANIUM = reg("titanium", "熔融钛", 0xFFB9A8CC, 1500, false, false);

    // --- 6 Foundry Alloys (created by molten blending inside smeltery/furnace!) ---
    public static final MoltenMetal TIN_BRONZE = reg("tin_bronze", "熔融锡青铜", 0xFFD9873B, 920, true, false);
    public static final MoltenMetal BRASS = reg("brass", "熔融黄铜", 0xFFE8BF3A, 900, true, false);
    public static final MoltenMetal CARBON_STEEL = reg("carbon_steel", "熔融碳钢", 0xFF9096A0, 1300, true, false);
    public static final MoltenMetal ALUMINUM_BRONZE = reg("aluminum_bronze", "熔融铝青铜", 0xFFE0A955, 1020, true, false);
    public static final MoltenMetal CUPRONICKEL = reg("cupronickel", "熔融白铜", 0xFFE0E5EC, 1150, true, false);
    public static final MoltenMetal STAINLESS_STEEL_304 = reg("stainless_steel_304", "熔融304不锈钢", 0xFFC4CFD8, 1480, true, false);

    // --- 1 Molten Slag ---
    public static final MoltenMetal SLAG = reg("slag", "熔融炉渣", 0xFF6B533E, 850, false, true);

    static {
        // Auto-register molten fluids for every remaining alloy in AlloyMaterials (all 39 alloys total!)
        for (AlloyMaterial alloy : AlloyMaterials.all()) {
            if (!BY_ID.containsKey(alloy.path())) {
                int temp = switch (alloy.category()) {
                    case SOLDER -> 650;
                    case LIGHT -> 880;
                    case COPPER -> 950;
                    case STEEL -> 1380;
                    case FUNCTIONAL -> 1280;
                    case SUPERALLOY -> 1650;
                };
                reg(alloy.path(), "熔融" + alloy.path(), alloy.color(), temp, true, false);
            }
        }
    }

    /** Input smelting recipe entry. */
    public record SmeltResult(MoltenMetal metal, int amountMb, int minHeat, int slagMb, boolean fluxBoostable) {
    }

    /** Multi-fluid alloy recipe entry (amounts are per reaction batch in mB). */
    public record AlloyRecipe(String name, MoltenMetal result, int resultMb, int minHeat, List<FluidEntry> inputs) {
    }

    public record FluidEntry(MoltenMetal metal, int amountMb) {
    }

    public static final List<AlloyRecipe> ALLOY_RECIPES = List.of(
            new AlloyRecipe("锡青铜", TIN_BRONZE, 144, 900, List.of(
                    new FluidEntry(COPPER, 108), new FluidEntry(TIN, 36))),
            new AlloyRecipe("黄铜", BRASS, 144, 880, List.of(
                    new FluidEntry(COPPER, 108), new FluidEntry(ZINC, 36))),
            new AlloyRecipe("铝青铜", ALUMINUM_BRONZE, 144, 980, List.of(
                    new FluidEntry(COPPER, 108), new FluidEntry(ALUMINUM, 36))),
            new AlloyRecipe("白铜", CUPRONICKEL, 144, 1100, List.of(
                    new FluidEntry(COPPER, 108), new FluidEntry(NICKEL, 36))),
            new AlloyRecipe("304不锈钢", STAINLESS_STEEL_304, 160, 1400, List.of(
                    new FluidEntry(IRON, 112), new FluidEntry(CHROMIUM, 32), new FluidEntry(NICKEL, 16)))
    );

    /** Maps ore vein IDs to their smeltable MoltenMetal. */
    private static final Map<String, MoltenMetal> ORE_TO_METAL = Map.ofEntries(
            Map.entry("hematite", IRON),
            Map.entry("magnetite", IRON),
            Map.entry("limonite", IRON),
            Map.entry("chalcopyrite", COPPER),
            Map.entry("chalcocite", COPPER),
            Map.entry("malachite", COPPER),
            Map.entry("cassiterite", TIN),
            Map.entry("galena", LEAD),
            Map.entry("sphalerite", ZINC),
            Map.entry("argentite", SILVER),
            Map.entry("bauxite", ALUMINUM),
            Map.entry("pentlandite", NICKEL),
            Map.entry("chromite", CHROMIUM),
            Map.entry("wolframite", TUNGSTEN),
            Map.entry("pyrolusite", MANGANESE),
            Map.entry("ilmenite", TITANIUM)
    );

    private MoltenMetalCatalog() {
    }

    public static void init() {
        // Trigger static initialization.
    }

    private static MoltenMetal reg(String id, String displayName, int color, int temperature, boolean alloy, boolean slag) {
        MoltenMetal metal = new MoltenMetal(id, displayName, color, temperature, alloy, slag);
        BY_ID.put(id, metal);
        return metal;
    }

    public static Collection<MoltenMetal> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    @Nullable
    public static MoltenMetal get(String id) {
        return BY_ID.get(id);
    }

    @Nullable
    public static MoltenMetal forFluid(Fluid fluid) {
        if (BY_FLUID.isEmpty()) {
            for (MoltenMetal m : BY_ID.values()) {
                BY_FLUID.put(m.stillFluid(), m);
                BY_FLUID.put(m.flowingFluid(), m);
            }
        }
        return BY_FLUID.get(fluid);
    }

    @Nullable
    public static MoltenMetal forFluidStack(FluidStack stack) {
        return stack.isEmpty() ? null : forFluid(stack.getFluid());
    }

    public static int heatForMetal(MoltenMetal metal) {
        return metal.temperature();
    }

    /**
     * Resolves any smeltable ore, shard, raw ore, powder, ingot, plate, nugget, or block
     * into its molten metal output, required furnace heat, and slag byproduct.
     */
    @Nullable
    public static SmeltResult resolveSmelting(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Item item = stack.getItem();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String ns = id.getNamespace();
        String path = id.getPath();

        // Vanilla metal items
        if ("minecraft".equals(ns)) {
            return switch (path) {
                case "iron_ingot" -> new SmeltResult(IRON, MoltenMetal.INGOT_MB, IRON.temperature(), 0, false);
                case "iron_nugget" -> new SmeltResult(IRON, MoltenMetal.NUGGET_MB, IRON.temperature(), 0, false);
                case "iron_block" -> new SmeltResult(IRON, MoltenMetal.BLOCK_MB, IRON.temperature(), 0, false);
                case "raw_iron" -> new SmeltResult(IRON, MoltenMetal.RAW_ORE_MB, IRON.temperature(), 32, true);
                case "iron_ore", "deepslate_iron_ore" -> new SmeltResult(IRON, MoltenMetal.ORE_BLOCK_MB, IRON.temperature(), 64, true);
                case "copper_ingot" -> new SmeltResult(COPPER, MoltenMetal.INGOT_MB, COPPER.temperature(), 0, false);
                case "copper_block" -> new SmeltResult(COPPER, MoltenMetal.BLOCK_MB, COPPER.temperature(), 0, false);
                case "raw_copper" -> new SmeltResult(COPPER, MoltenMetal.RAW_ORE_MB, COPPER.temperature(), 32, true);
                case "copper_ore", "deepslate_copper_ore" -> new SmeltResult(COPPER, MoltenMetal.ORE_BLOCK_MB, COPPER.temperature(), 64, true);
                case "gold_ingot" -> new SmeltResult(GOLD, MoltenMetal.INGOT_MB, GOLD.temperature(), 0, false);
                case "gold_nugget" -> new SmeltResult(GOLD, MoltenMetal.NUGGET_MB, GOLD.temperature(), 0, false);
                case "gold_block" -> new SmeltResult(GOLD, MoltenMetal.BLOCK_MB, GOLD.temperature(), 0, false);
                case "raw_gold" -> new SmeltResult(GOLD, MoltenMetal.RAW_ORE_MB, GOLD.temperature(), 24, true);
                case "gold_ore", "deepslate_gold_ore" -> new SmeltResult(GOLD, MoltenMetal.ORE_BLOCK_MB, GOLD.temperature(), 48, true);
                default -> null;
            };
        }

        if (!GrittyCraft.MODID.equals(ns)) {
            return null;
        }

        // Slag item remelting
        if ("slag".equals(path)) {
            return new SmeltResult(SLAG, MoltenMetal.INGOT_MB, 850, 0, false);
        }
        if ("slag_brick".equals(path)) {
            return new SmeltResult(SLAG, MoltenMetal.INGOT_MB, 850, 0, false);
        }

        // GrittyCraft ore vein blocks / raw ores / shards
        if (path.endsWith("_ore")) {
            String ore = path.substring(0, path.length() - 4);
            MoltenMetal metal = ORE_TO_METAL.get(ore);
            if (metal != null) {
                return new SmeltResult(metal, MoltenMetal.ORE_BLOCK_MB, metal.temperature(), 64, true);
            }
        }
        if (path.startsWith("raw_")) {
            String ore = path.substring(4);
            MoltenMetal metal = ORE_TO_METAL.get(ore);
            if (metal != null) {
                return new SmeltResult(metal, MoltenMetal.RAW_ORE_MB, metal.temperature(), 32, true);
            }
        }
        if (path.endsWith("_shard")) {
            String ore = path.substring(0, path.length() - 6);
            MoltenMetal metal = ORE_TO_METAL.get(ore);
            if (metal != null) {
                return new SmeltResult(metal, MoltenMetal.SHARD_MB, metal.temperature(), 16, true);
            }
        }

        // Metal & alloy forms (ingot, plate, nugget, powder, block)
        for (String suffix : new String[]{"_ingot", "_plate", "_nugget", "_powder", "_block"}) {
            if (path.endsWith(suffix)) {
                String metalId = path.substring(0, path.length() - suffix.length());
                MoltenMetal metal = BY_ID.get(metalId);
                if (metal != null && !metal.isSlag()) {
                    int mb = switch (suffix) {
                        case "_nugget" -> MoltenMetal.NUGGET_MB;
                        case "_block" -> MoltenMetal.BLOCK_MB;
                        case "_powder" -> MoltenMetal.POWDER_MB;
                        default -> MoltenMetal.INGOT_MB;
                    };
                    return new SmeltResult(metal, mb, metal.temperature(), 0, false);
                }
            }
        }
        return null;
    }

    /** Returns the item produced by casting {@code metal} into {@code formKey}. */
    public static ItemStack resolveCastOutput(MoltenMetal metal, String formKey) {
        if (metal == null || formKey == null) {
            return ItemStack.EMPTY;
        }
        if (metal.isSlag()) {
            return switch (formKey) {
                case "ingot" -> new ItemStack(FoundryCatalog.SLAG_BRICK.get());
                case "block" -> new ItemStack(FoundryCatalog.SLAG_BRICK_BLOCK.get());
                default -> ItemStack.EMPTY;
            };
        }
        String id = metal.id();
        return switch (formKey) {
            case "ingot" -> lookupMetalItem(id, "ingot");
            case "plate" -> lookupMetalItem(id, "plate");
            case "nugget" -> lookupMetalItem(id, "nugget");
            case "block" -> lookupMetalBlock(id);
            case "axe_blade" -> createBlade(id, ToolType.AXE);
            case "pickaxe_blade" -> createBlade(id, ToolType.PICKAXE);
            case "shovel_blade" -> createBlade(id, ToolType.SHOVEL);
            case "hoe_blade" -> createBlade(id, ToolType.HOE);
            case "spear_blade" -> createBlade(id, ToolType.SPEAR);
            case "dagger_blade" -> createBlade(id, ToolType.DAGGER);
            case "hammer_head" -> createBlade(id, ToolType.HAMMER);
            case "small_hammer", "forged_tongs", "tin_snips", "hand_saw", "metal_file",
                 "metal_chisel", "adjustable_wrench", "screwdriver", "compass_square",
                 "vernier_caliper", "metal_drill", "metal_adze", "metal_plane", "welding_torch" -> {
                Item tool = BuiltInRegistries.ITEM.getOptional(
                        ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, formKey)).orElse(Items.AIR);
                yield tool == Items.AIR ? ItemStack.EMPTY : new ItemStack(tool);
            }
            default -> ItemStack.EMPTY;
        };
    }

    public static int requiredMbForForm(MoltenMetal metal, String formKey) {
        if (metal != null && metal.isSlag()) {
            return "block".equals(formKey) ? MoltenMetal.SLAG_BLOCK_MB : MoltenMetal.INGOT_MB;
        }
        return switch (formKey) {
            case "ingot", "plate" -> MoltenMetal.INGOT_MB;
            case "nugget" -> MoltenMetal.NUGGET_MB;
            case "block" -> MoltenMetal.BLOCK_MB;
            case "axe_blade", "pickaxe_blade", "shovel_blade",
                 "hoe_blade", "spear_blade", "dagger_blade", "hammer_head",
                 "small_hammer", "forged_tongs", "tin_snips", "hand_saw", "metal_file",
                 "metal_chisel", "adjustable_wrench", "screwdriver", "compass_square",
                 "vernier_caliper", "metal_drill", "metal_adze", "metal_plane", "welding_torch" -> MoltenMetal.BLADE_MB;
            default -> MoltenMetal.INGOT_MB;
        };
    }

    private static ItemStack lookupMetalItem(String metalId, String form) {
        if ("iron".equals(metalId)) {
            if ("ingot".equals(form)) return new ItemStack(Items.IRON_INGOT);
            if ("nugget".equals(form)) return new ItemStack(Items.IRON_NUGGET);
        } else if ("copper".equals(metalId)) {
            if ("ingot".equals(form)) return new ItemStack(Items.COPPER_INGOT);
        } else if ("gold".equals(metalId)) {
            if ("ingot".equals(form)) return new ItemStack(Items.GOLD_INGOT);
            if ("nugget".equals(form)) return new ItemStack(Items.GOLD_NUGGET);
        }
        Item found = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, metalId + "_" + form)
        ).orElse(Items.AIR);
        return found == Items.AIR ? ItemStack.EMPTY : new ItemStack(found);
    }

    private static ItemStack lookupMetalBlock(String metalId) {
        if ("iron".equals(metalId)) return new ItemStack(Items.IRON_BLOCK);
        if ("copper".equals(metalId)) return new ItemStack(Items.COPPER_BLOCK);
        if ("gold".equals(metalId)) return new ItemStack(Items.GOLD_BLOCK);
        MetalCatalog.BaseMetalEntries base = MetalCatalog.getBase(metalId);
        if (base != null) {
            return new ItemStack(base.blockItem().get());
        }
        Item found = BuiltInRegistries.ITEM.getOptional(
                ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, metalId + "_block")
        ).orElse(Items.AIR);
        return found == Items.AIR ? ItemStack.EMPTY : new ItemStack(found);
    }

    private static ItemStack createBlade(String metalId, ToolType type) {
        ToolMaterial mat = ToolMaterials.get(ResourceLocation.fromNamespaceAndPath(GrittyCraft.MODID, metalId));
        if (mat == null) {
            mat = ToolMaterials.get(ResourceLocation.withDefaultNamespace(metalId));
        }
        if (mat == null) {
            return ItemStack.EMPTY;
        }
        return Blades.create(type, mat);
    }
}

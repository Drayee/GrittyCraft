package com.grittycraft.metallurgy;

import com.grittycraft.GrittyCraft;
import com.grittycraft.material.AlloyMaterial;
import com.grittycraft.material.AlloyMaterials;
import com.grittycraft.registry.MetalCatalog;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Decoupled dynamic bucket: {@code layer0} is tinted by {@link #BUCKET_METAL}
 * and {@code layer1} is selected by {@link #CONTENT_KIND} (and tinted by liquid/molten color).
 * Supports scooping fluids and pouring EVERY content type back out into the world or fluid handlers.
 */
public class MetalBucketItem extends Item {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> BUCKET_METAL =
            DATA_COMPONENTS.register("metal_bucket_shell", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CONTENT_KIND =
            DATA_COMPONENTS.register("metal_bucket_content", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CONTENT_METAL =
            DATA_COMPONENTS.register("metal_bucket_molten_id", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> AMOUNT_MB =
            DATA_COMPONENTS.register("metal_bucket_amount", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> CONTENT_FLUID_ID =
            DATA_COMPONENTS.register("metal_bucket_fluid_id", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public MetalBucketItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack createEmpty(String bucketMetal) {
        if ("iron".equals(bucketMetal)) {
            return new ItemStack(Items.BUCKET);
        }
        ItemStack s = new ItemStack(FoundryCatalog.METAL_BUCKET.get());
        s.set(BUCKET_METAL.get(), bucketMetal);
        s.set(CONTENT_KIND.get(), "empty");
        return s;
    }

    public static ItemStack createLiquid(String bucketMetal, String kind) {
        if ("iron".equals(bucketMetal)) {
            if ("water".equals(kind)) return new ItemStack(Items.WATER_BUCKET);
            if ("lava".equals(kind)) return new ItemStack(Items.LAVA_BUCKET);
            if ("milk".equals(kind)) return new ItemStack(Items.MILK_BUCKET);
        }
        ItemStack s = createEmpty(bucketMetal);
        s.set(CONTENT_KIND.get(), kind);
        s.set(AMOUNT_MB.get(), 1000);
        return s;
    }

    public static ItemStack createFluid(String bucketMetal, Fluid fluid, int amountMb) {
        if (fluid == Fluids.WATER) return createLiquid(bucketMetal, "water");
        if (fluid == Fluids.LAVA) return createLiquid(bucketMetal, "lava");
        if (fluid == CreosoteFluid.STILL.get()) return createLiquid(bucketMetal, "creosote");
        MoltenMetal mm = MoltenMetalCatalog.forFluidStack(new FluidStack(fluid, 1000));
        if (mm != null) return createMolten(bucketMetal, mm, amountMb);
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
        ItemStack s = createEmpty(bucketMetal);
        s.set(CONTENT_KIND.get(), "fluid");
        s.set(CONTENT_FLUID_ID.get(), id.toString());
        s.set(AMOUNT_MB.get(), Math.max(1, amountMb));
        return s;
    }

    @Nullable
    public static Fluid getContentFluid(ItemStack stack) {
        String id = stack.get(CONTENT_FLUID_ID.get());
        if (id == null || id.isEmpty()) return null;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        Fluid f = BuiltInRegistries.FLUID.get(rl);
        return f == Fluids.EMPTY ? null : f;
    }

    public static ItemStack createMolten(String bucketMetal, MoltenMetal metal, int amountMb) {
        ItemStack s = createEmpty(bucketMetal);
        s.set(CONTENT_KIND.get(), "molten");
        s.set(CONTENT_METAL.get(), metal.id());
        s.set(AMOUNT_MB.get(), Math.max(1, amountMb));
        return s;
    }

    public static String getBucketMetal(ItemStack stack) {
        String id = stack.get(BUCKET_METAL.get());
        return id == null || id.isEmpty() ? "copper" : id;
    }

    public static String getContentKind(ItemStack stack) {
        String k = stack.get(CONTENT_KIND.get());
        return k == null || k.isEmpty() ? "empty" : k;
    }

    @Nullable
    public static MoltenMetal getContentMetal(ItemStack stack) {
        String id = stack.get(CONTENT_METAL.get());
        return id == null ? null : MoltenMetalCatalog.get(id);
    }

    public static int getAmountMb(ItemStack stack) {
        Integer amt = stack.get(AMOUNT_MB.get());
        return amt == null ? 0 : Math.max(0, amt);
    }

    public static float contentOverridePredicate(ItemStack stack) {
        return switch (getContentKind(stack)) {
            case "water", "lava", "creosote", "milk", "fluid" -> 0.1F;
            case "molten" -> 0.2F;
            case "cod" -> 0.3F;
            case "salmon" -> 0.4F;
            case "pufferfish" -> 0.5F;
            case "tropical_fish" -> 0.6F;
            case "axolotl" -> 0.7F;
            case "tadpole" -> 0.8F;
            default -> 0.0F;
        };
    }

    public static int getBucketColor(ItemStack stack) {
        String id = getBucketMetal(stack);
        if ("iron".equals(id)) return 0xFFD8D8D8;
        if ("copper".equals(id)) return 0xFFB87333;
        if ("gold".equals(id)) return 0xFFF2CC50;
        MetalCatalog.BaseMetalEntries base = MetalCatalog.getBase(id);
        if (base != null) return 0xFF000000 | (base.color() & 0x00FFFFFF);
        AlloyMaterial alloy = AlloyMaterials.get(id);
        if (alloy != null) return 0xFF000000 | (alloy.color() & 0x00FFFFFF);
        return 0xFFD8D8D8;
    }

    public static int getContentColor(ItemStack stack) {
        return switch (getContentKind(stack)) {
            case "water" -> 0xFF3F76E4;
            case "lava" -> 0xFFFF6A1A;
            case "creosote" -> CreosoteFluid.COLOR;
            case "milk" -> 0xFFF5F5F0;
            case "molten" -> {
                MoltenMetal m = getContentMetal(stack);
                yield m != null ? (0xFF000000 | (m.color() & 0x00FFFFFF)) : 0xFFFF8822;
            }
            case "fluid" -> {
                Fluid f = getContentFluid(stack);
                if (f != null) {
                    int tint = IClientFluidTypeExtensions.of(f).getTintColor();
                    if (tint != 0xFFFFFFFF && tint != 0) {
                        yield 0xFF000000 | (tint & 0x00FFFFFF);
                    }
                    ResourceLocation id = BuiltInRegistries.FLUID.getKey(f);
                    if (id.getPath().contains("witch")) yield 0xFF5A317A;
                }
                yield 0xFF7B68EE;
            }
            default -> 0xFFFFFFFF;
        };
    }

    private static String metalDisplayName(String id) {
        return switch (id) {
            case "iron" -> "铁";
            case "copper" -> "铜";
            case "gold" -> "金";
            case "tin" -> "锡";
            case "lead" -> "铅";
            case "silver" -> "银";
            case "nickel" -> "镍";
            case "zinc" -> "锌";
            case "aluminum" -> "铝";
            case "bronze" -> "青铜";
            case "brass" -> "黄铜";
            case "steel" -> "钢";
            case "titanium" -> "钛";
            case "tungsten" -> "钨";
            default -> id;
        };
    }

    private static String contentDisplayName(ItemStack stack) {
        return switch (getContentKind(stack)) {
            case "water" -> "水";
            case "lava" -> "岩浆";
            case "creosote" -> "杂酚油";
            case "milk" -> "牛奶";
            case "cod" -> "鳕鱼";
            case "salmon" -> "鲑鱼";
            case "pufferfish" -> "河豚";
            case "tropical_fish" -> "热带鱼";
            case "axolotl" -> "美西螈";
            case "tadpole" -> "蝌蚪";
            case "molten" -> {
                MoltenMetal m = getContentMetal(stack);
                yield m != null ? m.displayName() : "熔融金属";
            }
            case "fluid" -> {
                Fluid f = getContentFluid(stack);
                yield f != null ? new FluidStack(f, 1000).getHoverName().getString() : "未知液体";
            }
            default -> "";
        };
    }

    @Override
    public Component getName(ItemStack stack) {
        String shell = metalDisplayName(getBucketMetal(stack));
        String content = contentDisplayName(stack);
        if (content.isEmpty()) {
            return Component.literal(shell + "桶");
        }
        return Component.literal(shell + "桶（" + content + "）");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String kind = getContentKind(stack);
        if ("empty".equals(kind)) {
            tooltip.add(Component.literal("空桶 · 右键水源/岩浆收集").withStyle(ChatFormatting.GRAY));
        } else {
            int amt = getAmountMb(stack);
            String extra = amt > 0 ? " (" + amt + " mB)" : "";
            tooltip.add(Component.literal("内容物: " + contentDisplayName(stack) + extra).withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("右键方块即可倒出").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!"empty".equals(getContentKind(stack))) {
            return InteractionResultHolder.pass(stack);
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        BlockPos pos = hit.getBlockPos();
        FluidState fs = level.getFluidState(pos);
        String shell = getBucketMetal(stack);
        if (fs.is(Fluids.WATER)) {
            if (!level.isClientSide) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                return InteractionResultHolder.consume(createLiquid(shell, "water"));
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (fs.is(Fluids.LAVA)) {
            if (!level.isClientSide) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
                return InteractionResultHolder.consume(createLiquid(shell, "lava"));
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (fs.is(CreosoteFluid.STILL.get())) {
            if (!level.isClientSide) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
                return InteractionResultHolder.consume(createLiquid(shell, "creosote"));
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        MoltenMetal scoopedMetal = MoltenMetalCatalog.forFluidStack(new FluidStack(fs.getType(), 1000));
        if (scoopedMetal != null && fs.isSource()) {
            if (!level.isClientSide) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
                return InteractionResultHolder.consume(createMolten(shell, scoopedMetal, 1000));
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        // Generic modded fluid pickup (e.g. Ex Deorum witch water)
        if (fs.isSource() && fs.getType() != Fluids.EMPTY && level.getBlockState(pos).getBlock() instanceof LiquidBlock) {
            if (!level.isClientSide) {
                Fluid f = fs.getType();
                SoundEvent fillSound = f.getFluidType().getSound(player, level, pos, SoundActions.BUCKET_FILL);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
                level.playSound(null, pos, fillSound != null ? fillSound : SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                return InteractionResultHolder.consume(createFluid(shell, f, 1000));
            }
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        String kind = getContentKind(stack);
        if ("empty".equals(kind)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockPos placePos = clicked.relative(face);
        Player player = context.getPlayer();
        String shell = getBucketMetal(stack);

        // 1. Try pouring into fluid handler first
        if ("molten".equals(kind) || "creosote".equals(kind) || "water".equals(kind) || "lava".equals(kind) || "fluid".equals(kind)) {
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, clicked, face);
            if (handler != null) {
                FluidStack fs = switch (kind) {
                    case "water" -> new FluidStack(Fluids.WATER, 1000);
                    case "lava" -> new FluidStack(Fluids.LAVA, 1000);
                    case "creosote" -> new FluidStack(CreosoteFluid.STILL.get(), 1000);
                    case "fluid" -> {
                        Fluid f = getContentFluid(stack);
                        yield f != null ? new FluidStack(f, Math.max(1, getAmountMb(stack))) : FluidStack.EMPTY;
                    }
                    default -> {
                        MoltenMetal m = getContentMetal(stack);
                        yield m != null ? new FluidStack(m.stillFluid(), Math.max(1, getAmountMb(stack))) : FluidStack.EMPTY;
                    }
                };
                if (!fs.isEmpty()) {
                    int filled = handler.fill(fs, IFluidHandler.FluidAction.EXECUTE);
                    if (filled > 0) {
                        level.playSound(null, clicked,
                                "water".equals(kind) || "creosote".equals(kind) ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_EMPTY_LAVA,
                                SoundSource.BLOCKS, 0.85F, 1.0F);
                        int left = fs.getAmount() - filled;
                        if (left <= 0 && player != null && !player.getAbilities().instabuild) {
                            player.setItemInHand(context.getHand(), createEmpty(shell));
                        } else if (left > 0) {
                            stack.set(AMOUNT_MB.get(), left);
                        }
                        return InteractionResult.CONSUME;
                    }
                }
            }
        }

        // 2. Otherwise pour out directly into the world!
        BlockState target = level.getBlockState(placePos);
        if (!target.canBeReplaced() && !target.isAir()) {
            return InteractionResult.FAIL;
        }
        if ("water".equals(kind)) {
            level.setBlock(placePos, Blocks.WATER.defaultBlockState(), 11);
            level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else if ("lava".equals(kind)) {
            level.setBlock(placePos, Blocks.LAVA.defaultBlockState(), 11);
            level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else if ("creosote".equals(kind)) {
            level.setBlock(placePos, CreosoteFluid.BLOCK.get().defaultBlockState(), 11);
            level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.85F);
        } else if ("fluid".equals(kind)) {
            Fluid f = getContentFluid(stack);
            if (f != null) {
                level.setBlock(placePos, f.defaultFluidState().createLegacyBlock(), 11);
                SoundEvent emptySound = f.getFluidType().getSound(player, level, placePos, SoundActions.BUCKET_EMPTY);
                level.playSound(null, placePos, emptySound != null ? emptySound : SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        } else if ("molten".equals(kind)) {
            MoltenMetal m = getContentMetal(stack);
            if (m != null) {
                level.setBlock(placePos, m.fluidBlock().defaultBlockState(), 11);
            } else {
                level.setBlock(placePos, Blocks.LAVA.defaultBlockState(), 11);
            }
            level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 0.9F);
        } else if ("milk".equals(kind)) {
            if (level instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SPLASH, placePos.getX() + 0.5, placePos.getY() + 0.4, placePos.getZ() + 0.5, 8, 0.2, 0.15, 0.2, 0.02);
            }
            level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.9F, 1.1F);
        } else {
            // Mob bucket -> place water + spawn entity
            level.setBlock(placePos, Blocks.WATER.defaultBlockState(), 11);
            level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (level instanceof ServerLevel sl) {
                EntityType<?> entityType = switch (kind) {
                    case "cod" -> EntityType.COD;
                    case "salmon" -> EntityType.SALMON;
                    case "pufferfish" -> EntityType.PUFFERFISH;
                    case "tropical_fish" -> EntityType.TROPICAL_FISH;
                    case "axolotl" -> EntityType.AXOLOTL;
                    case "tadpole" -> EntityType.TADPOLE;
                    default -> null;
                };
                if (entityType != null) {
                    entityType.spawn(sl, placePos, MobSpawnType.BUCKET);
                }
            }
        }
        if (player != null && !player.getAbilities().instabuild) {
            player.setItemInHand(context.getHand(), createEmpty(shell));
        }
        return InteractionResult.CONSUME;
    }
}

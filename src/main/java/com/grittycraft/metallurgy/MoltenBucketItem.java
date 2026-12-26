package com.grittycraft.metallurgy;

import com.grittycraft.GrittyCraft;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Dynamic molten metal bucket produced by Tier 3 single-block furnaces
 * (obsidian / basalt / metal furnaces) when smelting ores with an empty bucket in the output slot.
 * Stores the exact {@link MoltenMetal} ID and mB amount, and can be right-clicked onto any
 * {@link IFluidHandler} (molten tank, casting table, casting basin, channel, pipe) to pour.
 */
public class MoltenBucketItem extends Item {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> METAL_ID =
            DATA_COMPONENTS.register("molten_bucket_metal", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> AMOUNT_MB =
            DATA_COMPONENTS.register("molten_bucket_amount", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public MoltenBucketItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack create(MoltenMetal metal, int amountMb) {
        ItemStack stack = new ItemStack(FoundryCatalog.MOLTEN_METAL_BUCKET.get());
        stack.set(METAL_ID.get(), metal.id());
        stack.set(AMOUNT_MB.get(), Math.max(1, amountMb));
        return stack;
    }

    @Nullable
    public static MoltenMetal getMetal(ItemStack stack) {
        String id = stack.get(METAL_ID.get());
        return id == null ? null : MoltenMetalCatalog.get(id);
    }

    public static int getAmountMb(ItemStack stack) {
        Integer amt = stack.get(AMOUNT_MB.get());
        return amt == null ? 0 : Math.max(0, amt);
    }

    @Override
    public Component getName(ItemStack stack) {
        MoltenMetal metal = getMetal(stack);
        if (metal == null) {
            return Component.literal("熔融金属桶");
        }
        return Component.literal(metal.displayName() + "桶");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        MoltenMetal metal = getMetal(stack);
        int amt = getAmountMb(stack);
        if (metal != null) {
            tooltip.add(Component.literal("内容物: " + metal.displayName() + " (" + amt + " mB)").withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("右键浇筑台/浇筑盆/熔融罐/导流槽倒入").withStyle(ChatFormatting.GRAY));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        MoltenMetal metal = getMetal(stack);
        int amt = getAmountMb(stack);
        if (metal == null || amt <= 0) {
            return InteractionResult.PASS;
        }
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, context.getClickedFace());
        if (handler != null) {
            int filled = handler.fill(new FluidStack(metal.stillFluid(), amt), IFluidHandler.FluidAction.EXECUTE);
            if (filled <= 0) {
                return InteractionResult.FAIL;
            }
            int left = amt - filled;
            if (left <= 0) {
                if (player != null && !player.getAbilities().instabuild) {
                    player.setItemInHand(context.getHand(), new ItemStack(Items.BUCKET));
                }
            } else {
                stack.set(AMOUNT_MB.get(), left);
            }
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        // Pour molten metal directly out into the world as a real LiquidBlock
        BlockPos placePos = pos.relative(context.getClickedFace());
        net.minecraft.world.level.block.state.BlockState target = level.getBlockState(placePos);
        if (!target.canBeReplaced() && !target.isAir()) {
            return InteractionResult.FAIL;
        }
        level.setBlock(placePos, metal.fluidBlock().defaultBlockState(), 11);
        level.playSound(null, placePos, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.9F, 0.9F);
        if (player != null && !player.getAbilities().instabuild) {
            player.setItemInHand(context.getHand(), new ItemStack(Items.BUCKET));
        }
        return InteractionResult.CONSUME;
    }
}

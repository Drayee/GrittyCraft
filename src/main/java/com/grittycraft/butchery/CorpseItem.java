package com.grittycraft.butchery;

import com.grittycraft.GrittyCraft;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot corpse item dropped by living entities (including players) when
 * the external {@code butchery} mod is not installed. Carve it on a {@link ButcheryTableBlock}.
 */
public class CorpseItem extends Item {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ENTITY_NAME =
            DATA_COMPONENTS.register("corpse_entity_name", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ENTITY_TYPE =
            DATA_COMPONENTS.register("corpse_entity_type", () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> IS_PLAYER =
            DATA_COMPONENTS.register("corpse_is_player", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    private static final String KEY_DROPS = "Drops";

    public CorpseItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack create(LivingEntity entity, boolean isPlayer,
                                   List<ItemStack> drops, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(ButcheryCatalog.CORPSE.get());
        stack.set(ENTITY_NAME.get(), entity.getName().getString());
        stack.set(ENTITY_TYPE.get(), BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
        stack.set(IS_PLAYER.get(), isPlayer);

        CompoundTag root = new CompoundTag();
        ListTag list = new ListTag();
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                Tag saved = drop.saveOptional(registries);
                if (saved instanceof CompoundTag ct) {
                    list.add(ct);
                }
            }
        }
        root.put(KEY_DROPS, list);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        return stack;
    }

    public static boolean isPlayerCorpse(ItemStack stack) {
        Boolean b = stack.get(IS_PLAYER.get());
        return Boolean.TRUE.equals(b);
    }

    public static List<ItemStack> readDrops(ItemStack stack, HolderLookup.Provider registries) {
        List<ItemStack> out = new ArrayList<>();
        CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return out;
        }
        CompoundTag root = cd.copyTag();
        if (!root.contains(KEY_DROPS, Tag.TAG_LIST)) {
            return out;
        }
        ListTag list = root.getList(KEY_DROPS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            ItemStack parsed = ItemStack.parseOptional(registries, list.getCompound(i));
            if (!parsed.isEmpty()) {
                out.add(parsed);
            }
        }
        return out;
    }

    @Override
    public Component getName(ItemStack stack) {
        String name = stack.get(ENTITY_NAME.get());
        if (name == null || name.isEmpty()) {
            return Component.translatable("item.grittycraft.corpse");
        }
        return Component.literal(name + "的尸体");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (isPlayerCorpse(stack)) {
            tooltip.add(Component.literal("玩家遗体 · 内含掉落物品栏 + 腐肉(4-8) + 骨头(1-3)")
                    .withStyle(ChatFormatting.YELLOW));
        } else {
            tooltip.add(Component.literal("生物尸体 · 放到分尸台上用匕首拆解")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("分尸产出：原掉落物 5~10 倍")
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}

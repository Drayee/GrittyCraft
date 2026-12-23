package com.grittycraft.tool;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

public record ModularToolStats(
        int maxDamage,
        float miningSpeed,
        float attackDamage,
        float attackSpeed,
        TagKey<Block> incorrectBlocksForDrops
) {
    public static ModularToolStats compute(ToolType toolType, ToolPartsComponent parts) {
        ToolMaterial head = parts.headMaterial();
        ToolMaterial handle = parts.handleMaterial();
        ToolMaterial binding = parts.bindingMaterial();

        int maxDamage = Math.max(
                1,
                Math.round(head.durability() * handle.durabilityMultiplier() * binding.durabilityMultiplier())
                        + binding.durabilityBonus()
        );
        float miningSpeed = head.miningSpeed() * handle.speedMultiplier() * binding.speedMultiplier();
        float attackDamage = toolType.baseDamage() + head.attackDamage();
        float attackSpeed = toolType.baseAttackSpeed() + handle.attackSpeedBonus();
        TagKey<Block> incorrect = head.incorrectBlocksForDrops() != null
                ? head.incorrectBlocksForDrops()
                : BlockTags.INCORRECT_FOR_WOODEN_TOOL;

        return new ModularToolStats(maxDamage, miningSpeed, attackDamage, attackSpeed, incorrect);
    }

    public static void applyToStack(ItemStack stack, ToolType toolType, ToolPartsComponent parts) {
        ModularToolStats stats = compute(toolType, parts);
        stack.set(ModularToolData.TOOL_PARTS.get(), parts);
        stack.set(DataComponents.MAX_DAMAGE, stats.maxDamage());
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, createAttributes(stats));
        stack.set(DataComponents.TOOL, createToolComponent(toolType, stats));
    }

    public static ItemAttributeModifiers createAttributes(ModularToolStats stats) {
        return ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, stats.attackDamage(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, stats.attackSpeed(), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
    }

    public static Tool createToolComponent(ToolType toolType, ModularToolStats stats) {
        if (toolType.isWeapon()) {
            return new Tool(
                    List.of(
                            Tool.Rule.minesAndDrops(List.of(Blocks.COBWEB), 15.0F),
                            Tool.Rule.overrideSpeed(BlockTags.SWORD_EFFICIENT, 1.5F)
                    ),
                    1.0F,
                    2
            );
        }
        return new Tool(
                List.of(
                        Tool.Rule.deniesDrops(stats.incorrectBlocksForDrops()),
                        Tool.Rule.minesAndDrops(toolType.mineableTag(), stats.miningSpeed())
                ),
                1.0F,
                1
        );
    }
}

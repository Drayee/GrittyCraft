package com.grittycraft.tool;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public enum ToolType {
    AXE("axe", 6.0F, -3.2F, BlockTags.MINEABLE_WITH_AXE, false),
    SHOVEL("shovel", 2.5F, -3.0F, BlockTags.MINEABLE_WITH_SHOVEL, false),
    PICKAXE("pickaxe", 1.0F, -2.8F, BlockTags.MINEABLE_WITH_PICKAXE, false),
    HOE("hoe", 0.0F, -3.0F, BlockTags.MINEABLE_WITH_HOE, false),
    SPEAR("spear", 4.0F, -2.6F, null, true),
    DAGGER("dagger", 2.0F, -1.8F, null, true),
    HAMMER("hammer", 5.5F, -3.1F, BlockTags.MINEABLE_WITH_PICKAXE, false);

    private final String id;
    private final float baseDamage;
    private final float baseAttackSpeed;
    private final TagKey<Block> mineableTag;
    private final boolean weapon;

    ToolType(String id, float baseDamage, float baseAttackSpeed, TagKey<Block> mineableTag, boolean weapon) {
        this.id = id;
        this.baseDamage = baseDamage;
        this.baseAttackSpeed = baseAttackSpeed;
        this.mineableTag = mineableTag;
        this.weapon = weapon;
    }

    public String id() {
        return this.id;
    }

    public float baseDamage() {
        return this.baseDamage;
    }

    public float baseAttackSpeed() {
        return this.baseAttackSpeed;
    }

    public TagKey<Block> mineableTag() {
        return this.mineableTag;
    }

    public boolean isWeapon() {
        return this.weapon;
    }
}

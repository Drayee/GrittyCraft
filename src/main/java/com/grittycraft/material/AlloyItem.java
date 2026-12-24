package com.grittycraft.material;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * An alloy item (ingot, plate or powder). Its display name is built from the alloy name
 * and the form pattern, e.g. "锡青铜锭" / "Tin Bronze Ingot".
 */
public class AlloyItem extends Item {
    private final AlloyMaterial material;
    private final AlloyForm form;

    public AlloyItem(AlloyMaterial material, AlloyForm form, Properties properties) {
        super(properties);
        this.material = material;
        this.form = form;
    }

    public AlloyMaterial material() {
        return this.material;
    }

    public AlloyForm form() {
        return this.form;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.form.itemNameKey(), this.material.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        AlloyTooltips.append(this.material, tooltip);
    }
}

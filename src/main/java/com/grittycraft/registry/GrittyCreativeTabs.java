package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class GrittyCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GrittyCraft.MODID);

    public static final RegistryObject<CreativeModeTab> GRITTYCRAFT = TABS.register(
            "grittycraft",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft"))
                    .icon(() -> new ItemStack(GrittyItems.DIRT_WORKBENCH.get()))
                    .displayItems((parameters, output) -> GrittyItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build()
    );

    private GrittyCreativeTabs() {
    }
}

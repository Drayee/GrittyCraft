package com.grittycraft.registry;

import com.grittycraft.GrittyCraft;
import com.grittycraft.tool.ModularToolItem;
import com.grittycraft.tool.ToolPartsComponent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.Set;

public final class GrittyCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GrittyCraft.MODID);

    public static final RegistryObject<CreativeModeTab> GRITTYCRAFT = TABS.register(
            "grittycraft",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.grittycraft"))
                    .icon(() -> new ItemStack(GrittyItems.DIRT_WORKBENCH.get()))
                    .displayItems((parameters, output) -> {
                        Set<Item> hiddenLegacy = Set.of(
                                GrittyItems.FLINT_AXE.get(),
                                GrittyItems.FLINT_SHOVEL.get(),
                                GrittyItems.FLINT_SPEAR.get(),
                                GrittyItems.FLINT_DAGGER.get()
                        );
                        GrittyItems.ITEMS.getEntries().forEach(holder -> {
                            Item item = holder.get();
                            if (hiddenLegacy.contains(item)) {
                                return;
                            }
                            if (item instanceof ModularToolItem) {
                                output.accept(ModularToolItem.createWithParts(item, ToolPartsComponent.DEFAULT));
                            } else {
                                output.accept(item);
                            }
                        });
                    })
                    .build()
    );

    private GrittyCreativeTabs() {
    }
}

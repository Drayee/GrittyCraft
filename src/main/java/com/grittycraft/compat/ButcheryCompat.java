package com.grittycraft.compat;

import com.grittycraft.butchery.ButcheryCatalog;
import com.grittycraft.registry.GrittyItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Weak-dependency compatibility adapter for the external {@code butchery} mod.
 * When loaded:
 * <ul>
 *   <li>Hides and disables GrittyCraft's built-in {@code corpse} and {@code butchery_table}.</li>
 *   <li>Drops blood plasma from warm-blooded / humanoid living entities.</li>
 *   <li>Datapack tags expose GrittyCraft daggers as butcher knives.</li>
 * </ul>
 */
public final class ButcheryCompat {
    public static final String MODID = "butchery";

    private static final String[] BLOOD_ITEM_CANDIDATES = {
            "butchery:blood_plasma",
            "butchery:blood",
            "butchery:animal_blood",
            "butchery:blood_bottle",
            "butchery:blood_bucket"
    };

    private ButcheryCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MODID);
    }

    public static boolean isSupersededItem(Item item) {
        if (!isLoaded()) {
            return false;
        }
        return item == ButcheryCatalog.CORPSE.get() || item == ButcheryCatalog.BUTCHERY_TABLE_ITEM.get();
    }

    public static void onLivingDrops(LivingDropsEvent event) {
        if (!isLoaded()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !dropsBloodPlasma(entity)) {
            return;
        }
        if (entity.getRandom().nextFloat() >= 0.45F) {
            return;
        }
        Item bloodItem = resolveBloodItem();
        int count = 1 + entity.getRandom().nextInt(2);
        event.getDrops().add(new ItemEntity(
                entity.level(),
                entity.getX(), entity.getY() + 0.25, entity.getZ(),
                new ItemStack(bloodItem, count)
        ));
    }

    private static boolean dropsBloodPlasma(LivingEntity entity) {
        return entity instanceof Animal
                || entity instanceof AbstractVillager
                || entity instanceof Player
                || entity instanceof Zombie
                || entity instanceof Husk
                || entity instanceof Drowned
                || entity instanceof Piglin
                || entity instanceof Pillager
                || entity instanceof Vindicator
                || entity instanceof Witch;
    }

    private static Item resolveBloodItem() {
        for (String raw : BLOOD_ITEM_CANDIDATES) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(raw));
            if (item != Items.AIR) {
                return item;
            }
        }
        return GrittyItems.BLOOD_GLUE.get();
    }
}

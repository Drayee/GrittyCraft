package com.grittycraft.butchery;

import com.grittycraft.compat.ButcheryCompat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Built-in fallback death handler (active only when the external {@code butchery} mod is NOT installed):
 * converts drops of any living entity (and players) into a single {@link CorpseItem}
 * to be carved on a {@link ButcheryTableBlock}.
 */
public final class CorpseButcheryHandler {
    private CorpseButcheryHandler() {
    }

    public static void onLivingDrops(LivingDropsEvent event) {
        if (ButcheryCompat.isLoaded()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        boolean isPlayer = entity instanceof Player;
        if (!isPlayer && event.getDrops().isEmpty()) {
            return;
        }

        List<ItemStack> saved = new ArrayList<>(event.getDrops().size());
        for (ItemEntity itemEntity : event.getDrops()) {
            ItemStack s = itemEntity.getItem();
            if (!s.isEmpty()) {
                saved.add(s.copy());
            }
        }
        if (!isPlayer && saved.isEmpty()) {
            return;
        }

        ItemStack corpse = CorpseItem.create(entity, isPlayer, saved, entity.registryAccess());
        event.getDrops().clear();
        event.getDrops().add(new ItemEntity(
                entity.level(),
                entity.getX(), entity.getY() + 0.25, entity.getZ(),
                corpse
        ));
    }
}

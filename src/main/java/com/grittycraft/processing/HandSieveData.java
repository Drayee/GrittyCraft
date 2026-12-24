package com.grittycraft.processing;

import com.grittycraft.GrittyCraft;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Data component and helpers for the sieve mesh installed in a hand sieve.
 *
 * <p>The component stores the serialized {@link SieveBlock.MeshType} name (for example
 * {@code "iron"}); it is absent when no mesh is installed.
 */
public final class HandSieveData {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, GrittyCraft.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> MESH =
            DATA_COMPONENTS.register(
                    "hand_sieve_mesh",
                    () -> DataComponentType.<String>builder()
                            .persistent(Codec.STRING)
                            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                            .cacheEncoding()
                            .build()
            );

    private HandSieveData() {
    }

    /** Installed mesh type, or {@link SieveBlock.MeshType#NONE} when nothing is installed. */
    public static SieveBlock.MeshType getMesh(ItemStack stack) {
        String name = stack.get(MESH.get());
        if (name == null) {
            return SieveBlock.MeshType.NONE;
        }
        for (SieveBlock.MeshType type : SieveBlock.MeshType.values()) {
            if (type.getSerializedName().equals(name)) {
                return type;
            }
        }
        return SieveBlock.MeshType.NONE;
    }

    public static void setMesh(ItemStack stack, SieveBlock.MeshType type) {
        if (type == null || type == SieveBlock.MeshType.NONE) {
            stack.remove(MESH.get());
        } else {
            stack.set(MESH.get(), type.getSerializedName());
        }
    }

    public static void clearMesh(ItemStack stack) {
        stack.remove(MESH.get());
    }

    /**
     * Predicate value for the hand sieve item model overrides: the mesh type ordinal
     * ({@code 0} when no mesh is installed).
     */
    public static float meshOrdinal(ItemStack stack) {
        return getMesh(stack).ordinal();
    }
}

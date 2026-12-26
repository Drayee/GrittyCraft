package com.grittycraft.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record ToolPartsComponent(ResourceLocation head, ResourceLocation handle, ResourceLocation binding) {
    public static final ToolPartsComponent DEFAULT = new ToolPartsComponent(
            ToolMaterials.FLINT_ID,
            ToolMaterials.SOFT_BRANCH_ID,
            ToolMaterials.GRASS_ROPE_ID
    );

    public static final Codec<ToolPartsComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("head").forGetter(ToolPartsComponent::head),
            ResourceLocation.CODEC.fieldOf("handle").forGetter(ToolPartsComponent::handle),
            ResourceLocation.CODEC.fieldOf("binding").forGetter(ToolPartsComponent::binding)
    ).apply(instance, ToolPartsComponent::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToolPartsComponent> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ToolPartsComponent::head,
            ResourceLocation.STREAM_CODEC, ToolPartsComponent::handle,
            ResourceLocation.STREAM_CODEC, ToolPartsComponent::binding,
            ToolPartsComponent::new
    );

    public ToolMaterial headMaterial() {
        return ToolMaterials.getOrDefault(this.head, ToolPartType.HEAD);
    }

    public ToolMaterial handleMaterial() {
        return ToolMaterials.getOrDefault(this.handle, ToolPartType.HANDLE);
    }

    public ToolMaterial bindingMaterial() {
        return ToolMaterials.getOrDefault(this.binding, ToolPartType.BINDING);
    }
}

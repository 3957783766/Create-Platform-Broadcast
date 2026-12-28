package com.stationbroadcast.config;

import io.netty.handler.codec.DecoderException;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * A speaker bound to a broadcast server. The dimension is stored so a server
 * can control speakers placed in other dimensions or far away from it.
 */
public record BoundSpeaker(ResourceLocation dimension, BlockPos pos, String group) {

    public BoundSpeaker {
        dimension = dimension == null ? Level.OVERWORLD.location() : dimension;
        pos = Objects.requireNonNullElse(pos, BlockPos.ZERO).immutable();
        group = BroadcastServerConfig.sanitizeGroup(group, BroadcastServerConfig.DEFAULT_GROUP);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Dim", dimension.toString());
        tag.putIntArray("Pos", new int[]{pos.getX(), pos.getY(), pos.getZ()});
        tag.putString("Group", group);
        return tag;
    }

    public static BoundSpeaker fromNbt(CompoundTag tag) {
        if (tag == null) {
            return null;
        }
        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("Dim"));
        if (dimension == null) {
            return null;
        }
        int[] coordinates = tag.getIntArray("Pos");
        if (coordinates.length != 3) {
            return null;
        }
        return new BoundSpeaker(dimension,
                new BlockPos(coordinates[0], coordinates[1], coordinates[2]),
                tag.getString("Group"));
    }

    public void writeTo(RegistryFriendlyByteBuf buf) {
        buf.writeUtf(dimension.toString(), 256);
        buf.writeBlockPos(pos);
        buf.writeUtf(group, BroadcastServerConfig.MAX_GROUP_LENGTH);
    }

    public static BoundSpeaker decode(RegistryFriendlyByteBuf buf) {
        String dimensionText = buf.readUtf(256);
        ResourceLocation dimension = ResourceLocation.tryParse(dimensionText);
        BlockPos pos = buf.readBlockPos();
        String group = buf.readUtf(BroadcastServerConfig.MAX_GROUP_LENGTH);
        if (dimension == null) {
            throw new DecoderException("Invalid speaker dimension: " + dimensionText);
        }
        return new BoundSpeaker(dimension, pos, group);
    }
}

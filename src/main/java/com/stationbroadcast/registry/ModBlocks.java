package com.stationbroadcast.registry;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.block.BroadcastServerBlock;
import com.stationbroadcast.block.PlatformDisplayBlock;
import com.stationbroadcast.block.StationSpeakerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(StationBroadcastMod.MOD_ID);

    public static final DeferredBlock<StationSpeakerBlock> STATION_SPEAKER = BLOCKS.register(
            "station_speaker",
            () -> new StationSpeakerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<BroadcastServerBlock> BROADCAST_SERVER = BLOCKS.register(
            "broadcast_server",
            () -> new BroadcastServerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    public static final DeferredBlock<PlatformDisplayBlock> PLATFORM_DISPLAY = BLOCKS.register(
            "platform_display",
            () -> new PlatformDisplayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));

    private ModBlocks() {
    }
}

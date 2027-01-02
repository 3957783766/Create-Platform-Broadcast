package com.stationbroadcast.client.ponder;

import com.stationbroadcast.StationBroadcastMod;
import com.stationbroadcast.registry.ModBlocks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public final class StationBroadcastPonderPlugin implements PonderPlugin {
    public static final ResourceLocation TAG = ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, "platform_broadcast");

    @Override
    public String getModId() {
        return StationBroadcastMod.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.addStoryBoard(id("station_speaker"), "station_speaker", StationBroadcastPonderScenes::stationSpeaker, TAG);
        helper.addStoryBoard(id("broadcast_server"), "broadcast_server", StationBroadcastPonderScenes::broadcastServer, TAG);
        helper.addStoryBoard(id("platform_display"), "platform_display", StationBroadcastPonderScenes::platformDisplay, TAG);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(TAG)
                .title("Platform Broadcast")
                .description("Station announcements, broadcasts and platform displays")
                .addToIndex()
                .item(ModBlocks.STATION_SPEAKER.get().asItem(), true, true)
                .register();
        helper.addTagToComponent(id("station_speaker"), TAG);
        helper.addTagToComponent(id("broadcast_server"), TAG);
        helper.addTagToComponent(id("platform_display"), TAG);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(StationBroadcastMod.MOD_ID, path);
    }
}

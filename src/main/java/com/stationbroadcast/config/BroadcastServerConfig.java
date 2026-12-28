package com.stationbroadcast.config;

import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Immutable, self-sanitizing configuration of a broadcast server block:
 * bound speakers with groups, remote broadcast text and daily schedules.
 */
public record BroadcastServerConfig(
        List<BoundSpeaker> speakers,
        String bindGroup,
        String remoteText,
        String remoteGroup,
        List<BroadcastSchedule> schedules,
        boolean allowNonOp) {

    public static final int MAX_SPEAKERS = 128;
    public static final int MAX_GROUP_LENGTH = 24;
    public static final String DEFAULT_GROUP = "默认";
    public static final String DEFAULT_REMOTE_TEXT = "各位旅客请注意，车站广播。";
    public static final int SCHEDULE_COUNT = BroadcastSchedule.COUNT;

    public static final BroadcastServerConfig DEFAULT = new BroadcastServerConfig(
            List.of(), DEFAULT_GROUP, DEFAULT_REMOTE_TEXT, "", defaultSchedules(), true);

    public static final StreamCodec<RegistryFriendlyByteBuf, BroadcastServerConfig> STREAM_CODEC =
            StreamCodec.of(BroadcastServerConfig::encode, BroadcastServerConfig::decode);

    public BroadcastServerConfig {
        speakers = normalizeSpeakers(speakers);
        bindGroup = sanitizeGroup(bindGroup, DEFAULT_GROUP);
        remoteText = SpeakerConfig.sanitizeText(remoteText);
        remoteGroup = sanitizeGroup(remoteGroup, "");
        schedules = normalizeSchedules(schedules);
    }

    public static String sanitizeGroup(String raw, String fallback) {
        String clean = AutoSettings.sanitizeLine(raw, MAX_GROUP_LENGTH);
        return clean.isEmpty() ? fallback : clean;
    }

    private static List<BoundSpeaker> normalizeSpeakers(List<BoundSpeaker> raw) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        LinkedHashMap<String, BoundSpeaker> unique = new LinkedHashMap<>();
        for (BoundSpeaker speaker : raw) {
            if (speaker == null) {
                continue;
            }
            String key = speaker.dimension() + "|" + speaker.pos().asLong();
            if (unique.size() >= MAX_SPEAKERS && !unique.containsKey(key)) {
                break;
            }
            unique.put(key, speaker);
        }
        return List.copyOf(unique.values());
    }

    private static List<BroadcastSchedule> normalizeSchedules(List<BroadcastSchedule> raw) {
        List<BroadcastSchedule> result = new ArrayList<>(SCHEDULE_COUNT);
        for (int i = 0; i < SCHEDULE_COUNT; i++) {
            BroadcastSchedule schedule = raw != null && i < raw.size() ? raw.get(i) : null;
            result.add(schedule != null ? schedule : defaultSchedule(i));
        }
        return List.copyOf(result);
    }

    private static List<BroadcastSchedule> defaultSchedules() {
        List<BroadcastSchedule> result = new ArrayList<>(SCHEDULE_COUNT);
        for (int i = 0; i < SCHEDULE_COUNT; i++) {
            result.add(defaultSchedule(i));
        }
        return List.copyOf(result);
    }

    private static BroadcastSchedule defaultSchedule(int index) {
        return BroadcastSchedule.empty(8 * 60 + index * 60);
    }

    public int findSpeaker(ResourceLocation dimension, BlockPos pos) {
        if (dimension == null || pos == null) {
            return -1;
        }
        for (int i = 0; i < speakers.size(); i++) {
            BoundSpeaker speaker = speakers.get(i);
            if (speaker.dimension().equals(dimension) && samePos(speaker.pos(), pos)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean samePos(BlockPos a, BlockPos b) {
        return a.getX() == b.getX() && a.getY() == b.getY() && a.getZ() == b.getZ();
    }

    public List<String> distinctGroups() {
        LinkedHashMap<String, String> groups = new LinkedHashMap<>();
        for (BoundSpeaker speaker : speakers) {
            groups.putIfAbsent(speaker.group().toLowerCase(Locale.ROOT), speaker.group());
        }
        return List.copyOf(groups.values());
    }

    public List<BoundSpeaker> speakersInGroup(String group) {
        String target = sanitizeGroup(group, "");
        if (target.isEmpty()) {
            return speakers;
        }
        List<BoundSpeaker> result = new ArrayList<>();
        for (BoundSpeaker speaker : speakers) {
            if (speaker.group().equalsIgnoreCase(target)) {
                result.add(speaker);
            }
        }
        return List.copyOf(result);
    }

    public BroadcastServerConfig withSpeakers(List<BoundSpeaker> value) {
        return new BroadcastServerConfig(value, bindGroup, remoteText, remoteGroup, schedules, allowNonOp);
    }

    public BroadcastServerConfig withSpeakerAt(int index, BoundSpeaker speaker) {
        if (speaker == null) {
            return this;
        }
        List<BoundSpeaker> next = new ArrayList<>(speakers);
        if (index >= 0 && index < next.size()) {
            next.set(index, speaker);
        } else if (next.size() < MAX_SPEAKERS) {
            next.add(speaker);
        } else {
            return this;
        }
        return withSpeakers(next);
    }

    public BroadcastServerConfig withSpeakerAdded(BoundSpeaker speaker) {
        if (speaker == null) {
            return this;
        }
        int existing = findSpeaker(speaker.dimension(), speaker.pos());
        return withSpeakerAt(existing, speaker);
    }

    public BroadcastServerConfig withSpeakerGroup(int index, String group) {
        if (index < 0 || index >= speakers.size()) {
            return this;
        }
        BoundSpeaker old = speakers.get(index);
        return withSpeakerAt(index, new BoundSpeaker(old.dimension(), old.pos(), group));
    }

    public BroadcastServerConfig withSpeakerRemovedAt(int index) {
        if (index < 0 || index >= speakers.size()) {
            return this;
        }
        List<BoundSpeaker> next = new ArrayList<>(speakers);
        next.remove(index);
        return withSpeakers(next);
    }

    public BroadcastServerConfig withSpeakerRemoved(ResourceLocation dimension, BlockPos pos) {
        int index = findSpeaker(dimension, pos);
        return index < 0 ? this : withSpeakerRemovedAt(index);
    }

    public BroadcastServerConfig withBindGroup(String value) {
        return new BroadcastServerConfig(speakers, value, remoteText, remoteGroup, schedules, allowNonOp);
    }

    public BroadcastServerConfig withRemoteText(String value) {
        return new BroadcastServerConfig(speakers, bindGroup, value, remoteGroup, schedules, allowNonOp);
    }

    public BroadcastServerConfig withRemoteGroup(String value) {
        return new BroadcastServerConfig(speakers, bindGroup, remoteText, value, schedules, allowNonOp);
    }

    public BroadcastServerConfig withSchedules(List<BroadcastSchedule> value) {
        return new BroadcastServerConfig(speakers, bindGroup, remoteText, remoteGroup, value, allowNonOp);
    }

    public BroadcastServerConfig withSchedule(int index, BroadcastSchedule schedule) {
        if (index < 0 || index >= schedules.size()) {
            return this;
        }
        List<BroadcastSchedule> next = new ArrayList<>(schedules);
        next.set(index, schedule == null ? BroadcastSchedule.empty(8 * 60 + index * 60) : schedule);
        return withSchedules(next);
    }

    public BroadcastServerConfig withAllowNonOp(boolean value) {
        return new BroadcastServerConfig(speakers, bindGroup, remoteText, remoteGroup, schedules, value);
    }

    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        ListTag speakerList = new ListTag();
        for (BoundSpeaker speaker : speakers) {
            speakerList.add(speaker.toNbt());
        }
        tag.put("Speakers", speakerList);
        tag.putString("BindGroup", bindGroup);
        tag.putString("RemoteText", remoteText);
        tag.putString("RemoteGroup", remoteGroup);
        ListTag scheduleList = new ListTag();
        for (BroadcastSchedule schedule : schedules) {
            scheduleList.add(schedule.toNbt());
        }
        tag.put("Schedules", scheduleList);
        tag.putBoolean("AllowNonOp", allowNonOp);
        return tag;
    }

    public static BroadcastServerConfig fromNbt(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return DEFAULT;
        }
        List<BoundSpeaker> speakers = new ArrayList<>();
        if (tag.contains("Speakers", Tag.TAG_LIST)) {
            ListTag speakerList = tag.getList("Speakers", Tag.TAG_COMPOUND);
            for (int i = 0; i < speakerList.size(); i++) {
                BoundSpeaker speaker = BoundSpeaker.fromNbt(speakerList.getCompound(i));
                if (speaker != null) {
                    speakers.add(speaker);
                }
            }
        }
        List<BroadcastSchedule> schedules = new ArrayList<>();
        if (tag.contains("Schedules", Tag.TAG_LIST)) {
            ListTag scheduleList = tag.getList("Schedules", Tag.TAG_COMPOUND);
            for (int i = 0; i < scheduleList.size() && i < SCHEDULE_COUNT; i++) {
                schedules.add(BroadcastSchedule.fromNbt(scheduleList.getCompound(i)));
            }
        }
        return new BroadcastServerConfig(
                speakers,
                tag.contains("BindGroup") ? tag.getString("BindGroup") : DEFAULT_GROUP,
                tag.contains("RemoteText") ? tag.getString("RemoteText") : DEFAULT_REMOTE_TEXT,
                tag.contains("RemoteGroup") ? tag.getString("RemoteGroup") : "",
                schedules,
                !tag.contains("AllowNonOp") || tag.getBoolean("AllowNonOp"));
    }

    private static void encode(RegistryFriendlyByteBuf buf, BroadcastServerConfig config) {
        buf.writeVarInt(config.speakers().size());
        for (BoundSpeaker speaker : config.speakers()) {
            speaker.writeTo(buf);
        }
        buf.writeUtf(config.bindGroup(), MAX_GROUP_LENGTH);
        buf.writeUtf(config.remoteText(), SpeakerConfig.MAX_TEXT_LENGTH);
        buf.writeUtf(config.remoteGroup(), MAX_GROUP_LENGTH);
        buf.writeVarInt(config.schedules().size());
        for (BroadcastSchedule schedule : config.schedules()) {
            schedule.writeTo(buf);
        }
        buf.writeBoolean(config.allowNonOp());
    }

    private static BroadcastServerConfig decode(RegistryFriendlyByteBuf buf) {
        int speakerCount = buf.readVarInt();
        if (speakerCount < 0 || speakerCount > MAX_SPEAKERS) {
            throw new DecoderException("Invalid speaker count: " + speakerCount);
        }
        List<BoundSpeaker> speakers = new ArrayList<>(speakerCount);
        for (int i = 0; i < speakerCount; i++) {
            speakers.add(BoundSpeaker.decode(buf));
        }
        String bindGroup = buf.readUtf(MAX_GROUP_LENGTH);
        String remoteText = buf.readUtf(SpeakerConfig.MAX_TEXT_LENGTH);
        String remoteGroup = buf.readUtf(MAX_GROUP_LENGTH);
        int scheduleCount = buf.readVarInt();
        if (scheduleCount < 0 || scheduleCount > SCHEDULE_COUNT) {
            throw new DecoderException("Invalid schedule count: " + scheduleCount);
        }
        List<BroadcastSchedule> schedules = new ArrayList<>(scheduleCount);
        for (int i = 0; i < scheduleCount; i++) {
            schedules.add(BroadcastSchedule.decode(buf));
        }
        boolean allowNonOp = buf.readBoolean();
        return new BroadcastServerConfig(speakers, bindGroup, remoteText, remoteGroup, schedules, allowNonOp);
    }
}

package com.stationbroadcast.auto;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/**
 * Per-train announcement flags persisted in the speaker block entity so that
 * reloading a chunk does not replay already announced check-ins.
 */
public final class AutoBroadcastState {

    public static final int MAX_RETAINED_SERVICES = 512;

    public static final class ServiceState {
        public boolean startAnnounced;
        public boolean stopAnnounced;
        public boolean arrivalAnnounced;
        public boolean cancelAnnounced;
        public long lastStartTick = Long.MIN_VALUE;
        public long lastSeenTick;

        public ServiceState copy() {
            ServiceState copy = new ServiceState();
            copy.startAnnounced = startAnnounced;
            copy.stopAnnounced = stopAnnounced;
            copy.arrivalAnnounced = arrivalAnnounced;
            copy.cancelAnnounced = cancelAnnounced;
            copy.lastStartTick = lastStartTick;
            copy.lastSeenTick = lastSeenTick;
            return copy;
        }
    }

    private final Map<String, ServiceState> services = new LinkedHashMap<>();

    public ServiceState get(String key) {
        return key == null ? null : services.get(key);
    }

    public ServiceState getOrCreate(String key, long now) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        ServiceState state = services.get(key);
        if (state == null) {
            state = new ServiceState();
            state.lastSeenTick = now;
            services.put(key, state);
        }
        return state;
    }

    public void remove(String key) {
        if (key != null) {
            services.remove(key);
        }
    }

    public void clear() {
        services.clear();
    }

    public int size() {
        return services.size();
    }

    public Map<String, ServiceState> snapshot() {
        Map<String, ServiceState> copy = new LinkedHashMap<>();
        for (Map.Entry<String, ServiceState> entry : services.entrySet()) {
            copy.put(entry.getKey(), entry.getValue().copy());
        }
        return copy;
    }

    public void prune(long now, long ttlTicks) {
        Iterator<Map.Entry<String, ServiceState>> it = services.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, ServiceState> entry = it.next();
            ServiceState state = entry.getValue();
            if (now - state.lastSeenTick > ttlTicks) {
                it.remove();
            }
        }
        while (services.size() > MAX_RETAINED_SERVICES) {
            Iterator<String> keys = services.keySet().iterator();
            if (!keys.hasNext()) {
                break;
            }
            keys.next();
            keys.remove();
        }
    }

    public ListTag toNbt() {
        ListTag list = new ListTag();
        for (Map.Entry<String, ServiceState> entry : services.entrySet()) {
            ServiceState state = entry.getValue();
            CompoundTag tag = new CompoundTag();
            tag.putString("Key", entry.getKey());
            tag.putBoolean("Start", state.startAnnounced);
            tag.putBoolean("Stop", state.stopAnnounced);
            tag.putBoolean("Arrival", state.arrivalAnnounced);
            tag.putBoolean("Cancel", state.cancelAnnounced);
            tag.putLong("LastStart", state.lastStartTick);
            tag.putLong("LastSeen", state.lastSeenTick);
            list.add(tag);
        }
        return list;
    }

    public void loadNbt(ListTag list) {
        services.clear();
        if (list == null) {
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) instanceof CompoundTag tag) {
                String key = tag.getString("Key");
                if (key == null || key.isEmpty()) {
                    continue;
                }
                ServiceState state = new ServiceState();
                state.startAnnounced = tag.getBoolean("Start");
                state.stopAnnounced = tag.getBoolean("Stop");
                state.arrivalAnnounced = tag.getBoolean("Arrival");
                state.cancelAnnounced = tag.getBoolean("Cancel");
                state.lastStartTick = tag.contains("LastStart") ? tag.getLong("LastStart") : Long.MIN_VALUE;
                state.lastSeenTick = tag.getLong("LastSeen");
                services.put(key, state);
            }
        }
    }

    public void writeTo(CompoundTag tag, String tagName) {
        ListTag list = toNbt();
        if (list.isEmpty()) {
            tag.remove(tagName);
        } else {
            tag.put(tagName, list);
        }
    }

    public static AutoBroadcastState fromNbt(CompoundTag tag, String tagName) {
        AutoBroadcastState state = new AutoBroadcastState();
        if (tag != null && tag.contains(tagName, Tag.TAG_LIST)) {
            state.loadNbt(tag.getList(tagName, Tag.TAG_COMPOUND));
        }
        return state;
    }
}

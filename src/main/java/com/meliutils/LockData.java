package com.meliutils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Datos guardados en el mundo: jugadores con ragelock y admins que quieren avisos de ventana. */
public class LockData extends SavedData {
    private final Set<UUID> locked = new HashSet<>();
    private final Set<UUID> watchers = new HashSet<>();

    public static LockData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(LockData::load, LockData::new, AntiRageQuitName.ID);
    }

    public static LockData load(CompoundTag tag) {
        LockData d = new LockData();
        for (Tag t : tag.getList("locked", Tag.TAG_INT_ARRAY)) d.locked.add(NbtUtils.loadUUID(t));
        for (Tag t : tag.getList("watchers", Tag.TAG_INT_ARRAY)) d.watchers.add(NbtUtils.loadUUID(t));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag l = new ListTag();
        for (UUID id : locked) l.add(NbtUtils.createUUID(id));
        tag.put("locked", l);
        ListTag w = new ListTag();
        for (UUID id : watchers) w.add(NbtUtils.createUUID(id));
        tag.put("watchers", w);
        return tag;
    }

    public boolean isLocked(UUID id) { return locked.contains(id); }

    public void set(UUID id, boolean value) {
        if (value ? locked.add(id) : locked.remove(id)) setDirty();
    }

    public Set<UUID> all() { return locked; }

    public void setWatcher(UUID id, boolean value) {
        if (value ? watchers.add(id) : watchers.remove(id)) setDirty();
    }

    public Set<UUID> watchers() { return watchers; }

    private static final class AntiRageQuitName { static final String ID = MeliUtils.MODID; }
}

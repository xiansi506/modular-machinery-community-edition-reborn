package com.reborn.modularmachinery.compat.magic;

import com.reborn.modularmachinery.ModularMachineryReborn;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;
import static com.reborn.modularmachinery.compat.magic.ApiReflection.*;

/** Blood Magic 3 removes its live WillChunk on unload, which may precede the final disk save. */
@Mod.EventBusSubscriber(modid = ModularMachineryReborn.MOD_ID)
public final class WillChunkPersistence {
    private WillChunkPersistence() {}

    // Weak chunk identities keep worlds separate and cannot replay data on a new chunk at the same position.
    private static final WeakHashMap<ChunkAccess, CompoundTag> touched = new WeakHashMap<>();

    static void changed(ChunkAccess chunk) {
        chunk.setUnsaved(true);
        watch(chunk);
    }

    static void watch(ChunkAccess chunk) {
        synchronized (touched) { touched.put(chunk, null); }
    }

    @SubscribeEvent
    public static void loaded(ChunkEvent.Load event) {
        // A reactivated chunk must not reuse an earlier unload snapshot.
        synchronized (touched) { touched.remove(event.getChunk()); }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void unloading(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var chunk = event.getChunk();
        synchronized (touched) { if (!touched.containsKey(chunk)) return; }
        // Read the live holder here, never a balance cached when the recipe ran.
        try {
            var api = type("wayoftime.bloodmagic.demonaura.WorldDemonWillHandler");
            var dimension = call(api, null, "getDimensionResourceLocation", new Class<?>[]{Level.class}, level);
            var pos = chunk.getPos();
            var will = call(api, null, "getWillChunk", new Class<?>[]{ResourceLocation.class, int.class, int.class},
                    dimension, pos.x, pos.z);
            if (will == null) return;
            var data = new CompoundTag();
            data.putShort("base", ((Number) call(will, "getBase", new Class<?>[0])).shortValue());
            var holder = call(will, "getCurrentWill", new Class<?>[0]);
            call(holder, "writeToNBT", new Class<?>[]{CompoundTag.class, String.class}, data, "current");
            synchronized (touched) { touched.put(chunk, data); }
        } catch (RuntimeException ex) {
            com.mojang.logging.LogUtils.getLogger().warn("Cannot preserve Blood Magic will for {}", chunk.getPos(), ex);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void saving(ChunkDataEvent.Save event) {
        if (!(event.getLevel() instanceof ServerLevel)) return;
        CompoundTag fallback;
        synchronized (touched) { fallback = touched.get(event.getChunk()); }
        merge(event.getData(), fallback);
    }

    static void merge(CompoundTag target, CompoundTag fallback) {
        if (fallback != null && !target.contains("BloodMagic")) target.put("BloodMagic", fallback.copy());
    }
}

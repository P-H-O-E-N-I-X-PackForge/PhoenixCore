package net.phoenix.core.integration.solaris;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.loading.FMLPaths;
import net.phoenix.core.PhoenixCore;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Void columns that were confirmed against a loaded chunk, kept per world on disk. The map's saved data alone cannot
 * tell a real void chunk from one that was merely never sampled properly, so far-away chunks are only painted if they
 * were seen to be void at some point.
 */
@OnlyIn(Dist.CLIENT)
final class SolarisVoidMemory {

    private static final long SAVE_INTERVAL_MS = 10_000L;

    private static final Map<Long, long[]> MASKS = new HashMap<>();
    private static String world = null;
    private static boolean dirty = false;
    private static long savedAt = 0L;
    private static CompletableFuture<Void> saving = CompletableFuture.completedFuture(null);

    private SolarisVoidMemory() {}

    /** Switches to the current world's file when the world changes; returns true if it did. */
    static boolean sync(Minecraft mc) {
        String current = worldId(mc);
        long now = System.currentTimeMillis();
        if (!current.equals(world)) {
            if (dirty) save();
            world = current;
            MASKS.clear();
            dirty = false;
            load();
            return true;
        }
        if (dirty && now - savedAt > SAVE_INTERVAL_MS) save();
        return false;
    }

    static boolean[] get(long key) {
        long[] mask = MASKS.get(key);
        if (mask == null) return null;
        boolean[] open = new boolean[256];
        for (int i = 0; i < 256; i++) open[i] = (mask[i >> 6] & (1L << (i & 63))) != 0;
        return open;
    }

    static void put(long key, boolean[] open) {
        if (open == null) {
            if (MASKS.remove(key) != null) dirty = true;
            return;
        }
        long[] mask = new long[4];
        for (int i = 0; i < 256; i++) {
            if (open[i]) mask[i >> 6] |= 1L << (i & 63);
        }
        long[] old = MASKS.put(key, mask);
        if (old == null || !java.util.Arrays.equals(old, mask)) dirty = true;
    }

    private static String worldId(Minecraft mc) {
        String id = "unknown";
        if (mc.getSingleplayerServer() != null) {
            id = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize()
                    .getFileName().toString();
        } else if (mc.getCurrentServer() != null) {
            id = "server_" + mc.getCurrentServer().ip;
        }
        return id.replaceAll("[^A-Za-z0-9._ -]", "_");
    }

    private static Path file(String name) {
        return FMLPaths.GAMEDIR.get().resolve("phoenixcore").resolve("solaris_void").resolve(name + ".bin");
    }

    private static void load() {
        Path path = file(world);
        if (!Files.exists(path)) return;
        try (DataInputStream in = new DataInputStream(Files.newInputStream(path))) {
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                long key = in.readLong();
                MASKS.put(key, new long[] { in.readLong(), in.readLong(), in.readLong(), in.readLong() });
            }
        } catch (IOException e) {
            PhoenixCore.LOGGER.warn("Could not read the void map for {}", world, e);
        }
    }

    private static void save() {
        if (!saving.isDone()) return;
        dirty = false;
        savedAt = System.currentTimeMillis();
        Map<Long, long[]> snapshot = new HashMap<>(MASKS);
        Path path = file(world);
        saving = CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(path.getParent());
                Path temp = path.resolveSibling(path.getFileName() + ".tmp");
                try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(temp))) {
                    out.writeInt(snapshot.size());
                    for (Map.Entry<Long, long[]> entry : snapshot.entrySet()) {
                        out.writeLong(entry.getKey());
                        for (long part : entry.getValue()) out.writeLong(part);
                    }
                }
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                PhoenixCore.LOGGER.warn("Could not save the void map to {}", path, e);
            }
        });
    }
}

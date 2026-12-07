package net.phoenix.core.shop;

import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.GsonHelper;
import net.neoforged.fml.loading.FMLPaths;
import net.phoenix.core.PhoenixCore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The shop's entries, kept in {@code config/phoenix_core/shop.json} and shared by every world. The file is read again
 * whenever it changes on disk, so hand edits apply the next time the shop is used.
 */
public class ShopStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static ShopStore instance;

    private final MinecraftServer server;
    private final Path file = FMLPaths.CONFIGDIR.get().resolve("phoenix_core").resolve("shop.json");

    private final List<ShopEntry> entries = new ArrayList<>();
    /** Entries that failed to load (missing mod, typo). Written back untouched so they are never lost. */
    private final List<JsonElement> unreadable = new ArrayList<>();
    private FileTime loadedAt;
    /** Set while the file as a whole cannot be parsed; nothing is written over it. */
    private boolean broken;

    private ShopStore(MinecraftServer server) {
        this.server = server;
    }

    public static ShopStore get(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (instance == null || instance.server != server) instance = new ShopStore(server);
        instance.refresh();
        return instance;
    }

    public List<ShopEntry> getEntries() {
        return List.copyOf(entries);
    }

    public boolean addEntry(ShopEntry entry) {
        if (broken) return false;
        entries.add(entry);
        return write();
    }

    public boolean removeEntry(UUID id) {
        if (broken || !entries.removeIf(e -> e.id.equals(id))) return false;
        return write();
    }

    public boolean replaceEntry(UUID id, ShopEntry replacement) {
        if (broken) return false;
        int index = 0;
        while (index < entries.size() && !entries.get(index).id.equals(id)) index++;
        if (index < entries.size()) entries.set(index, replacement);
        else entries.add(replacement);
        return write();
    }

    private DynamicOps<JsonElement> ops() {
        return RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
    }

    private void refresh() {
        if (!Files.exists(file)) {
            entries.clear();
            unreadable.clear();
            broken = false;
            loadedAt = null;
            entries.addAll(LegacyShopImport.read(server));
            if (!entries.isEmpty() && write()) {
                PhoenixCore.LOGGER.info("Moved {} shop entries from world data to {}", entries.size(), file);
            }
            return;
        }
        try {
            FileTime modified = Files.getLastModifiedTime(file);
            if (modified.equals(loadedAt)) return;
            loadedAt = modified;
            read();
        } catch (IOException e) {
            PhoenixCore.LOGGER.error("Could not read {}", file, e);
            broken = true;
        }
    }

    private void read() throws IOException {
        entries.clear();
        unreadable.clear();
        broken = false;

        JsonArray list;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            list = GsonHelper.getAsJsonArray(root, "entries");
        } catch (RuntimeException e) {
            PhoenixCore.LOGGER.error("{} is not valid; the shop stays empty and read-only until it is fixed", file, e);
            broken = true;
            return;
        }

        boolean assignedIds = false;
        for (JsonElement element : list) {
            try {
                JsonObject json = GsonHelper.convertToJsonObject(element, "entry");
                entries.add(ShopEntry.load(json, ops()));
                assignedIds |= GsonHelper.getAsString(json, "id", "").isBlank();
            } catch (RuntimeException e) {
                PhoenixCore.LOGGER.error("Skipping unreadable shop entry in {}: {}", file, element, e);
                unreadable.add(element);
            }
        }
        // hand written entries get their id saved, otherwise it would differ on every load
        if (assignedIds) write();
    }

    private boolean write() {
        try {
            JsonArray list = new JsonArray();
            for (ShopEntry entry : entries) list.add(entry.save(ops()));
            unreadable.forEach(list::add);
            JsonObject root = new JsonObject();
            root.add("entries", list);

            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling("shop.json.tmp");
            Files.writeString(temp, GSON.toJson(root), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            loadedAt = Files.getLastModifiedTime(file);
            return true;
        } catch (IOException | RuntimeException e) {
            PhoenixCore.LOGGER.error("Could not save {}", file, e);
            // drop the unsaved change by reloading next time
            loadedAt = null;
            return false;
        }
    }
}

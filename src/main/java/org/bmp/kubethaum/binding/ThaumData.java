package org.bmp.kubethaum.binding;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegistryManager;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.bmp.kubethaum.research.ResearchJson;

/** Resolve map paths from NeoForge, keeping unrelated entries generated in the same pack. */
public final class ThaumData {
    private static final Set<String> REGISTRIES = Set.of("aspect", "research_category", "research_entry", "scan",
        "blueprint", "pech_trade", "spell_part", "spell_affinity", "labyrinth_encounter", "labyrinth_room",
        "labyrinth", "obelisk_site", "instability_outcome");

    private ThaumData() {}

    // For entries with forward references. RegistryDataLoader decodes them with full registry context.
    public static void registry(KubeDataGenerator data, String registry, String key, JsonObject value) {
        if (!REGISTRIES.contains(registry)) throw new IllegalArgumentException("Unknown Thaumaturge registry " + registry);
        var id = ResourceLocation.parse(ResearchJson.id(key));
        if (value == null || value.size() == 0) throw new IllegalArgumentException("Empty " + registry + " entry " + key);
        data.json(id.withPath("thaumaturge/" + registry + "/" + id.getPath() + ".json"), value.deepCopy());
    }

    public static void add(KubeDataGenerator data, String map, String key, JsonElement value) {
        edit(data, map, key, required(value), false);
    }

    public static void replace(KubeDataGenerator data, String map, String key, JsonElement value) {
        edit(data, map, key, required(value), true);
    }

    public static void remove(KubeDataGenerator data, String map, String key) {
        edit(data, map, key, null, false);
    }

    private static JsonElement required(JsonElement value) {
        if (value == null || value.isJsonNull()) throw new IllegalArgumentException("Missing data map value");
        return value;
    }

    private static DataMapType<?, ?> lookup(String map) {
        var name = ResourceLocation.fromNamespaceAndPath("thaumaturge", map);
        for (var types : RegistryManager.getDataMaps().values()) {
            var type = types.get(name);
            if (type != null) return type;
        }
        throw new IllegalArgumentException("Unknown Thaumaturge data map " + map);
    }

    private static void edit(KubeDataGenerator data, String map, String key, JsonElement value, boolean replace) {
        var type = lookup(map);
        var registry = type.registryKey().location();
        boolean tag = key != null && key.startsWith("#");
        var target = ResourceLocation.parse(ResearchJson.id(tag ? key.substring(1) : key));
        if (!tag) {
            var builtin = BuiltInRegistries.REGISTRY.get(registry);
            if (builtin != null && !builtin.containsKey(target)) throw new IllegalArgumentException("Unknown " + registry + " key " + key);
        }
        if (value != null) {
            try {
                validate(type, value);
            } catch (RuntimeException error) {
                throw new IllegalArgumentException("Invalid " + map + " for " + key + ": " + error.getMessage(), error);
            }
        }
        var dir = registry.getNamespace().equals("minecraft") ? registry.getPath() : registry.getNamespace() + "/" + registry.getPath();
        var path = type.id().withPath("data_maps/" + dir + "/" + map + ".json");
        var previous = data.getGenerated(path);
        var file = previous == null ? new JsonObject()
            : JsonParser.parseString(new String(previous.data().get(), StandardCharsets.UTF_8)).getAsJsonObject();
        if (!file.has("values")) file.add("values", new JsonObject());
        var values = file.getAsJsonObject("values");
        var removals = ResearchJson.array(file, "remove");
        for (int i = removals.size() - 1; i >= 0; i--) {
            var removal = removals.get(i);
            if (key.equals((removal.isJsonObject() ? removal.getAsJsonObject().get("key") : removal).getAsString())) removals.remove(i);
        }
        if (value == null) {
            values.remove(key);
            removals.add(key);
        } else if (replace) {
            var wrapper = new JsonObject();
            wrapper.addProperty("replace", true);
            wrapper.add("value", value.deepCopy());
            values.add(key, wrapper);
        } else {
            values.add(key, value.deepCopy());
        }
        data.json(path, file);
    }

    private static void validate(DataMapType<?, ?> type, JsonElement value) {
        // Holder lookups are unavailable during early generation. NeoForge resolves these at load.
        switch (type.id().getPath()) {
            case "base_aspects", "entity_aspects" -> {
                for (var part : value.getAsJsonArray()) {
                    var entry = part.getAsJsonObject();
                    ResearchJson.id(entry.get("aspect").getAsString());
                    if (entry.has("amount")) {
                        ResearchJson.positive(entry.get("amount").getAsBigDecimal().intValueExact(), "amount");
                    }
                }
            }
            case "trim_material" -> ResearchJson.id(value.getAsString());
            case "infernal_bonus" -> {
                var bonuses = value.getAsJsonArray();
                if (bonuses.isEmpty() || bonuses.size() > 64) throw new IllegalArgumentException("Expected 1 to 64 bonuses");
                for (var element : bonuses) {
                    var bonus = element.getAsJsonObject();
                    var items = bonus.get("items");
                    if (items == null) throw new IllegalArgumentException("Missing items");
                    if (items.isJsonArray()) {
                        for (var item : items.getAsJsonArray()) ResearchJson.id(item.getAsString());
                    } else {
                        var id = items.getAsString();
                        ResearchJson.id(id.startsWith("#") ? id.substring(1) : id);
                    }
                    if (bonus.has("chance")) {
                        double chance = bonus.get("chance").getAsDouble();
                        if (!(chance >= 0 && chance <= 1)) throw new IllegalArgumentException("Expected chance in [0, 1]");
                    }
                    if (bonus.has("count") && bonus.get("count").isJsonPrimitive()) {
                        int count = bonus.get("count").getAsBigDecimal().intValueExact();
                        if (count < 1 || count > 64) throw new IllegalArgumentException("Expected count in [1, 64]");
                    }
                }
            }
            case "tainted_profile" -> value.getAsJsonObject();
            default -> type.codec().parse(JsonOps.INSTANCE, value).getOrThrow();
        }
    }
}

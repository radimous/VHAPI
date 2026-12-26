package xyz.iwolfking.vhapi.api.loaders.gear.catalogue;

import xyz.iwolfking.vhapi.api.events.VaultConfigEvent;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import iskallia.vault.VaultMod;
import iskallia.vault.config.gear.GearSlotTableConfig;
import iskallia.vault.init.ModConfigs;
import net.minecraft.resources.ResourceLocation;
import xyz.iwolfking.vhapi.VHAPI;
import xyz.iwolfking.vhapi.api.loaders.lib.core.VaultConfigProcessor;
import xyz.iwolfking.vhapi.mixin.accessors.GearCatalogueConfigAccessor;
import xyz.iwolfking.vhapi.mixin.accessors.GearSlotTableConfigAccessor;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class GearSlotLoader extends VaultConfigProcessor<GearSlotTableConfig> {
    private static final String PASSTHROUGH = "passthrough";

    public GearSlotLoader() {
        super(new GearSlotTableConfig(), "gear/gear_slots");
    }

    @Override
    public void afterConfigsLoad(VaultConfigEvent.End event) {
        var affixes = ((GearCatalogueConfigAccessor) ModConfigs.GEAR_CATALOGUE).getAffixes();
        var slots = ((GearSlotTableConfigAccessor) ModConfigs.GEAR_SLOT_TABLE).getSlots();
        sorted(CUSTOM_CONFIGS).forEach(file -> mergeFile(file.getKey(), file.getValue(), affixes, slots));
        super.afterConfigsLoad(event);
    }

    private static <T> List<Map.Entry<ResourceLocation, T>> sorted(Map<ResourceLocation, T> files) {
        return files.entrySet().stream()
                .sorted(Comparator.<Map.Entry<ResourceLocation, T>>comparingInt(file -> order(file.getKey()))
                        .thenComparing(file -> file.getKey().toString()))
                .toList();
    }

    private static int order(ResourceLocation file) {
        String path = file.getPath();
        if (path.contains("overwrite")) return 0;
        if (path.contains("replace")) return 1;
        if (path.contains("remove")) return 3;
        return 2;
    }

    private static void mergeFile(ResourceLocation file, GearSlotTableConfig fragment,
                                  Map<String, JsonObject> affixes, Map<String, JsonObject> slots) {
        ((GearSlotTableConfigAccessor) fragment).getSlots().forEach((slot, sections) -> {
            JsonObject table = slots.get(slot);
            if (table == null) {
                report(file, "slot '" + slot + "' is not in gear_slots");
                return;
            }

            if (order(file) == 0) {
                table = new JsonObject();
                slots.put(slot, table);
            }

            for (Map.Entry<String, JsonElement> section : sections.entrySet()) {
                if (section.getKey().equals(PASSTHROUGH)) {
                    report(file, "passthrough is not supported, use gear_modifiers for those groups");
                    continue;
                }

                if (order(file) == 1 || !table.has(section.getKey())) {
                    table.add(section.getKey(), new JsonArray());
                }
                JsonArray lines = table.getAsJsonArray(section.getKey());

                for (JsonElement element : section.getValue().getAsJsonArray()) {
                    JsonObject line = element.getAsJsonObject();
                    int existing = indexOf(lines, identifier(line));

                    if (order(file) == 3) {
                        if (existing >= 0) lines.remove(existing);
                    } else if (!line.has("raw") && !affixes.containsKey(line.get("affix").getAsString())) {
                        report(file, "affix '" + line.get("affix").getAsString() + "' is not defined");
                    } else if (existing >= 0) {
                        lines.set(existing, line.deepCopy());
                    } else {
                        lines.add(line.deepCopy());
                    }
                }
            }
        });
    }

    private static int indexOf(JsonArray lines, String identifier) {
        for (int i = 0; i < lines.size(); i++) {
            if (identifier(lines.get(i).getAsJsonObject()).equals(identifier)) {
                return i;
            }
        }
        return -1;
    }

    private static String identifier(JsonObject line) {
        if (line.has("raw")) {
            return line.getAsJsonObject("raw").get("identifier").getAsString();
        }
        return line.has("identifier") ? line.get("identifier").getAsString() : VaultMod.id(line.get("affix").getAsString()).toString();
    }

    private static void report(ResourceLocation file, String problem) {
        VHAPI.LOGGER.error("Gear slot file {}: {}", file, problem);
        ModConfigs.INVALID_CONFIGS.add("[VHAPI] " + file + ": " + problem);
    }
}

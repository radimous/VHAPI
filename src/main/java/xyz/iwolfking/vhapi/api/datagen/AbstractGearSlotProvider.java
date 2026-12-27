package xyz.iwolfking.vhapi.api.datagen;

import xyz.iwolfking.vhapi.mixin.accessors.GearSlotTableConfigAccessor;
import iskallia.vault.config.gear.GearSlotTableConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import iskallia.vault.config.gear.VaultGearTierConfig;
import net.minecraft.data.DataGenerator;
import xyz.iwolfking.vhapi.api.datagen.lib.VaultConfigBuilder;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lines for gear_slots. A line with an existing identifier replaces that line, others are added.
 * The file name changes this: "overwrite" replaces the slot, "replace" the section, "remove" removes the listed lines.
 * Slots missing from gear_slots are created.
 */
public abstract class AbstractGearSlotProvider extends AbstractVaultConfigDataProvider<AbstractGearSlotProvider.Builder> {

    protected AbstractGearSlotProvider(DataGenerator generator, String modid) {
        super(generator, modid, "gear/gear_slots", Builder::new);
    }

    @Override
    public String getName() {
        return modid + " Gear Slot Provider";
    }

    public static class Builder extends VaultConfigBuilder<GearSlotTableConfig> implements MergableBuilder<GearSlotTableConfig> {
        private final Map<String, JsonObject> slots = new LinkedHashMap<>();

        public Builder() {
            super(GearSlotTableConfig::new);
        }

        public SlotBuilder slot(String slot) {
            return new SlotBuilder(slots, slot);
        }

        private static JsonArray section(Map<String, JsonObject> slots, String slot, String section) {
            JsonObject table = slots.computeIfAbsent(slot, key -> new JsonObject());
            if (!table.has(section)) {
                table.add(section, new JsonArray());
            }
            return table.getAsJsonArray(section);
        }

        @Override
        protected void configureConfig(GearSlotTableConfig config) {
            ((GearSlotTableConfigAccessor) config).getSlots().putAll(slots);
        }

        @Override
        public void mergeInto(GearSlotTableConfig existing, GearSlotTableConfig added) {
            ((GearSlotTableConfigAccessor) added).getSlots().forEach((slot, table) -> table.entrySet().forEach(section ->
                    section(((GearSlotTableConfigAccessor) existing).getSlots(), slot, section.getKey()).addAll(section.getValue().getAsJsonArray())));
        }
    }

    /** Pick a section first, the lines that follow are added to it. */
    public static class SlotBuilder {
        private final Map<String, JsonObject> slots;
        private final String slot;
        private VaultGearTierConfig.ModifierAffixTagGroup section;

        private SlotBuilder(Map<String, JsonObject> slots, String slot) {
            this.slots = slots;
            this.slot = slot;
        }

        public SlotBuilder baseAttributes() {
            return section(VaultGearTierConfig.ModifierAffixTagGroup.BASE_ATTRIBUTES);
        }

        public SlotBuilder implicit() {
            return section(VaultGearTierConfig.ModifierAffixTagGroup.IMPLICIT);
        }

        public SlotBuilder prefix() {
            return section(VaultGearTierConfig.ModifierAffixTagGroup.PREFIX);
        }

        public SlotBuilder suffix() {
            return section(VaultGearTierConfig.ModifierAffixTagGroup.SUFFIX);
        }

        public SlotBuilder section(VaultGearTierConfig.ModifierAffixTagGroup section) {
            this.section = section;
            return this;
        }

        /** A tier group written out in full, for what an affix cannot express. */
        public SlotBuilder raw(String tierGroup) {
            JsonObject line = new JsonObject();
            line.add("raw", JsonParser.parseString(tierGroup));
            return add(line);
        }

        public SlotBuilder line(String affix, String group) {
            return line(affix, group, line -> {});
        }

        public SlotBuilder line(String affix, String group, int weight) {
            return line(affix, group, line -> line.weight(weight));
        }

        public SlotBuilder line(String affix, String group, Consumer<LineBuilder> consumer) {
            JsonObject line = new JsonObject();
            line.addProperty("affix", affix);
            line.addProperty("group", group);
            consumer.accept(new LineBuilder(line));
            return add(line);
        }

        private SlotBuilder add(JsonObject line) {
            if (section == null) {
                throw new IllegalStateException("No section picked for the lines of " + slot);
            }
            Builder.section(slots, slot, section.name()).add(line);
            return this;
        }
    }

    public static class LineBuilder {
        private final JsonObject json;

        private LineBuilder(JsonObject json) {
            this.json = json;
        }

        public LineBuilder identifier(String identifier) {
            json.addProperty("identifier", identifier);
            return this;
        }

        /** Weight of the tiers within the roll group. */
        public LineBuilder weight(int weight) {
            json.addProperty("weight", weight);
            return this;
        }

        public LineBuilder rollGroup(String rollGroup) {
            json.addProperty("rollGroup", rollGroup);
            return this;
        }

        /** How often the roll group is picked, 100 by default. */
        public LineBuilder rollWeight(int rollWeight) {
            json.addProperty("rollWeight", rollWeight);
            return this;
        }

        /** Uses another slot's perSlot numbers. */
        public LineBuilder curveSlot(String curveSlot) {
            json.addProperty("curveSlot", curveSlot);
            return this;
        }

        public LineBuilder tags(String... tags) {
            JsonArray array = new JsonArray();
            for (String tag : tags) {
                array.add(tag);
            }
            json.add("tags", array);
            return this;
        }

        public LineBuilder value(Consumer<JsonObject> consumer) {
            JsonObject value = new JsonObject();
            consumer.accept(value);
            json.add("value", value);
            return this;
        }
    }
}

package xyz.iwolfking.vhapi.api.datagen;

import xyz.iwolfking.vhapi.mixin.accessors.GearSlotTableConfigAccessor;
import iskallia.vault.config.gear.GearSlotTableConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import iskallia.vault.gear.attribute.VaultGearAttribute;
import iskallia.vault.gear.attribute.custom.effect.EffectCloudAttribute;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import xyz.iwolfking.vhapi.api.data.core.ConfigData;
import iskallia.vault.config.gear.VaultGearTierConfig;
import net.minecraft.data.DataGenerator;
import xyz.iwolfking.vhapi.api.datagen.lib.VaultConfigBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

        /** An effect cloud, written out as a raw line. */
        public SlotBuilder cloud(VaultGearAttribute<?> attribute, ResourceLocation identifier, String group, Consumer<CloudBuilder> consumer) {
            CloudBuilder cloud = new CloudBuilder();
            consumer.accept(cloud);
            JsonObject line = new JsonObject();
            line.add("raw", cloud.build(attribute, identifier, group));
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

    /** Values set on the cloud apply to all of its tiers, unless a tier sets its own. */
    public abstract static class CloudSettings<T extends CloudSettings<T>> {
        protected Integer weight;
        protected Integer color;
        protected Integer duration;
        protected Float radius;
        protected Float triggerChance;
        protected Boolean affectsOwner;
        protected ResourceLocation potion;
        protected EffectCloudAttribute.CloudEffectConfig effect;

        protected abstract T self();

        /** Weight of the tier. */
        public T weight(int weight) {
            this.weight = weight;
            return self();
        }

        public T color(int color) {
            this.color = color;
            return self();
        }

        public T duration(int duration) {
            this.duration = duration;
            return self();
        }

        public T radius(float radius) {
            this.radius = radius;
            return self();
        }

        public T triggerChance(float triggerChance) {
            this.triggerChance = triggerChance;
            return self();
        }

        /** False by default. */
        public T affectsOwner(boolean affectsOwner) {
            this.affectsOwner = affectsOwner;
            return self();
        }

        /** Empty by default. */
        public T potion(ResourceLocation potion) {
            this.potion = potion;
            return self();
        }

        /** The effect the cloud applies, with its duration and amplifier. */
        public T effect(MobEffect effect, int duration, int amplifier) {
            this.effect = new EffectCloudAttribute.CloudEffectConfig(effect.getRegistryName(), duration, amplifier);
            return self();
        }
    }

    public static class CloudBuilder extends CloudSettings<CloudBuilder> {
        private static final int GREATER_LEVEL = 101;
        private static final int LEGENDARY_LEVEL = 102;

        private final List<Tier> tiers = new ArrayList<>();
        private String[] tags = new String[0];

        private record Tier(int minLevel, String name, Consumer<CloudTier> overrides) {}

        @Override
        protected CloudBuilder self() {
            return this;
        }

        public CloudBuilder tags(String... tags) {
            this.tags = tags;
            return this;
        }

        public CloudBuilder tier(int minLevel, String name) {
            return tier(minLevel, name, tier -> {});
        }

        public CloudBuilder tier(int minLevel, String name, Consumer<CloudTier> overrides) {
            tiers.add(new Tier(minLevel, name, overrides));
            return this;
        }

        public CloudBuilder greater(String name, Consumer<CloudTier> overrides) {
            return tier(GREATER_LEVEL, name, overrides);
        }

        public CloudBuilder legendary(String name, Consumer<CloudTier> overrides) {
            return tier(LEGENDARY_LEVEL, name, overrides);
        }

        private JsonObject build(VaultGearAttribute<?> attribute, ResourceLocation identifier, String group) {
            JsonObject json = new JsonObject();
            json.addProperty("attribute", attribute.getRegistryName().toString());
            json.addProperty("group", group);
            json.addProperty("identifier", identifier.toString());
            JsonArray tagArray = new JsonArray();
            for (String tag : tags) {
                tagArray.add(tag);
            }
            json.add("tags", tagArray);

            JsonArray tierArray = new JsonArray();
            for (Tier tier : tiers) {
                CloudTier overrides = new CloudTier();
                tier.overrides().accept(overrides);
                tierArray.add(buildTier(tier, overrides, identifier));
            }
            json.add("tiers", tierArray);
            return json;
        }

        private JsonObject buildTier(Tier tier, CloudTier overrides, ResourceLocation identifier) {
            String where = identifier + " " + tier.name();
            EffectCloudAttribute.CloudConfig config = new EffectCloudAttribute.CloudConfig(
                tier.name(),
                Objects.requireNonNullElse(pick(overrides.potion, potion), ResourceLocation.withDefaultNamespace("empty")),
                require(overrides.duration, duration, "duration", where),
                require(overrides.radius, radius, "radius", where),
                require(overrides.color, color, "color", where),
                Objects.requireNonNullElse(pick(overrides.affectsOwner, affectsOwner), false),
                require(overrides.triggerChance, triggerChance, "triggerChance", where));
            EffectCloudAttribute.CloudEffectConfig applied = pick(overrides.effect, effect);
            if (applied != null) {
                config.setAdditionalEffect(applied);
            }

            JsonObject json = new JsonObject();
            json.addProperty("minLevel", tier.minLevel());
            json.addProperty("maxLevel", -1);
            json.addProperty("weight", require(overrides.weight, weight, "weight", where));
            json.add("value", ConfigData.CONFIG_LOADER_GSON.toJsonTree(config));
            return json;
        }

        private static <V> V pick(V own, V shared) {
            return own != null ? own : shared;
        }

        private static <V> V require(V own, V shared, String field, String where) {
            return Objects.requireNonNull(pick(own, shared), () -> "No " + field + " for " + where);
        }
    }

    public static class CloudTier extends CloudSettings<CloudTier> {
        @Override
        protected CloudTier self() {
            return this;
        }
    }
}

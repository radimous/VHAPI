package xyz.iwolfking.vhapi.api.datagen;

import xyz.iwolfking.vhapi.mixin.accessors.GearCatalogueConfigAccessor;
import iskallia.vault.config.gear.GearCatalogueConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import iskallia.vault.gear.attribute.VaultGearAttribute;
import net.minecraft.data.DataGenerator;
import net.minecraft.resources.ResourceLocation;
import xyz.iwolfking.vhapi.api.datagen.lib.VaultConfigBuilder;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Affixes for gear_catalogue. An affix with an existing id replaces that definition. */
public abstract class AbstractGearAffixProvider extends AbstractVaultConfigDataProvider<AbstractGearAffixProvider.Builder> {

    protected AbstractGearAffixProvider(DataGenerator generator, String modid) {
        super(generator, modid, "gear/affixes", Builder::new);
    }

    @Override
    public String getName() {
        return modid + " Gear Affix Provider";
    }

    public static class Builder extends VaultConfigBuilder<GearCatalogueConfig> implements MergableBuilder<GearCatalogueConfig> {
        private final Map<String, JsonObject> affixes = new LinkedHashMap<>();

        public Builder() {
            super(GearCatalogueConfig::new);
        }

        public Builder affix(String id, VaultGearAttribute<?> attribute, Consumer<AffixBuilder> consumer) {
            return affix(id, attribute.getRegistryName(), consumer);
        }

        public Builder affix(String id, ResourceLocation attribute, Consumer<AffixBuilder> consumer) {
            AffixBuilder builder = new AffixBuilder(attribute);
            consumer.accept(builder);
            builder.addSteps();
            affixes.put(id, builder.json);
            return this;
        }

        @Override
        protected void configureConfig(GearCatalogueConfig config) {
            ((GearCatalogueConfigAccessor) config).getAffixes().putAll(affixes);
        }

        @Override
        public void mergeInto(GearCatalogueConfig existing, GearCatalogueConfig added) {
            ((GearCatalogueConfigAccessor) existing).getAffixes().putAll(((GearCatalogueConfigAccessor) added).getAffixes());
        }
    }

    public static class AffixBuilder {
        private final JsonObject json = new JsonObject();

        private AffixBuilder(ResourceLocation attribute) {
            json.addProperty("attribute", attribute.toString());
            json.add("value", new JsonObject());
        }

        /** The fixed part of the value. Fields filled by curve or range, and their step, can be left out. */
        public AffixBuilder value(Consumer<JsonObject> consumer) {
            consumer.accept(json.getAsJsonObject("value"));
            return this;
        }

        public AffixBuilder tags(String... tags) {
            JsonArray array = new JsonArray();
            for (String tag : tags) {
                array.add(tag);
            }
            json.add("tags", array);
            return this;
        }

        /** A number that grows with vault level. The consumer has to set the step. */
        public AffixBuilder curve(double at0, double at100, double shape, Consumer<NumberBuilder> consumer) {
            NumberBuilder number = number("curve");
            number.json.addProperty("at0", at0);
            number.json.addProperty("at100", at100);
            number.json.addProperty("shape", shape);
            consumer.accept(number);
            return this;
        }

        /** A number that does not depend on vault level. The consumer has to set the step. */
        public AffixBuilder range(double min, double max, Consumer<NumberBuilder> consumer) {
            NumberBuilder number = number("static");
            number.json.addProperty("min", min);
            number.json.addProperty("max", max);
            consumer.accept(number);
            return this;
        }

        /** Whole values, such as ability levels, that unlock in bands. */
        public AffixBuilder steps(String key, int greaterBonus, int legendaryBonus, Consumer<StepsBuilder> consumer) {
            JsonObject steps = new JsonObject();
            steps.addProperty("key", key);
            steps.addProperty("greaterBonus", greaterBonus);
            steps.addProperty("legendaryBonus", legendaryBonus);
            steps.add("bands", new JsonArray());
            consumer.accept(new StepsBuilder(steps.getAsJsonArray("bands")));
            json.add("steps", steps);
            return this;
        }

        private void addSteps() {
            if (!json.has("numbers")) {
                return;
            }
            for (var element : json.getAsJsonArray("numbers")) {
                JsonObject number = element.getAsJsonObject();
                if (!number.has("step")) {
                    throw new IllegalStateException("Gear affix of " + json.get("attribute").getAsString() + " has a number without a step");
                }
                JsonObject node = json.getAsJsonObject("value");
                if (number.has("container")) {
                    String container = number.get("container").getAsString();
                    if (!node.has(container)) {
                        node.add(container, new JsonObject());
                    }
                    node = node.getAsJsonObject(container);
                }
                node.add("step", number.get("step"));
            }
        }

        private NumberBuilder number(String kind) {
            JsonObject number = new JsonObject();
            number.addProperty("kind", kind);
            number.addProperty("low", "min");
            number.addProperty("high", "max");
            if (!json.has("numbers")) {
                json.add("numbers", new JsonArray());
            }
            json.getAsJsonArray("numbers").add(number);
            return new NumberBuilder(number);
        }
    }

    public static class NumberBuilder {
        private final JsonObject json;

        private NumberBuilder(JsonObject json) {
            this.json = json;
        }

        /** The increment the rolled value is rounded to. */
        public NumberBuilder step(double step) {
            json.addProperty("step", step);
            return this;
        }

        /** The value field that receives the lower end of the roll, "min" by default. */
        public NumberBuilder minField(String field) {
            json.addProperty("low", field);
            return this;
        }

        /** The value field that receives the upper end of the roll, "max" by default. */
        public NumberBuilder maxField(String field) {
            json.addProperty("high", field);
            return this;
        }

        /** For numbers nested in an object inside the value. */
        public NumberBuilder container(String container) {
            json.addProperty("container", container);
            return this;
        }

        public NumberBuilder greater(double multiplier) {
            json.addProperty("greater", multiplier);
            return this;
        }

        public NumberBuilder legendary(double multiplier) {
            json.addProperty("legendary", multiplier);
            return this;
        }

        public NumberBuilder cap(double cap) {
            json.addProperty("cap", cap);
            return this;
        }

        public NumberBuilder spread(double spread) {
            json.addProperty("spread", spread);
            return this;
        }

        public NumberBuilder perSlotCurve(String slot, double at0, double at100, double shape) {
            JsonObject values = new JsonObject();
            values.addProperty("at0", at0);
            values.addProperty("at100", at100);
            values.addProperty("shape", shape);
            return perSlot(slot, values);
        }

        public NumberBuilder perSlotRange(String slot, double min, double max) {
            JsonObject values = new JsonObject();
            values.addProperty("min", min);
            values.addProperty("max", max);
            return perSlot(slot, values);
        }

        private NumberBuilder perSlot(String slot, JsonObject values) {
            if (!json.has("perSlot")) {
                json.add("perSlot", new JsonObject());
            }
            json.getAsJsonObject("perSlot").add(slot, values);
            return this;
        }
    }

    public static class StepsBuilder {
        private final JsonArray bands;

        private StepsBuilder(JsonArray bands) {
            this.bands = bands;
        }

        public StepsBuilder band(int fromLevel, int min, int max) {
            JsonObject band = new JsonObject();
            band.addProperty("fromLevel", fromLevel);
            band.addProperty("min", min);
            band.addProperty("max", max);
            bands.add(band);
            return this;
        }
    }
}

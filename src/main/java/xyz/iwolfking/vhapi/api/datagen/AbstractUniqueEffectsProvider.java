package xyz.iwolfking.vhapi.api.datagen;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import iskallia.vault.config.gear.UniqueEffectsConfig;
import net.minecraft.data.DataGenerator;
import net.minecraft.resources.ResourceLocation;
import xyz.iwolfking.vhapi.api.datagen.lib.VaultConfigBuilder;
import xyz.iwolfking.vhapi.mixin.accessors.UniqueEffectsConfigAccessor;

import java.util.LinkedHashMap;
import java.util.Map;

/** Names and descriptions of unique effects. An effect with an existing identifier replaces that entry. */
public abstract class AbstractUniqueEffectsProvider extends AbstractVaultConfigDataProvider<AbstractUniqueEffectsProvider.Builder> {

    protected AbstractUniqueEffectsProvider(DataGenerator generator, String modid) {
        super(generator, modid, "gear/unique_effects", Builder::new);
    }

    @Override
    public String getName() {
        return modid + " Unique Effects Provider";
    }

    public static class Builder extends VaultConfigBuilder<UniqueEffectsConfig> implements MergableBuilder<UniqueEffectsConfig> {
        private final Map<ResourceLocation, UniqueEffectsConfig.Entry> effects = new LinkedHashMap<>();

        public Builder() {
            super(UniqueEffectsConfig::new);
        }

        /** The identifier is the modifier identifier of the gear line, not of the attribute. */
        public Builder effect(ResourceLocation identifier, String name, String description) {
            JsonObject entry = new JsonObject();
            entry.addProperty("name", name);
            entry.addProperty("description", description);
            effects.put(identifier, new Gson().fromJson(entry, UniqueEffectsConfig.Entry.class));
            return this;
        }

        @Override
        protected void configureConfig(UniqueEffectsConfig config) {
            ((UniqueEffectsConfigAccessor) config).getEffects().putAll(effects);
        }

        @Override
        public void mergeInto(UniqueEffectsConfig existing, UniqueEffectsConfig added) {
            ((UniqueEffectsConfigAccessor) existing).getEffects().putAll(((UniqueEffectsConfigAccessor) added).getEffects());
        }
    }
}

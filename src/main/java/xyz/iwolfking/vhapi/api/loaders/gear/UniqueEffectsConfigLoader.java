package xyz.iwolfking.vhapi.api.loaders.gear;

import iskallia.vault.config.gear.UniqueEffectsConfig;
import iskallia.vault.init.ModConfigs;
import xyz.iwolfking.vhapi.api.events.VaultConfigEvent;
import xyz.iwolfking.vhapi.api.loaders.lib.core.VaultConfigProcessor;
import xyz.iwolfking.vhapi.mixin.accessors.UniqueEffectsConfigAccessor;

import java.util.Comparator;
import java.util.Map;

public class UniqueEffectsConfigLoader extends VaultConfigProcessor<UniqueEffectsConfig> {
    public UniqueEffectsConfigLoader() {
        super(new UniqueEffectsConfig(), "gear/unique_effects");
    }

    @Override
    public void afterConfigsLoad(VaultConfigEvent.End event) {
        var effects = ((UniqueEffectsConfigAccessor) ModConfigs.UNIQUE_EFFECTS).getEffects();
        CUSTOM_CONFIGS.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Object::toString)))
                .forEach(file -> effects.putAll(((UniqueEffectsConfigAccessor) file.getValue()).getEffects()));
        super.afterConfigsLoad(event);
    }
}

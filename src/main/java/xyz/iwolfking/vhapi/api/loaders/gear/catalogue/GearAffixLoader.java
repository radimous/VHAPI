package xyz.iwolfking.vhapi.api.loaders.gear.catalogue;

import iskallia.vault.init.ModConfigs;
import xyz.iwolfking.vhapi.api.events.VaultConfigEvent;
import iskallia.vault.config.gear.GearCatalogueConfig;
import xyz.iwolfking.vhapi.api.loaders.lib.core.VaultConfigProcessor;
import xyz.iwolfking.vhapi.mixin.accessors.GearCatalogueConfigAccessor;

import java.util.Comparator;
import java.util.Map;

public class GearAffixLoader extends VaultConfigProcessor<GearCatalogueConfig> {
    public GearAffixLoader() {
        super(new GearCatalogueConfig(), "gear/affixes");
    }

    @Override
    public void afterConfigsLoad(VaultConfigEvent.End event) {
        var affixes = ((GearCatalogueConfigAccessor) ModConfigs.GEAR_CATALOGUE).getAffixes();
        CUSTOM_CONFIGS.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(Object::toString)))
                .forEach(file -> ((GearCatalogueConfigAccessor) file.getValue()).getAffixes()
                        .forEach((id, affix) -> affixes.put(id, affix.deepCopy())));
        super.afterConfigsLoad(event);
    }
}

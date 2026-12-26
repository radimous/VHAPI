package xyz.iwolfking.vhapi.mixin.accessors;

import com.google.gson.JsonObject;
import iskallia.vault.config.gear.GearCatalogueConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = GearCatalogueConfig.class, remap = false)
public interface GearCatalogueConfigAccessor {
    @Accessor("affixes")
    Map<String, JsonObject> getAffixes();
}

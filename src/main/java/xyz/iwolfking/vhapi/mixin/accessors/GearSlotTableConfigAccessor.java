package xyz.iwolfking.vhapi.mixin.accessors;

import com.google.gson.JsonObject;
import iskallia.vault.config.gear.GearSlotTableConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = GearSlotTableConfig.class, remap = false)
public interface GearSlotTableConfigAccessor {
    @Accessor("slots")
    Map<String, JsonObject> getSlots();
}

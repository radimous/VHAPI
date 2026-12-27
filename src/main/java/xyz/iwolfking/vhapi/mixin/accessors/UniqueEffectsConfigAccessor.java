package xyz.iwolfking.vhapi.mixin.accessors;

import iskallia.vault.config.gear.UniqueEffectsConfig;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(value = UniqueEffectsConfig.class, remap = false)
public interface UniqueEffectsConfigAccessor {
    @Accessor("effects")
    Map<ResourceLocation, UniqueEffectsConfig.Entry> getEffects();
}

package xyz.iwolfking.vhapi.mixin.patches;

import com.google.gson.Gson;
import iskallia.vault.config.gear.VaultGearTierConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xyz.iwolfking.vhapi.api.data.core.ConfigData;

@Mixin(value = VaultGearTierConfig.class, remap = false)
public class MixinGearSlotSections {

    // VH's Gson reads added affix tag groups as null, which breaks gear_slots sections using them
    @Redirect(method = "fromCatalogue", at = @At(value = "INVOKE", target = "Liskallia/vault/config/gear/VaultGearTierConfig;getGson()Lcom/google/gson/Gson;"))
    private static Gson vhapi$readAddedSections(VaultGearTierConfig config) {
        return ConfigData.CONFIG_LOADER_GSON;
    }
}

package xyz.iwolfking.vhapi.mixin.registry.gear;

import com.google.gson.JsonObject;
import iskallia.vault.config.gear.GearCatalogueConfig;
import iskallia.vault.config.gear.GearSlotTableConfig;
import iskallia.vault.config.gear.VaultGearTierConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xyz.iwolfking.vhapi.api.loaders.Processors;
import xyz.iwolfking.vhapi.api.loaders.gear.CustomVaultGearLoader;
import xyz.iwolfking.vhapi.api.registry.VaultGearRegistry;
import xyz.iwolfking.vhapi.api.registry.gear.CustomVaultGearRegistryEntry;
import xyz.iwolfking.vhapi.api.util.ResourceLocUtils;

import java.util.Map;
import java.util.Optional;

@Mixin(value = VaultGearTierConfig.class, remap = false)
public abstract class MixinVaultGearToolTier {

    @Shadow
    private static VaultGearTierConfig fromCatalogue(ResourceLocation key, JsonObject modifierGroup) {
        throw new UnsupportedOperationException("Implemented via mixin");
    }

    @Inject(method = "getConfig(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private static void getCustomConfig(ResourceLocation key, CallbackInfoReturnable<Optional<VaultGearTierConfig>> cir) {
        CustomVaultGearLoader loader = Processors.VaultGearConfigProcessors.CUSTOM_VAULT_GEAR_LOADER;
            if(loader.CUSTOM_CONFIGS.containsKey(ResourceLocUtils.swapNamespace(key, "vhapi"))) {
                VaultGearTierConfig tierConfig = loader.CUSTOM_CONFIGS.get(ResourceLocUtils.swapNamespace(key, "vhapi"));
                cir.setReturnValue(Optional.ofNullable(tierConfig));
            }

    }


    @Inject(method = "registerConfigs", at = @At("TAIL"), cancellable = true)
    private static void registerCustomGearConfigs(GearCatalogueConfig catalogue, GearSlotTableConfig slotTable, CallbackInfoReturnable<Map<ResourceLocation, VaultGearTierConfig>> cir) {
        Map<ResourceLocation, VaultGearTierConfig> gearTierConfigMap = cir.getReturnValue();

        for (CustomVaultGearRegistryEntry value : VaultGearRegistry.customGearRegistry.get().getValues()) {
            ResourceLocation id = value.getRegistryItem().getRegistryName();
            VaultGearTierConfig config = slotTable.getSlot(id.getPath())
                    .map(table -> fromCatalogue(id, catalogue.expandSlot(id.getPath(), table)))
                    .orElseGet(() -> new VaultGearTierConfig(id).readConfig());
            gearTierConfigMap.put(id, config);
        }

        cir.setReturnValue(gearTierConfigMap);
    }
}


package br.cropmanager.crop;

import br.cropmanager.ManagerConfig;
import java.lang.reflect.Method;
import net.minecraft.item.ItemStack;

/**
 * Optional soft integration with "IC2 Crop Breeding Plugin": registers every Crop Manager crop with
 * {@code crops.api.CropPluginAPI#registerCropCard(CropCard, ItemStack)} so the plugin lists them
 * (with their drop as display item). Uses reflection; does nothing when the plugin is absent.
 */
public final class CropPluginCompat {
    private CropPluginCompat() {}

    public static void register() {
        if (!ManagerConfig.enableCustomCrops) return;
        try {
            Class<?> api = Class.forName("crops.api.CropPluginAPI");
            Object instance = api.getField("INSTANCE").get(null);
            Method register = api.getMethod("registerCropCard", ic2.api.crops.CropCard.class, ItemStack.class);
            for (BaseCropCard card : CropRegistry.available()) {
                ItemStack display = card.previewGain();
                if (display.isEmpty()) continue;
                register.invoke(instance, card, display);
            }
        } catch (ClassNotFoundException absent) {
            // Plugin not installed.
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (br.cropmanager.CropManager.log != null) {
                br.cropmanager.CropManager.log.warn("IC2 Crop Breeding Plugin integration failed", e);
            }
        }
    }
}

package br.cropmanager;

import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Map;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class SimpleStorageSearch {
    private SimpleStorageSearch() {}

    @SuppressWarnings("unchecked")
    static void install() {
        // SSN 1.12.2 builds this index during postInit and exposes no alias API.
        try {
            Class<?> utility = Class.forName("mrriegel.storagenetwork.util.UtilTileEntity");
            Field index = utility.getDeclaredField("modNamesForIds");
            index.setAccessible(true);
            addAlias((Map<String, String>) index.get(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            CropManager.log.warn("Could not register the cropmanager search alias with Simple Storage Network", e);
        }
    }

    static void addAlias(Map<String, String> names) {
        String name = names.getOrDefault(CropManager.ID, CropManager.NAME);
        if (!name.toLowerCase(Locale.ROOT).contains(CropManager.ID)) {
            names.put(CropManager.ID, name + " (" + CropManager.ID + ")");
        }
    }
}

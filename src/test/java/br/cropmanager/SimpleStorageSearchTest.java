package br.cropmanager;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class SimpleStorageSearchTest {
    @Test public void bothSearchNamesMatchOnlyOurEntry() {
        Map<String, String> names = new HashMap<>();
        names.put("ic2", "IndustrialCraft 2");
        names.put(CropManager.ID, CropManager.NAME);
        SimpleStorageSearch.addAlias(names);
        String indexed = names.get(CropManager.ID);
        for (String query : new String[] {"crop", "CropManager", "agronomy", CropManager.NAME}) {
            assertTrue(indexed.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)));
        }
        assertEquals("IndustrialCraft 2", names.get("ic2"));
        SimpleStorageSearch.addAlias(names);
        assertEquals(indexed, names.get(CropManager.ID));
    }

    @Test public void missingEntryUsesTheRegisteredModName() {
        Map<String, String> names = new HashMap<>();
        SimpleStorageSearch.addAlias(names);
        assertTrue(names.get(CropManager.ID).contains(CropManager.NAME));
        assertTrue(names.get(CropManager.ID).contains(CropManager.ID));
    }
}

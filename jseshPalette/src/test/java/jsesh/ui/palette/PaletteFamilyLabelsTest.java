package jsesh.ui.palette;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Test;

import jsesh.glyphs.signdata.DefaultHieroglyphDatabase;
import jsesh.glyphs.signdata.HieroglyphFamily;

/// Checks that each family of the database has a label in the palette.
class PaletteFamilyLabelsTest {

    @Test
    void everyFamilyHasALabel() {
        List<HieroglyphFamily> families = new DefaultHieroglyphDatabase(null).getFamilies();
        List<HieroglyphFamily> localizedFamilies = HieroglyphFamilyHelper
                .localizedFamilies(new DefaultHieroglyphDatabase(null));
        assertEquals(families.size(), localizedFamilies.size());
        for (int i = 0; i < families.size(); i++) {
            HieroglyphFamily localized = localizedFamilies.get(i);
            assertEquals(families.get(i).getCode(), localized.getCode());
            // JSeshMessages returns "!key!" when a label is missing.
            assertFalse(localized.getDescription().startsWith("!"), localized.getDescription());
        }
    }
}

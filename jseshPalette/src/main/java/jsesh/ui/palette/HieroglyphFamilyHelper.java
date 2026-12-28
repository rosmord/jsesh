package jsesh.ui.palette;

import java.util.List;

import jsesh.glyphs.signdata.HieroglyphDatabase;
import jsesh.glyphs.signdata.HieroglyphFamily;
import jsesh.resources.JSeshMessages;

/// Names of the Gardiner families in the user's language.
///
/// The names stored in the [HieroglyphDatabase] are in English.
public final class HieroglyphFamilyHelper {

    private HieroglyphFamilyHelper() {
    }

    /// The families of the database, in the same order, with translated names.
    ///
    /// Families are compared by identity: use the objects of one returned list
    /// both to fill a component and to select one of its elements.
    public static List<HieroglyphFamily> localizedFamilies(HieroglyphDatabase database) {
        return database.getFamilies().stream()
                .map(HieroglyphFamilyHelper::localizedFamily)
                .toList();
    }

    private static HieroglyphFamily localizedFamily(HieroglyphFamily family) {
        return new HieroglyphFamily(family.getCode(),
                JSeshMessages.getString("palette.gardinerFamily." + family.getCode()));
    }
}

package jsesh.ui.glossary;

import jsesh.glossary.GlossaryManager;

/// A glossary manager which never touches the disk: the real
/// [GlossaryManager#save()] would overwrite the user's own glossary.
class UnsavedGlossaryManager extends GlossaryManager {

    private int saveCount = 0;

    @Override
    public void save() {
        saveCount++;
    }

    @Override
    public void read() {
        throw new AssertionError("Tests must not read the user's glossary");
    }

    int saveCount() {
        return saveCount;
    }
}

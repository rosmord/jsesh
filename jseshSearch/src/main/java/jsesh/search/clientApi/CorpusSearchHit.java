package jsesh.search.clientApi;


import java.nio.file.Path;

import jsesh.model.MDCPosition;

/**
 * An occurrence of a search result in a corpus: a file, and a position in it.
 */
public class CorpusSearchHit {
    Path file;
    MDCPosition position;

    public CorpusSearchHit(Path file, MDCPosition position) {
        this.file = file;
        this.position = position;
    }

    public Path getFile() {
        return file;
    }

    public MDCPosition getPosition() {
        return position;
    }

    /// The position, in a form meant for the user: the index of the item in the
    /// text, followed, for a match in a zone or a margin note, by its index in
    /// it (`3.2`).
    public String getPositionLabel() {
        int[] path = position.getPath();
        StringBuilder label = new StringBuilder().append(path[0]);
        // Odd indexes select the content of a block: they are always 0.
        for (int i = 2; i < path.length; i += 2) {
            label.append('.').append(path[i]);
        }
        return label.toString();
    }

    @Override
    public String toString() {
        return String.format("%s : %s", getPositionLabel(), file);
    }
    
    
}

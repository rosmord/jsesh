/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package jsesh.search.plainText;

import java.util.ArrayList;
import java.util.List;

import jsesh.model.MDCPosition;

/**
 * A given text span and the corresponding position(s).
 * <p> Important note : in JSesh, the granularity of text is a bit annoying.
 * Text is not character-based, but "chunk" based or something like that.
 * <p> Hence, a search in text might overlap multiple chunks, and this is somehow
 * problematic. This class allows us to represent multiple consecutive chunks of text
 * as one, and yet return the correct position in case of match.
 * 
 * @author rosmord
 */
class TextAndPosition {
    /**
     * Position of each chunk in the document.
     */
    private final List<MDCPosition> positions;
    
    /**
     * Limits of chunks within the string.
     * Each limit is the (exclusive) end of the corresponding chunk.
     */
    private final List<Integer> limits;
    private final String content;
    
    private TextAndPosition(List<MDCPosition> positions, String content, List<Integer> limits){
        this.limits = limits;
        // For now, search is case-insensitive....
        this.content = content.toLowerCase();
        this.positions = positions;
    }
    
    /**
     * Returns all Mdc positions inside this text where a particular string is found.
     * 
     * @param toMatch a string to search. If empty, the resulting list will also be empty.
     * @return a list of <em>positions</em> in the MdC document.
     */
    public List<MDCPosition> match(String toMatch) { 
        // For now, we do case-insensitive search...
        toMatch = toMatch.toLowerCase();
        ArrayList<MDCPosition> result= new ArrayList<>();
        if (toMatch.length() == 0)
            return result;
        int found = 0;        
        while ((found = content.indexOf(toMatch, found)) != -1 ) {
            MDCPosition actualPos = convertIndexToPos(found);
            result.add(actualPos);
            found++;
        }
        return result;
    }
    
    public static Builder builder() {
        return new Builder();
    }

    private MDCPosition convertIndexToPos(int found) {
        for (int i = 0; i < limits.size(); i++) {            
            if (found < limits.get(i))
                return positions.get(i);
        }
        throw new RuntimeException("not found ???");
    }
    
    public static class Builder {
        private final StringBuilder stringBuilder = new StringBuilder();
        private final List<Integer> limits = new ArrayList<>();
        private final List<MDCPosition> positions = new ArrayList<>();

        private Builder() {
        }
        
        public Builder add(String chunk, MDCPosition position) {
            stringBuilder.append(chunk);
            limits.add(stringBuilder.length()); // End of the chunk
            positions.add(position);
            return this;
        }
        
        public boolean isEmpty() {
            return positions.isEmpty();
        }

        public void clear() {
            stringBuilder.setLength(0);
            limits.clear();
            positions.clear();
        }

        public TextAndPosition build() {
            return new TextAndPosition(List.copyOf(positions), stringBuilder.toString(), List.copyOf(limits));
        }        
    
    }
}

/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package jsesh.search.plainText;

import java.util.ArrayList;
import java.util.List;
import jsesh.document.MdCSearchQuery;
import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.MDCPosition;
import jsesh.search.backingSupport.ItemSequenceHelper;
import jsesh.model.MdcComment;
import jsesh.model.ModelElementDeepAdapter;
import jsesh.model.Superscript;
import jsesh.model.HieroglyphicText;

/**
 * Search for non-hieroglyphic text in the MdC content.
 *
 * @author rosmord
 */
public class PlainTextSearchQuery implements MdCSearchQuery {

    private String searchText;

    public PlainTextSearchQuery(String searchText) {
        this.searchText = searchText;
    }

    @Override
    public List<MDCPosition> doSearch(HieroglyphicText items, EmbeddedSignList embeddedSigns) {
        List<TextAndPosition> searchableText = buildSearchableText(items);
        List<MDCPosition> result = new ArrayList<>();

        for (TextAndPosition t : searchableText) {
            result.addAll(t.match(searchText));
        }
        return result;
    }

    /// The runs of consecutive text items. Zones and margin notes are entered,
    /// and a run may continue across their limits.
    private List<TextAndPosition> buildSearchableText(HieroglyphicText items) {
        ArrayList<TextAndPosition> result = new ArrayList<>();
        TextAndPosition.Builder currentBuilder = TextAndPosition.builder();
        ItemSequenceHelper.forEachItem(items, (item, position) -> {
            SearchableTextBuilder visitor = new SearchableTextBuilder();
            item.accept(visitor);
            if (visitor.hasText()) {
                currentBuilder.add(visitor.getText(), position);
            } else if (!currentBuilder.isEmpty()) {
                result.add(currentBuilder.build());
                currentBuilder.clear();
            }
        });
        if (!currentBuilder.isEmpty()) {
            result.add(currentBuilder.build());
        }
        return result;
    }
    
    private static class SearchableTextBuilder extends ModelElementDeepAdapter {

    StringBuilder builder = new StringBuilder();

    public boolean hasText() {
        return builder.length() != 0;
    }

    public String getText() {
        return builder.toString();
    }

    @Override
    public void visitAlphabeticCharacter(AlphabeticCharacter c) {
        builder.append(c.getMdcText());
    }

    @Override
    public void visitComment(MdcComment c) {
        builder.append(c.getText());
    }

    @Override
    public void visitSuperScript(Superscript s) {
        builder.append(s.getText());
    }

}

}

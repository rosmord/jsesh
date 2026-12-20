/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.search;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import jsesh.defaults.HieroglyphResourcesBuilder;
import jsesh.document.MdCSearchQuery;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.HieroglyphicText;
import jsesh.model.MDCPosition;
import jsesh.parser.MDCSyntaxError;
import jsesh.search.clientApi.CorpusSearchHit;
import jsesh.search.plainText.PlainTextSearchQuery;
import jsesh.search.quadrant.QuadratSearchQuery;
import jsesh.search.simple.SignStringSearchQuery;
import jsesh.search.wildcard.VariantLevelForSearch;
import jsesh.search.wildcard.WildCardQuery;

/// Matches in zones and margin notes are given their position inside them.
public class ZoneSearchTest {

    private static HieroglyphicText parse(String mdc) {
        try {
            return new MDCParserModelGenerator().parse(mdc);
        } catch (MDCSyntaxError ex) {
            throw new RuntimeException(ex);
        }
    }

    private static void check(MdCSearchQuery query, String text, MDCPosition... expected) {
        assertEquals(List.of(expected), query.doSearch(parse(text)), text);
    }

    private static MDCPosition pos(int... path) {
        return MDCPosition.of(path);
    }

    private static MdCSearchQuery wildcard(String query) {
        return new WildCardQuery(parse(query), 0, HieroglyphResourcesBuilder.buildEmbedded().database(),
                VariantLevelForSearch.EXACT_SEARCH);
    }

    private static MdCSearchQuery signs(String... codes) {
        return new SignStringSearchQuery(HieroglyphResourcesBuilder.buildEmbedded().database(), List.of(codes));
    }

    private static MdCSearchQuery quadrat(String mdc) {
        return new QuadratSearchQuery(parse(mdc));
    }

    @Test
    public void signsInZone() {
        String text = "m-%zone(i-w-r)-r";
        check(wildcard("r"), text, pos(1, 0, 2), pos(2));
        check(signs("r"), text, pos(1, 0, 2), pos(2));
    }

    @Test
    public void signsInNestedZone() {
        check(wildcard("r"), "%zone(m-%zone(i-r))", pos(0, 0, 1, 0, 1));
    }

    @Test
    public void signsInMarginNote() {
        check(wildcard("r"), "m-%inmargin(i-r)-n", pos(1, 0, 1));
    }

    @Test
    public void matchStartsWhereItsFirstSignIs() {
        check(wildcard("m-i"), "m-%zone(i-w)", pos(0));
        check(wildcard("w-r"), "%zone(i-w)-r", pos(0, 0, 1));
    }

    @Test
    public void quadratInZone() {
        check(quadrat("r:t"), "r:t-%zone(m-r:t-%zone(r:t))", pos(0), pos(1, 0, 1), pos(1, 0, 2, 0, 0));
    }

    @Test
    public void quadratDoesNotCrossZoneLimits() {
        check(quadrat("m-n"), "m-%zone(n)-%zone(m-n)", pos(2, 0, 0));
    }

    @Test
    public void textInZone() {
        check(new PlainTextSearchQuery("abc"), "m-%zone(n-+labc+s)", pos(1, 0, 1));
    }

    @Test
    public void positionLabel() {
        Path file = Path.of("a.gly");
        assertEquals("3", new CorpusSearchHit(file, pos(3)).getPositionLabel());
        assertEquals("1.2.0", new CorpusSearchHit(file, pos(1, 0, 2, 0, 0)).getPositionLabel());
    }
}

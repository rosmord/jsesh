/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.search;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import jsesh.defaults.HieroglyphResourcesBuilder;
import jsesh.document.MdCSearchQuery;
import jsesh.glyphs.signdata.HieroglyphDatabase;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.HieroglyphicText;
import jsesh.model.MDCPosition;
import jsesh.parser.MDCSyntaxError;
import jsesh.search.simple.SignStringSearchQuery;
import jsesh.search.wildcard.VariantLevelForSearch;
import jsesh.search.wildcard.WildCardQuery;

/// Signs marked `\i` are skipped by searches, unless asked otherwise.
public class IgnoredSignSearchTest {

    private static final HieroglyphDatabase DATABASE = HieroglyphResourcesBuilder.buildEmbedded().database();

    private static HieroglyphicText parse(String mdc) {
        try {
            return new MDCParserModelGenerator().parse(mdc);
        } catch (MDCSyntaxError ex) {
            throw new RuntimeException(ex);
        }
    }

    private static void check(MdCSearchQuery query, String text, Integer... expected) {
        List<MDCPosition> expectedResult = Arrays.stream(expected).map(MDCPosition::new).toList();
        assertEquals(expectedResult, query.doSearch(parse(text)), text);
    }

    private static WildCardQuery wildcard(String query, int maxLength, boolean includeIgnored) {
        return new WildCardQuery(parse(query), maxLength, DATABASE, VariantLevelForSearch.EXACT_SEARCH,
                includeIgnored);
    }

    private static SignStringSearchQuery signString(boolean includeIgnored, String... codes) {
        return new SignStringSearchQuery(DATABASE, List.of(codes), includeIgnored);
    }

    @Test
    public void ignoredSignIsSkippedByDefault() {
        check(wildcard("A1-C1", 0, false), "A1-B1\\i-C1", 0);
        check(signString(false, "A1", "C1"), "A1-B1\\i-C1", 0);
    }

    @Test
    public void ignoredSignIsFoundWhenIncluded() {
        check(wildcard("A1-C1", 0, true), "A1-B1\\i-C1");
        check(wildcard("B1", 0, true), "A1-B1\\i-C1", 1);
        check(signString(true, "A1", "C1"), "A1-B1\\i-C1");
        check(signString(true, "B1"), "A1-B1\\i-C1", 1);
    }

    @Test
    public void ignoredSignIsNotFoundByDefault() {
        check(wildcard("B1", 0, false), "A1-B1\\i-C1");
        check(signString(false, "B1"), "A1-B1\\i-C1");
    }

    @Test
    public void normalSignsAreUnaffected() {
        check(wildcard("A1-B1", 0, false), "A1-B1-C1", 0);
        check(wildcard("A1-B1", 0, true), "A1-B1-C1", 0);
    }

    @Test
    public void skipLengthDoesNotCountIgnoredSigns() {
        check(wildcard("A1-QUERYSKIP-C1", 1, false), "A1-B1-D1\\i-C1", 0);
        check(wildcard("A1-QUERYSKIP-C1", 1, true), "A1-B1-D1\\i-C1");
    }
}

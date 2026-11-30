package jsesh.model.unicode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class MdcUnicodeTableTest {

    private String unicodeFor(int codepoint) {
        return new String(Character.toChars(codepoint));
    }

    @Test
    public void testGetUnicodeFor_knownGardinerCodes() {
        assertEquals(unicodeFor(0x131CB), MdcUnicodeTable.INSTANCE.getUnicodeFor("M17"));
        assertEquals(unicodeFor(0x13000), MdcUnicodeTable.INSTANCE.getUnicodeFor("A1"));
        assertEquals(unicodeFor(0x13171), MdcUnicodeTable.INSTANCE.getUnicodeFor("G43"));
        assertEquals(unicodeFor(0x1308B), MdcUnicodeTable.INSTANCE.getUnicodeFor("D21"));
    }

    @Test
    public void testGetUnicodeFor_phoneticCodeResolvesViaCanonicalCode() {
        // "i" is the phonetic MdC shortcut for the Gardiner code M17.
        assertEquals(MdcUnicodeTable.INSTANCE.getUnicodeFor("M17"), MdcUnicodeTable.INSTANCE.getUnicodeFor("i"));
    }

    @Test
    public void testHasUnicode_knownCode() {
        assertTrue(MdcUnicodeTable.INSTANCE.hasUnicode("M17"));
    }

    @Test
    public void testHasUnicode_unknownCode() {
        assertFalse(MdcUnicodeTable.INSTANCE.hasUnicode("ZZZ999"));
    }

    @Test
    public void testGetUnicodeFor_fallsBackToInputWhenUnmapped() {
        assertEquals("ZZZ999", MdcUnicodeTable.INSTANCE.getUnicodeFor("ZZZ999"));
    }

    @Test
    public void testSupplementaryTableAddsSigns() {
        // A1A is not in mdc2unicode.txt, but is in namemdc.csv.
        assertTrue(MdcUnicodeTable.INSTANCE.hasUnicode("A1A"));
        assertEquals(unicodeFor(0x1359D), MdcUnicodeTable.INSTANCE.getUnicodeFor("A1A"));
        assertTrue(MdcUnicodeTable.INSTANCE.getSupplementaryCount() > 1000);
    }

    @Test
    public void testCuratedTableHasPriority() {
        // M17 and E34 are in both files: the result must be the same as in mdc2unicode.txt.
        assertEquals(unicodeFor(0x130F9), MdcUnicodeTable.INSTANCE.getUnicodeFor("E34"));
        // N33 used to be shadowed by a duplicate line (D067).
        assertEquals(unicodeFor(0x13212), MdcUnicodeTable.INSTANCE.getUnicodeFor("N33"));
    }

    @Test
    public void testFormatControlsAreNotLoaded() {
        // A80A is a group made with format controls in namemdc.csv: layout, not handled yet.
        assertFalse(MdcUnicodeTable.INSTANCE.hasUnicode("A80A"));
    }

    @Test
    public void testApproximationsAreNotUsedByDefault() {
        // A1B (a linear A1) is approximated by A1 in namemdc.csv (green in Nederhof's tables).
        assertFalse(MdcUnicodeTable.INSTANCE.hasUnicode("A1B"));
        assertEquals("A1B", MdcUnicodeTable.INSTANCE.getUnicodeFor("A1B"));
        assertTrue(MdcUnicodeTable.INSTANCE.isApproximate("A1B"));
    }

    @Test
    public void testApproximationsOnRequest() {
        assertTrue(MdcUnicodeTable.INSTANCE.hasUnicode("A1B", true));
        assertEquals(unicodeFor(0x13000), MdcUnicodeTable.INSTANCE.getUnicodeFor("A1B", true));
        assertTrue(MdcUnicodeTable.INSTANCE.getApproximateCount() > 500);
    }

    @Test
    public void testConfirmedEntriesAreExact() {
        // A1C is blue in Nederhof's tables.
        assertFalse(MdcUnicodeTable.INSTANCE.isApproximate("A1C"));
        assertEquals(unicodeFor(0x13483), MdcUnicodeTable.INSTANCE.getUnicodeFor("A1C"));
        // Exact equivalences are returned whatever the option.
        assertEquals(unicodeFor(0x13483), MdcUnicodeTable.INSTANCE.getUnicodeFor("A1C", true));
    }

    @Test
    public void testCompositionsWithVariationSelectorsAreNotLoaded() {
        // D52A is D52 + a rotation (variation selector) in namemdc.csv: a composition.
        assertFalse(MdcUnicodeTable.INSTANCE.hasUnicode("D52A", true));
        assertEquals("D52A", MdcUnicodeTable.INSTANCE.getUnicodeFor("D52A", true));
    }
}

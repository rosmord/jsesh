/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.io.mdc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.Cadrat;
import jsesh.model.HieroglyphicText;
import jsesh.model.Picture;
import jsesh.model.PictureParameters;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.model.ZoneParameters;
import jsesh.parser.MDCSyntaxError;

/// `%zone[layout=free]` and `%picture` in the model: building from MdC,
/// writing back, copying.
public class MdCModelWriterFreeZoneTest {

    private HieroglyphicText parse(String mdc) throws MDCSyntaxError {
        return new MDCParserModelGenerator().parse(mdc);
    }

    private String write(HieroglyphicText text) {
        return new MdCModelWriter().toMdC(text);
    }

    @Test
    public void aFreeZoneIsBuiltFromMdC() throws MDCSyntaxError {
        HieroglyphicText text = parse(
                "%zone[layout=free,width=2000,height=1200,frame](%picture[ref=pic1,x=0,y=0,width=2000]"
                        + "-%zone[x=150,y=300](i-w-!-A1)-%zone[x=900,y=100,layout=columns](ra:Z1))");
        Zone free = assertInstanceOf(Zone.class, text.getTopItemAt(0));
        ZoneParameters p = free.getParameters();
        assertTrue(p.free());
        assertNull(p.orientation(), "a free zone has no orientation of its own");
        assertEquals(2000, p.width());
        assertTrue(free.getContent().isFree());
        assertEquals(3, free.getContent().getNumberOfChildren());
        Picture picture = assertInstanceOf(Picture.class, free.getContent().getItemAt(0));
        assertEquals(new PictureParameters("pic1", 0, 0, 2000, PictureParameters.UNSET), picture.getParameters());
        Zone first = assertInstanceOf(Zone.class, free.getContent().getItemAt(1));
        assertEquals(150, first.getParameters().x());
        assertEquals(300, first.getParameters().y());
        assertFalse(first.getParameters().free());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=2000]-%zone[x=150,y=300](i-w-!-A1))",
            "%zone[layout=free,width=2000,height=1200,frame](%zone[x=900,y=100,layout=columns](ra:Z1))",
            "%zone[layout=free](%zone[layout=free,x=10,y=20](%picture[ref=pic2,x=5,y=5,height=300]))",
            "A1-%picture[ref=pic1,width=300]-A2",
            "%zone[layout=free,dir=rl](%zone(A1))",
            "%zone[layout=free]()",
            "%zone[layout=free](%zone[x=200,y=100,rotation=30,frame](i-w-!-A1))",
            "%zone[layout=free](%zone[layout=free,rotation=90](%picture[ref=pic1]))",
            // The example of manuel-de-codage.md §10.5, on several lines.
            "%zone[layout=free,width=2000,height=1200,frame](\n  %picture[ref=pic1,x=0,y=0,width=2000]\n"
                    + "  -%zone[x=150,y=300](i-w-!-A1)\n  -%zone[x=900,y=100,layout=columns](ra:Z1)\n)",
    })
    public void freeZonesAndPicturesRoundTrip(String mdc) throws MDCSyntaxError {
        HieroglyphicText text = parse(mdc);
        String written = write(text);
        assertTrue(text.equalsIgnoreId(parse(written)), written);
        assertEquals(0, text.compareTo(parse(written)), written);
        assertEquals(written, write(parse(written)));
    }

    @Test
    public void thePositionIsOnlyWrittenInAFreeZone() throws MDCSyntaxError {
        // x and y mean nothing outside a free zone: dropped.
        String written = write(parse("%zone[x=100,y=200](A1)-%picture[ref=pic1,x=10,y=20,width=300]"));
        assertFalse(written.contains("x="), written);
        assertFalse(written.contains("y="), written);
        assertTrue(written.contains("%picture[ref=pic1,width=300]"), written);
    }

    @Test
    public void theRotationIsBetween0And359() throws MDCSyntaxError {
        Zone free = (Zone) parse("%zone[layout=free](%zone[rotation=-90](A1)-%zone[rotation=360](A1))")
                .getTopItemAt(0);
        assertEquals(270, ((Zone) free.getContent().getItemAt(0)).getParameters().rotation());
        assertEquals(0, ((Zone) free.getContent().getItemAt(1)).getParameters().rotation());
        String written = write(parse("%zone[layout=free](%zone[rotation=-90](A1)-%zone[rotation=360](A1))"));
        assertTrue(written.contains("rotation=270"), written);
        assertEquals(1, written.split("rotation=", -1).length - 1, written);
    }

    @Test
    public void theRotationIsOnlyWrittenInAFreeZone() throws MDCSyntaxError {
        HieroglyphicText text = parse("%zone[rotation=45](A1)");
        // Kept in the model, like x and y, but meaningless here: not written.
        assertEquals(45, ((Zone) text.getTopItemAt(0)).getParameters().rotation());
        String written = write(text);
        assertFalse(written.contains("rotation"), written);
    }

    @Test
    public void theOtherItemsOfAFreeZoneAreWrappedInAZone() throws MDCSyntaxError {
        HieroglyphicText text = parse("%zone[layout=free](A1-B1-%picture[ref=pic1]-C1-!-D1)");
        ZoneContent content = ((Zone) text.getTopItemAt(0)).getContent();
        assertEquals(3, content.getNumberOfChildren());
        Zone first = assertInstanceOf(Zone.class, content.getItemAt(0));
        assertEquals(2, first.getContent().getNumberOfChildren());
        assertInstanceOf(Cadrat.class, first.getContent().getItemAt(0));
        assertInstanceOf(Picture.class, content.getItemAt(1));
        Zone last = assertInstanceOf(Zone.class, content.getItemAt(2));
        assertEquals(3, last.getContent().getNumberOfChildren());
        // Written back explicitly.
        String written = write(text).replace("\n", "");
        assertTrue(written.startsWith("%zone[layout=free](%zone(A1-B1)-%picture[ref=pic1]-%zone(C1-!D1))"),
                written);
    }

    @Test
    public void aFreeZoneOnlyAcceptsZonesAndPictures() throws MDCSyntaxError {
        ZoneContent content = ((Zone) parse("%zone[layout=free](%zone(A1))").getTopItemAt(0)).getContent();
        Cadrat cadrat = (Cadrat) parse("A1").getTopItemAt(0);
        assertFalse(content.accepts(cadrat));
        assertTrue(content.accepts(new Zone()));
        assertTrue(content.accepts(new Picture(new PictureParameters("pic1"))));
        assertThrows(IllegalArgumentException.class, () -> content.insertItemsAt(0, List.of(cadrat)));
        // An ordinary zone accepts anything.
        ZoneContent plain = ((Zone) parse("%zone(A1)").getTopItemAt(0)).getContent();
        assertTrue(plain.accepts(cadrat));
    }

    @Test
    public void aPictureWithoutRefIsWrittenWithoutOptions() throws MDCSyntaxError {
        assertEquals("%picture", write(parse("%picture")).trim().replaceAll("-$", ""));
    }

    @Test
    public void copiesAreEqual() throws MDCSyntaxError {
        HieroglyphicText text = parse(
                "%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=2000]-%zone[x=150,y=300](i-w-!-A1))");
        assertTrue(text.equalsIgnoreId(text.deepCopy()));
        assertEquals(0, text.compareTo(text.deepCopy()));
        HieroglyphicText moved = parse(
                "%zone[layout=free](%picture[ref=pic1,x=0,y=10,width=2000]-%zone[x=150,y=300](i-w-!-A1))");
        assertFalse(text.equalsIgnoreId(moved));
        assertNotEquals(0, text.compareTo(moved));
    }
}

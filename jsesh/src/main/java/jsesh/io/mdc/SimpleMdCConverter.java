/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.io.mdc;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jsesh.document.embeddedsigns.EmbeddedSign;
import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.BasicItem;
import jsesh.model.BasicItemList;
import jsesh.model.Cadrat;
import jsesh.model.Cartouche;
import jsesh.model.ComplexLigature;
import jsesh.model.HBox;
import jsesh.model.Hieroglyph;
import jsesh.model.HieroglyphicText;
import jsesh.model.HorizontalListElement;
import jsesh.model.Insert;
import jsesh.model.Ligature;
import jsesh.model.LineBreak;
import jsesh.model.MarginNote;
import jsesh.model.MdcComment;
import jsesh.model.ModelElement;
import jsesh.model.PageBreak;
import jsesh.model.Philology;
import jsesh.model.SubCadrat;
import jsesh.model.Superscript;
import jsesh.model.TopItem;
import jsesh.model.Zone;

/// Writes a text as "simple MdC": only the basic constructs of the Manuel de
/// Codage, without the extensions of recent versions of JSesh.
///
/// The aim is to lose no sign, even if the layout is only approximated, so that
/// the result can be read by other software.
///
/// - Quadrats made of signs (`*`, `:`), sub-quadrats, philological marks,
///   and ligatures (`&`) of two or three signs are kept.
/// - Insertions (`%insert[dir=s](a,b)`) and complex ligatures (`a^^^b&&&c`) of
///   two or three signs become ligatures (`a&b`).
/// - Any other quadrat (longer ligatures, `%stack`, `%insert`, `##`, `**`,
///   `&&&`...) becomes a sequence of one-sign quadrats, in the order of the
///   model.
/// - Zones and margin notes are replaced by their content.
/// - Tabs, rules, running annotations, pictures and kerning are dropped.
/// - Explicit sign positions, cartouche options and line break options are
///   dropped.
/// - Embedded signs (`sign1`...) are written with their declared Gardiner
///   equivalent if there is one, else with their own code.
///
/// The conversion works on a copy: the text is not modified.
public final class SimpleMdCConverter {

    /// The longest ligature (`&`) kept as is.
    private static final int MAX_LIGATURE_SIZE = 3;

    private final EmbeddedSignList embeddedSigns;

    /// @param embeddedSigns the signs embedded in the text's document, not null
    ///                      (use an empty list if there are none).
    public SimpleMdCConverter(EmbeddedSignList embeddedSigns) {
        this.embeddedSigns = Objects.requireNonNull(embeddedSigns);
    }

    /// A converter for texts without embedded signs.
    public SimpleMdCConverter() {
        this(new EmbeddedSignList());
    }

    /// Writes a text as simple MdC.
    ///
    /// @param text the text to write; it is not modified.
    /// @return the simple MdC code.
    public String toSimpleMdC(HieroglyphicText text) {
        return new MdCModelWriter().toMdC(simplify(text));
    }

    /// Builds a copy of a text using only the constructs of simple MdC.
    ///
    /// @param text the text; it is not modified.
    /// @return a new text.
    public HieroglyphicText simplify(HieroglyphicText text) {
        HieroglyphicText result = new HieroglyphicText();
        for (int i = 0; i < text.getNumberOfChildren(); i++) {
            simplifyTopItem(text.getTopItemAt(i), result::addTopItem);
        }
        return result;
    }

    private interface Sink {

        void add(TopItem item);
    }

    private void simplifyTopItem(TopItem item, Sink sink) {
        switch (item) {
            case Cadrat c -> simplifyCadrat(c, sink);
            case LineBreak b -> sinkWithState(new LineBreak(), b, sink);
            case PageBreak b -> sinkWithState(new PageBreak(), b, sink);
            case AlphabeticCharacter a -> sink.add(a.deepCopy());
            case MdcComment c -> sink.add(c.deepCopy());
            case Superscript s -> sink.add(s.deepCopy());
            case Zone z -> simplifyContent(z.getContent(), sink);
            case MarginNote n -> simplifyContent(n.getContent(), sink);
            default -> {
                // Tabs, rules, running annotations, pictures: nothing to keep.
            }
        }
    }

    private void simplifyContent(ModelElement content, Sink sink) {
        for (int i = 0; i < content.getNumberOfChildren(); i++) {
            simplifyTopItem((TopItem) content.getChildAt(i), sink);
        }
    }

    private static void sinkWithState(TopItem copy, TopItem original, Sink sink) {
        copy.setState(original.getState().duplicate());
        sink.add(copy);
    }

    private void simplifyCadrat(Cadrat cadrat, Sink sink) {
        if (cadrat.loneCartouche().isPresent()) {
            sink.add(simplifiedCartoucheCadrat(cadrat));
        } else if (isSimple(withGroupsAsLigatures(cadrat))) {
            Cadrat copy = withGroupsAsLigatures(cadrat);
            normaliseSigns(copy);
            sink.add(copy);
        } else {
            List<ModelElement> parts = new ArrayList<>();
            collectSigns(cadrat, parts);
            for (ModelElement part : parts) {
                if (part instanceof Hieroglyph h) {
                    normaliseSign(h);
                    Cadrat single = new Cadrat(h);
                    single.setState(cadrat.getState().duplicate());
                    sink.add(single);
                } else {
                    BasicItem text = (BasicItem) part;
                    text.setState(cadrat.getState().duplicate());
                    sink.add(text);
                }
            }
        }
    }

    private Cadrat simplifiedCartoucheCadrat(Cadrat cadrat) {
        Cartouche source = cadrat.loneCartouche().orElseThrow();
        BasicItemList content = new BasicItemList();
        BasicItemList sourceContent = source.getBasicItemList();
        for (int i = 0; i < sourceContent.getNumberOfChildren(); i++) {
            // Only basic items fit in a cartouche.
            simplifyTopItem(sourceContent.getItemAt(i), item -> {
                if (item instanceof BasicItem b) {
                    content.addBasicItem(b);
                }
            });
        }
        Cartouche cartouche = new Cartouche(source.getType(), source.getStartPart(), source.getEndPart(), content);
        Cadrat result = new Cadrat(cartouche);
        result.setState(cadrat.getState().duplicate());
        return result;
    }

    /// A copy of a quadrat, where simple insertions and complex ligatures are
    /// replaced by ligatures.
    ///
    /// An insertion (like `%insert[dir=s](a,b)`) or a complex ligature (`a^^^b&&&c`)
    /// made of two or three plain signs is the closest thing to a ligature
    /// (`a&b`), written in reading order.
    /// Only such groups directly in the rows of the quadrat are considered.
    private static Cadrat withGroupsAsLigatures(Cadrat cadrat) {
        Cadrat result = new Cadrat();
        result.setShading(cadrat.getShading());
        result.setState(cadrat.getState().duplicate());
        for (int i = 0; i < cadrat.getNumberOfHBoxes(); i++) {
            HBox box = cadrat.getHBox(i);
            HBox newBox = new HBox();
            for (int j = 0; j < box.getNumberOfChildren(); j++) {
                HorizontalListElement element = box.getHorizontalListElementAt(j);
                newBox.addHorizontalListElement(
                        element instanceof Insert || element instanceof ComplexLigature ? asLigature(element) : (HorizontalListElement) element.deepCopy());
            }
            result.addHBox(newBox);
        }
        return result;
    }

    /// The ligature equivalent to an insertion or a complex ligature of two or
    /// three signs, or a copy of the element if it is more complex.
    private static HorizontalListElement asLigature(HorizontalListElement group) {
        List<ModelElement> signs = new ArrayList<>();
        collectSigns(group, signs);
        boolean ligatable = signs.size() >= 2 && signs.size() <= MAX_LIGATURE_SIZE
                && signs.stream().allMatch(Hieroglyph.class::isInstance);
        if (!ligatable) {
            return (HorizontalListElement) group.deepCopy();
        }
        Ligature ligature = new Ligature();
        signs.forEach(sign -> ligature.addHieroglyph((Hieroglyph) sign));
        return ligature;
    }

    /// Can this quadrat be written as it is?
    private boolean isSimple(Cadrat cadrat) {
        for (int i = 0; i < cadrat.getNumberOfHBoxes(); i++) {
            HBox box = cadrat.getHBox(i);
            for (int j = 0; j < box.getNumberOfChildren(); j++) {
                if (!isSimple(box.getHorizontalListElementAt(j))) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isSimple(HorizontalListElement element) {
        return switch (element) {
            case Hieroglyph _ -> true;
            case Ligature l -> l.getNumberOfChildren() <= MAX_LIGATURE_SIZE;
            case SubCadrat s -> isSimple(s.getBasicItemList());
            case Philology p -> isSimple(p.getBasicItemList());
            default -> false;
        };
    }

    private boolean isSimple(BasicItemList list) {
        for (int i = 0; i < list.getNumberOfChildren(); i++) {
            TopItem item = list.getItemAt(i);
            if (item instanceof Cadrat c ? (c.loneCartouche().isPresent() || !isSimple(c))
                    : !(item instanceof AlphabeticCharacter || item instanceof MdcComment)) {
                return false;
            }
        }
        return true;
    }

    /// Collects, in order, the signs (copies) and text items found in an element.
    private static void collectSigns(ModelElement element, List<ModelElement> result) {
        if (element instanceof Hieroglyph h) {
            result.add(h.deepCopy());
        } else if (element instanceof AlphabeticCharacter || element instanceof MdcComment) {
            result.add(((TopItem) element).deepCopy());
        } else {
            for (int i = 0; i < element.getNumberOfChildren(); i++) {
                collectSigns(element.getChildAt(i), result);
            }
        }
    }

    /// Normalises all the signs found in an element (a copy).
    private void normaliseSigns(ModelElement element) {
        if (element instanceof Hieroglyph h) {
            normaliseSign(h);
        } else {
            for (int i = 0; i < element.getNumberOfChildren(); i++) {
                normaliseSigns(element.getChildAt(i));
            }
        }
    }

    /// Removes what simple MdC can't express from a sign: explicit position,
    /// sign id, embedded sign code.
    private void normaliseSign(Hieroglyph h) {
        if (h.getX() != 0 || h.getY() != 0) {
            h.setExplicitPosition(0, 0, h.getModifiers().getScale());
        }
        h.getModifiers().unSetInteger("sid");
        if (EmbeddedSignList.isEmbeddedSignCode(h.getCode())) {
            embeddedSigns.get(h.getCode())
                    .filter(EmbeddedSign::hasVariantOf)
                    .ifPresent(s -> h.setCode(s.variantOf()));
        }
    }
}

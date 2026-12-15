/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.parser;
import jsesh.sharedvocabulary.InsertionDirection;
import jsesh.sharedvocabulary.KerningAxis;
import jsesh.sharedvocabulary.RunningAnnotationKind;

import static jsesh.parser.lexer.symbols.MdcSymbolCode.AMP;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.BEGIN_CARTOUCHE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.BEGIN_OLD_CARTOUCHE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.BEGIN_PHIL;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.CLOSE_BRACE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.COLON;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.COMMA;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.DOUBLE_AMP;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.DOUBLE_LEFT_CURLY;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.DOUBLE_RIGHT_CURLY;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.END_CARTOUCHE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.END_PHIL;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.EOF;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.EQUAL;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.GRAMMAR;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.HAPLOGRAPHY;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.HIEROGLYPH;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.IDENTIFIER;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.HKERN;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.INSERT;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.STACK;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.INTEGER;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.LACUNA;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.MARGIN_NOTE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.LIG_AFTER;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.LIG_BEFORE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.LPAREN;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.MODIFIER;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.OPEN_BRACE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.QUADRAT;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.RPAREN;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.SENTENCE_END;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.SEPARATOR;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.SHADING;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.STAR;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.VKERN;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.START_HIEROGLYPHS;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.TEXT;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.TOGGLE;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.WORD_END;
import static jsesh.parser.lexer.symbols.MdcSymbolCode.ZONE;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import jsesh.parser.ast.AstAbsoluteGroup;
import jsesh.parser.ast.AstAlphabeticText;
import jsesh.parser.ast.AstBasicItem;
import jsesh.parser.ast.AstBasicItemList;
import jsesh.parser.ast.AstCadrat;
import jsesh.parser.ast.AstCartouche;
import jsesh.parser.ast.AstComplexLigature;
import jsesh.parser.ast.AstDocument;
import jsesh.parser.ast.AstHBox;
import jsesh.parser.ast.AstHRule;
import jsesh.parser.ast.AstHieroglyph;
import jsesh.parser.ast.AstPicture;
import jsesh.parser.ast.AstHorizontalListElement;
import jsesh.parser.ast.AstInnerGroup;
import jsesh.parser.ast.AstInsert;
import jsesh.parser.ast.AstKerning;
import jsesh.parser.ast.AstLigature;
import jsesh.parser.ast.AstLineBreak;
import jsesh.parser.ast.AstModifier;
import jsesh.parser.ast.AstModifierList;
import jsesh.parser.ast.AstMarginNote;
import jsesh.parser.ast.AstOption;
import jsesh.parser.ast.AstOptionList;
import jsesh.parser.ast.AstOverwrite;
import jsesh.parser.ast.AstStack;
import jsesh.parser.ast.AstPageBreak;
import jsesh.parser.ast.AstPhilology;
import jsesh.parser.ast.AstStartHieroglyphicText;
import jsesh.parser.ast.AstSubCadrat;
import jsesh.parser.ast.AstSuperscript;
import jsesh.parser.ast.AstAbsoluteTab;
import jsesh.parser.ast.AstRunningAnnotation;
import jsesh.parser.ast.AstTab;
import jsesh.parser.ast.AstToggle;
import jsesh.parser.ast.AstTopItem;
import jsesh.parser.ast.AstTopItemList;
import jsesh.parser.ast.AstZone;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;
import jsesh.sharedvocabulary.WordEnding;
import jsesh.parser.lexer.MdcLexer;
import jsesh.parser.lexer.MdcLexicon;
import jsesh.parser.lexer.symbols.AlphabeticText;
import jsesh.parser.lexer.symbols.Cartouche;
import jsesh.parser.lexer.symbols.HRule;
import jsesh.parser.lexer.symbols.MdcSign;
import jsesh.parser.lexer.symbols.MdcSymbol;
import jsesh.parser.lexer.symbols.MdcSymbolCode;
import jsesh.parser.lexer.symbols.Modifier;
import jsesh.parser.lexer.symbols.OldCartoucheStart;
import jsesh.parser.lexer.symbols.PhilologyKind;
import jsesh.parser.lexer.symbols.ToggleType;

/// Recursive descent parser for Manuel de Codage texts.
///
/// It builds an [AstDocument] from the input: a literal AST (see
/// [jsesh.parser.ast])
/// of the code, instead of the usable document model that
/// [jsesh.mdcreader.MDCParserModelGenerator] builds.
///
/// Any syntax error aborts the parse with an [MDCSyntaxError]: there is no error
/// recovery.
/// The GUI software (JSesh) reads files line-by-line, so it catches errors at
/// the line level.
/// 
/// @author rosmord
public class MDCParser {

    private boolean philologyAsSigns = true;

    private MdcLexer lexer;

    /// The source text, represented as an array of code points.
    /// 
    /// Used to keep track of line numbers.
    /// 
    private int[] codePoints;

    /// The current lookahead symbol.
    private MdcSymbol token;

    public AstDocument parse(String text) throws MDCSyntaxError {
        return parse(new StringReader(text));
    }

    public AstDocument parse(Reader in) throws MDCSyntaxError {
        String source = readAll(in);
        codePoints = source.codePoints().toArray();
        lexer = MdcLexicon.instance().newLexer(source);
        lexer.setPhilologyAsSigns(philologyAsSigns);
        try {
            advance();
            return parseMdcFile();
        } catch (MDCSyntaxError e) {
            throw e;
        } catch (Exception e) {
            MDCSyntaxError err = new MDCSyntaxError("Generic Error", 0, 0, e.getMessage());
            err.setStackTrace(e.getStackTrace());
            throw err;
        } finally {
            lexer = null;
            token = null;
            codePoints = null;
        }
    }

    /// Are philological markers, such as `[[` and `]]`, considered as simple signs.
    /// 
    /// if false, they work as parenthesis. This was only the case in tksesh.
    /// 
    /// Defaults to true.
    /// 
    /// @return true if philological markers are considered as simple signs.
    /// 
    public boolean isPhilologyAsSigns() {
        return philologyAsSigns;
    }

    public void setPhilologyAsSigns(boolean philologyAsSigns) {
        this.philologyAsSigns = philologyAsSigns;
    }

    // ------------------------------------------------------------------
    // Source buffering / error reporting
    // ------------------------------------------------------------------

    private static String readAll(Reader in) {
        StringBuilder builder = new StringBuilder();
        char[] buffer = new char[4096];
        try {
            int read;
            while ((read = in.read(buffer)) != -1) {
                builder.append(buffer, 0, read);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return builder.toString();
    }

    /// Line number of a position.
    /// 
    /// 0 based.
    /// 
    /// @return the line number of the given position.
    private int lineOf(int codePointPos) {
        int line = 0;
        int limit = Math.min(codePointPos, codePoints.length);
        for (int i = 0; i < limit; i++) {
            if (codePoints[i] == '\n') {
                line++;
            }
        }
        return line;
    }

    private MDCSyntaxError error(String message) {
        int line = lineOf(token.position());
        int charPos = token.position();
        String text = token.text();
        String res = message + " line " + line + " char " + charPos + " at token '" + text + "'";
        return new MDCSyntaxError(res, line, charPos, text);
    }

    // ------------------------------------------------------------------
    // Token handling
    // ------------------------------------------------------------------

    private void advance() {
        token = lexer.nextSymbol().orElseGet(() -> new MdcSymbol(EOF, null, "", lexer.position()));
    }

    private boolean at(MdcSymbolCode sym) {
        return token.code() == sym;
    }

    /**
     * Checks that the current token is of the given type, consumes it,
     * and returns its value.
     */
    private Object expect(MdcSymbolCode sym, String what) throws MDCSyntaxError {
        if (!at(sym)) {
            throw error("expected " + what);
        }
        Object value = token.value();
        advance();
        return value;
    }

    private boolean atHieroglyphStart() {
        return at(GRAMMAR) || at(HIEROGLYPH);
    }

    /// everything that can be found at the start of a cadrat.
    /// 
    private boolean atCadratStart() {
        return atHieroglyphStart() || at(BEGIN_PHIL) || at(LPAREN)
                || at(BEGIN_CARTOUCHE) || at(BEGIN_OLD_CARTOUCHE) || at(QUADRAT)
                || at(INSERT) || at(STACK) || at(HKERN) || at(VKERN);
    }

    // ------------------------------------------------------------------
    // Top level
    // ------------------------------------------------------------------

    /**
     * <pre>
     * mdcfile ::= topitems optSeparator EOF
     * topitems ::= ε | topitems optSeparator topitem
     * topitem ::= cadrat optShading | TOGGLE | STARTHIEROGLYPHS | TEXT | TEXTSUPER
     *           | LINEEND optionList? | PAGEEND optionList? | TABSTOP
     *           | HRULE | zone | TAB optionList? | PICTURE optionList?
     *           | (HAPLOGRAPHY | LACUNA) optionList?
     *           | MARGIN_NOTE optionList? '(' topitems ')'
     * </pre>
     * 
     * The final optSeparator is the one consumed by the last loop iteration,
     * when it isn't followed by an item.
     */
    private AstDocument parseMdcFile() throws MDCSyntaxError {
        List<AstTopItem> items = parseTopItems();
        if (!at(EOF)) {
            throw error("unexpected or unknown item.");
        }
        return new AstDocument(new AstTopItemList(items));
    }

    private List<AstTopItem> parseTopItems() throws MDCSyntaxError {
        List<AstTopItem> items = new ArrayList<>();
        while (true) {
            skipOptSeparator();
            AstTopItem item;
            switch (token.code()) {
                case TOGGLE:
                    item = new AstToggle((ToggleType) token.value());
                    advance();
                    break;
                case START_HIEROGLYPHS:
                    item = new AstStartHieroglyphicText();
                    advance();
                    break;
                case TEXT:
                    item = buildText((AlphabeticText) token.value());
                    advance();
                    break;
                case TEXT_SUPER:
                    item = new AstSuperscript((String) token.value());
                    advance();
                    break;
                case LINE_END: {
                    int skip = (Integer) token.value();
                    advance();
                    item = new AstLineBreak(skip, parseOptOptionList());
                    break;
                }
                case PAGE_END:
                    advance();
                    item = new AstPageBreak(parseOptOptionList());
                    break;
                case ABSOLUTE_TAB:
                    item = new AstAbsoluteTab((Integer) token.value());
                    advance();
                    break;
                case HRULE: {
                    HRule rule = (HRule) token.value();
                    item = new AstHRule(rule.type(), rule.start(), rule.end());
                    advance();
                    break;
                }
                case ZONE:
                    item = parseZone();
                    break;
                case MARGIN_NOTE:
                    item = parseMarginNote();
                    break;
                case PICTURE:
                    advance();
                    item = new AstPicture(parseOptOptionList());
                    break;
                case TAB:
                    advance();
                    item = new AstTab(parseOptOptionList());
                    break;
                case HAPLOGRAPHY:
                    item = parseRunningAnnotation(RunningAnnotationKind.HAPLOGRAPHY);
                    break;
                case LACUNA:
                    item = parseRunningAnnotation(RunningAnnotationKind.LACUNA);
                    break;
                default:
                    if (atCadratStart()) {
                        item = parseCadratWithShading();
                    } else {
                        item = null;
                    }
            }
            if (item == null) {
                break;
            }
            items.add(item);
        }
        return items;
    }

    /// `%haplography[...]`, `%lacuna[...]`, or the legacy `^-..-^` and `?-..-?`.
    ///
    /// The lexer gives the size of a legacy form as the value of its symbol,
    /// which is then turned into the option `size=N`, as if it had been written
    /// `%haplography[size=N]` (and no option list is read after it).
    ///
    /// ```
    /// runningAnnotation ::= (HAPLOGRAPHY | LACUNA) optionList?
    /// ```
    private AstRunningAnnotation parseRunningAnnotation(RunningAnnotationKind kind) throws MDCSyntaxError {
        Object size = token.value();
        advance();
        if (size instanceof Integer n) {
            return new AstRunningAnnotation(kind, AstOptionList.of(AstOption.of("size", n.intValue())));
        }
        return new AstRunningAnnotation(kind, parseOptOptionList());
    }

    /// ```
    /// optSeparator ::= ε | SEPARATOR
    /// ```
    /// 
    private void skipOptSeparator() {
        if (at(SEPARATOR)) {
            advance();
        }
    }

    private static AstAlphabeticText buildText(AlphabeticText text) {
        return new AstAlphabeticText(text.code(), text.text());
    }

    /**
     * <pre>
     * zoneStart ::= ZONE optionList? '(' topitems ')'
     * </pre>
     */
    private AstZone parseZone() throws MDCSyntaxError {
        expect(ZONE, "zone");
        AstOptionList options = AstOptionList.of();
        if (at(OPEN_BRACE)) {
            options = parseOptionList();
        }
        expect(LPAREN, "'('");
        List<AstTopItem> items = parseTopItems();
        expect(RPAREN, "')'");
        return new AstZone(options, items);
    }

    /// ```
    /// marginNote ::= MARGIN_NOTE optionList? '(' topitems ')'
    /// ```
    private AstMarginNote parseMarginNote() throws MDCSyntaxError {
        expect(MARGIN_NOTE, "marginNote");
        AstOptionList options = parseOptOptionList();
        expect(LPAREN, "'('");
        List<AstTopItem> items = parseTopItems();
        expect(RPAREN, "')'");
        return new AstMarginNote(options, items);
    }

    /// An option list if there is one here, else an empty one.
    private AstOptionList parseOptOptionList() throws MDCSyntaxError {
        return at(OPEN_BRACE) ? parseOptionList() : AstOptionList.of();
    }

    /**
     * <pre>
     * optionList ::= OPENBRACE options CLOSEBRACE
     * options ::= option | options COMMA option
     * option ::= IDENTIFIER | IDENTIFIER EQUAL IDENTIFIER | IDENTIFIER EQUAL INTEGER
     * </pre>
     */
    private AstOptionList parseOptionList() throws MDCSyntaxError {
        expect(OPEN_BRACE, "'['");
        List<AstOption> options = new ArrayList<>();
        while (true) {
            String name = (String) expect(IDENTIFIER, "option name");
            if (at(EQUAL)) {
                advance();
                if (at(IDENTIFIER)) {
                    options.add(AstOption.of(name, (String) token.value()));
                } else if (at(INTEGER)) {
                    options.add(AstOption.of(name, (Integer) token.value()));
                } else {
                    throw error("expected option value");
                }
                advance();
            } else {
                options.add(AstOption.flag(name));
            }
            if (!at(COMMA)) {
                break;
            }
            advance();
        }
        expect(CLOSE_BRACE, "']'");
        return AstOptionList.of(options.toArray(new AstOption[0]));
    }

    // ------------------------------------------------------------------
    // Cadrats
    // ------------------------------------------------------------------

    /**
     * <pre>
     * cadrat optShading
     * optShading ::= ε | SHADING
     * </pre>
     */
    private AstCadrat parseCadratWithShading() throws MDCSyntaxError {
        AstCadrat.Builder builder = AstCadrat.builder();
        parseCadrat(builder);
        if (at(SHADING)) {
            builder.shading(parseShadingDigits((String) token.value()));
            advance();
        }
        return builder.build();
    }

    /**
     * <pre>
     * cadrat ::= verticalStack
     *          | CADRAT BPAR verticalStack EPAR
     *          | CADRAT optionList BPAR verticalStack EPAR
     * </pre>
     */
    private void parseCadrat(AstCadrat.Builder builder) throws MDCSyntaxError {
        if (at(QUADRAT)) {
            advance();
            if (at(OPEN_BRACE)) {
                builder.options(parseOptionList());
            }
            expect(LPAREN, "'('");
            parseVerticalStack(builder);
            expect(RPAREN, "')'");
        } else {
            parseVerticalStack(builder);
        }
    }

    /**
     * <pre>
     * verticalStack ::= horizontalList | verticalStack COLON horizontalList
     * </pre>
     */
    private void parseVerticalStack(AstCadrat.Builder builder) throws MDCSyntaxError {
        builder.hBox(parseHorizontalList());
        while (at(COLON)) {
            advance();
            builder.hBox(parseHorizontalList());
        }
    }

    /**
     * <pre>
     * horizontalList ::= horizontalListElement | horizontalList STAR horizontalListElement
     * </pre>
     */
    private AstHBox parseHorizontalList() throws MDCSyntaxError {
        List<AstHorizontalListElement> elements = new ArrayList<>();
        elements.add(parseHorizontalListElement());
        while (at(STAR)) {
            advance();
            elements.add(parseHorizontalListElement());
        }
        return AstHBox.of(elements.toArray(new AstHorizontalListElement[0]));
    }

    /**
     * <pre>
     * horizontalListElement ::= complexLigature | innerGroup | cartouche
     * complexLigature ::= innerGroup LIGBEFORE hieroglyph LIGAFTER innerGroup
     *                   | innerGroup LIGBEFORE hieroglyph
     *                   | hieroglyph LIGAFTER innerGroup
     * </pre>
     * 
     * A leading hieroglyph is parsed first; the next token then tells which
     * construct it starts.
     */
    private AstHorizontalListElement parseHorizontalListElement() throws MDCSyntaxError {
        if (at(BEGIN_CARTOUCHE) || at(BEGIN_OLD_CARTOUCHE)) {
            return parseCartouche();
        }
        AstInnerGroup first;
        if (atHieroglyphStart()) {
            AstHieroglyph h = parseHieroglyph();
            if (at(LIG_AFTER)) {
                advance();
                return new AstComplexLigature(null, h, parseInnerGroup());
            }
            first = continueInnerGroup(h);
        } else {
            first = parseInnerGroup();
        }
        if (at(LIG_BEFORE)) {
            advance();
            AstHieroglyph middle = parseHieroglyph();
            AstInnerGroup after = null;
            if (at(LIG_AFTER)) {
                advance();
                after = parseInnerGroup();
            }
            return new AstComplexLigature(first, middle, after);
        }
        return first;
    }

    ///
    /// ```yacc
    /// innerGroup ::= ligature | hieroglyph | overwrite | philology
    /// | subgroup | absoluteGroup | insert | stack | kerning
    /// ```
    private AstInnerGroup parseInnerGroup() throws MDCSyntaxError {
        if (atHieroglyphStart()) {
            return continueInnerGroup(parseHieroglyph());
        } else if (at(BEGIN_PHIL)) {
            return parsePhilology();
        } else if (at(LPAREN)) {
            return parseSubgroup();
        } else if (at(INSERT)) {
            return parseInsert();
        } else if (at(STACK)) {
            return parseStack();
        } else if (at(HKERN) || at(VKERN)) {
            return parseKerning();
        } else {
            throw error("unexpected or unknown item.");
        }
    }

    /// An insert.
    /// ```yacc
    /// insert ::= INSERT optionList '(' basicitems ',' basicitems ')'
    /// ```
    /// Both elements can be any group, so that insertions can be nested.
    /// The `target` option (1 or 2, 1 by default) tells which of them is the target.
    ///
    private AstInsert parseInsert() throws MDCSyntaxError {
        expect(MdcSymbolCode.INSERT, "insert");
        // Mandatory option list.
        AstOptionList options = parseOptionList();
        // Extract "dir" (mandatory):
        String dir = options.getString("dir", null);
        if (dir == null) {
            throw error("insert: missing 'dir' option");
        }
        // Map dir to InsertionDirection:
        InsertionDirection direction = InsertionDirection.fromCode(dir);
        if (direction == null) {
            throw error("insert: unknown 'dir' option value: " + dir);
        }
        int target = options.getInt("target", 1);
        if (target != 1 && target != 2) {
            throw error("insert: 'target' option should be 1 or 2, not " + target);
        }
        expect(LPAREN, "'('");
        AstBasicItemList firstItems = parseBasicItems();
        expect(COMMA, "','");
        AstBasicItemList secondItems = parseBasicItems();
        expect(RPAREN, "')'");
        return new AstInsert(direction, target, options.without("dir").without("target"), firstItems, secondItems);
    }

    /// A stack: two groups drawn one over the other.
    /// ```yacc
    /// stack ::= STACK '(' basicitems ',' basicitems ')'
    /// ```
    /// Like `a##b` for signs, but both elements can be any group (including other stacks).
    private AstStack parseStack() throws MDCSyntaxError {
        expect(STACK, "stack");
        expect(LPAREN, "'('");
        AstBasicItemList firstItems = parseBasicItems();
        expect(COMMA, "','");
        AstBasicItemList secondItems = parseBasicItems();
        expect(RPAREN, "')'");
        return new AstStack(firstItems, secondItems);
    }

    /// A kerning operator.
    /// ```yacc
    /// kerning ::= (HKERN | VKERN) optionList?
    /// ```
    /// It is parsed as a group, so it can be found in a horizontal list (`p*%hkern*q`),
    /// alone in a line of a cadrat (`p:%vkern:q`), or alone in a cadrat (`p-%hkern-q`).
    private AstKerning parseKerning() throws MDCSyntaxError {
        KerningAxis axis = at(HKERN) ? KerningAxis.HORIZONTAL
                : KerningAxis.VERTICAL;
        advance();
        AstOptionList options = AstOptionList.of();
        if (at(OPEN_BRACE)) {
            options = parseOptionList();
        }
        return new AstKerning(axis, options);
    }

    /**
     * The inner groups which start with a hieroglyph, once it has been read.
     * 
     * <pre>
     * ligature ::= hieroglyph (AMP hieroglyph)+
     * absoluteGroup ::= hieroglyph (DOUBLEAMP hieroglyph)+
     * overwrite ::= hieroglyph OVERWRITE hieroglyph
     * </pre>
     */
    private AstInnerGroup continueInnerGroup(AstHieroglyph first) throws MDCSyntaxError {
        switch (token.code()) {
            case AMP: {
                List<AstHieroglyph> signs = new ArrayList<>();
                signs.add(first);
                while (at(AMP)) {
                    advance();
                    signs.add(parseHieroglyph());
                }
                return AstLigature.of(signs.toArray(new AstHieroglyph[0]));
            }
            case DOUBLE_AMP: {
                List<AstHieroglyph> signs = new ArrayList<>();
                signs.add(first);
                while (at(DOUBLE_AMP)) {
                    advance();
                    signs.add(parseHieroglyph());
                }
                return AstAbsoluteGroup.of(signs.toArray(new AstHieroglyph[0]));
            }
            case OVERWRITE:
                advance();
                return new AstOverwrite(first, parseHieroglyph());
            default:
                return first;
        }
    }

    /**
     * <pre>
     * philology ::= BEGINPHIL basicitems optSeparator ENDPHIL
     * </pre>
     */
    private AstPhilology parsePhilology() throws MDCSyntaxError {
        PhilologyKind opening = (PhilologyKind) expect(BEGIN_PHIL, "philology start");
        AstBasicItemList content = parseBasicItems();
        PhilologyKind closing = (PhilologyKind) expect(END_PHIL, "philology end");
        return new AstPhilology(opening, closing, content);
    }

    /**
     * <pre>
     * subgroup ::= BPAR basicitems optSeparator EPAR
     * </pre>
     */
    private AstSubCadrat parseSubgroup() throws MDCSyntaxError {
        expect(LPAREN, "'('");
        AstBasicItemList content = parseBasicItems();
        expect(RPAREN, "')'");
        return new AstSubCadrat(content);
    }

    /**
     * <pre>
     * cartouche ::= BEGINCARTOUCHE basicitems optSeparator ENDCARTOUCHE optOptionList modifiers
     *             | BEGINOLDCARTOUCHE basicitems optSeparator ENDCARTOUCHE optOptionList
     * </pre>
     * 
     * The modifiers after a cartouche are parsed, but not kept. The option
     * list (e.g. {@code [fill]}) is kept. Note that the plain {@code <-...->}
     * is lexed as an "old" cartouche.
     */
    private AstCartouche parseCartouche() throws MDCSyntaxError {
        if (at(BEGIN_CARTOUCHE)) {
            Cartouche start = (Cartouche) token.value();
            advance();
            AstBasicItemList content = parseBasicItems();
            Cartouche end = (Cartouche) expect(END_CARTOUCHE, "end of cartouche");
            AstOptionList options = parseOptOptionList();
            parseModifiers();
            return new AstCartouche(CartoucheType.forCode(start.type()),
                    CartouchePart.forDigit(start.part()), CartouchePart.forDigit(end.part()), content, options);
        } else {
            OldCartoucheStart start = (OldCartoucheStart) expect(BEGIN_OLD_CARTOUCHE, "cartouche");
            AstBasicItemList content = parseBasicItems();
            expect(END_CARTOUCHE, "end of cartouche");
            AstOptionList options = parseOptOptionList();
            CartouchePart leftPart;
            CartouchePart rightPart;
            switch (Character.toLowerCase(start.part())) {
                case 'b':
                    leftPart = CartouchePart.FIRST;
                    rightPart = CartouchePart.NONE;
                    break;
                case 'm':
                    leftPart = CartouchePart.NONE;
                    rightPart = CartouchePart.NONE;
                    break;
                case 'e':
                    leftPart = CartouchePart.NONE;
                    rightPart = CartouchePart.SECOND;
                    break;
                case 'a':
                default:
                    leftPart = CartouchePart.FIRST;
                    rightPart = CartouchePart.SECOND;
            }
            return new AstCartouche(CartoucheType.forCode(start.code()), leftPart, rightPart, content, options);
        }
    }

    /**
     * <pre>
     * basicitems ::= ε | basicitems optSeparator basicitem
     * basicitem ::= cadrat optShading | TEXT | STARTHIEROGLYPHS | TOGGLE
     * </pre>
     * 
     * Also consumes the optSeparator which follows basicitems in all rules
     * using it.
     */
    private AstBasicItemList parseBasicItems() throws MDCSyntaxError {
        List<AstBasicItem> items = new ArrayList<>();
        while (true) {
            skipOptSeparator();
            if (at(TEXT)) {
                items.add(buildText((AlphabeticText) token.value()));
                advance();
            } else if (at(START_HIEROGLYPHS)) {
                items.add(new AstStartHieroglyphicText());
                advance();
            } else if (at(TOGGLE)) {
                items.add(new AstToggle((ToggleType) token.value()));
                advance();
            } else if (atCadratStart()) {
                items.add(parseCadratWithShading());
            } else {
                break;
            }
        }
        return new AstBasicItemList(items);
    }

    // ------------------------------------------------------------------
    // Signs
    // ------------------------------------------------------------------

    /**
     * <pre>
     * hieroglyph ::= optGrammar HIEROGLYPH modifiers optPos optWordEnd
     * optGrammar ::= ε | GRAMMAR
     * optPos ::= ε | DOUBLELEFTCURLY INTEGER COMMA INTEGER COMMA INTEGER DOUBLERIGHTCURLY
     * optWordEnd ::= ε | WORDEND | SENTENCEEND
     * </pre>
     */
    private AstHieroglyph parseHieroglyph() throws MDCSyntaxError {
        boolean isGrammar = false;
        if (at(GRAMMAR)) {
            isGrammar = true;
            advance();
        }
        MdcSign sign = (MdcSign) expect(HIEROGLYPH, "sign code");
        AstModifierList modifiers = parseModifiers();
        // Default position.
        int x = 0;
        int y = 0;
        int scale = 100;
        if (at(DOUBLE_LEFT_CURLY)) {
            advance();
            x = (Integer) expect(INTEGER, "integer");
            expect(COMMA, "','");
            y = (Integer) expect(INTEGER, "integer");
            expect(COMMA, "','");
            scale = (Integer) expect(INTEGER, "integer");
            expect(DOUBLE_RIGHT_CURLY, "'}}'");
        }
        WordEnding endingCode = WordEnding.NONE;
        if (at(WORD_END)) {
            endingCode = WordEnding.WORD_END;
            advance();
        } else if (at(SENTENCE_END)) {
            endingCode = WordEnding.SENTENCE_END;
            advance();
        }
        return new AstHieroglyph(isGrammar, sign.subtype(), sign.text(), modifiers, endingCode, x, y,
                scale);
    }

    /**
     * <pre>
     * modifiers ::= ε | modifiers MODIFIER
     * </pre>
     */
    private AstModifierList parseModifiers() {
        List<AstModifier> modifiers = new ArrayList<>();
        while (at(MODIFIER)) {
            Modifier modifier = (Modifier) token.value();
            modifiers.add(new AstModifier(modifier.name(), modifier.value()));
            advance();
        }
        return AstModifierList.of(modifiers.toArray(new AstModifier[0]));
    }

    /**
     * Decodes a shading marker's digits (e.g. {@code "1234"} from
     * {@code "#1234"}) into an or-combination of the
     * {@code jsesh.model.ShadingCode}
     * bits ({@code TOP_START=1, TOP_END=2, BOTTOM_START=4, BOTTOM_END=8}).
     * Kept as a local copy rather than a call into {@code jsesh.model}:
     * {@code jsesh.parser} does not depend on the model (see
     * {@code 00_Documents/documentation/jsesh-package-dependencies.md}).
     */
    private static int parseShadingDigits(String digits) {
        int sh = 0;
        for (int i = 0; i < digits.length(); i++) {
            switch (digits.charAt(i)) {
                case '1' -> sh |= 1;
                case '2' -> sh |= 2;
                case '3' -> sh |= 4;
                case '4' -> sh |= 8;
                default -> {
                }
            }
        }
        return sh;
    }
}

/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.parser.lexer;

import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.anyCharacter;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.character;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.characterRange;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.difference;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.literal;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.noneOf;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.oneOf;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.oneOrMore;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.optional;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.repeat;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.sequence;
import static org.qenherkhopeshef.mdwlexer.ExpressionBuilder.union;

import java.io.Reader;

import org.qenherkhopeshef.mdwlexer.Expression;
import org.qenherkhopeshef.mdwlexer.Lexicon;
import org.qenherkhopeshef.mdwlexer.LexiconBuilder;

/// Immutable, compiled lexicon for the Manuel de Codage syntax.
///
/// This class is a **Singleton** : use [#instance()] to get the shared instance, 
/// and [#newLexer(String)] or [#newLexer(Reader)] to create a new stateful lexer scanning some input.
/// 
/// The grammar has two lexical states, the initial one ([Lexicon#INITIAL_STATE])
/// and [#PROPERTIES], used inside `[...]` and `{{...}}` so that numbers and identifiers are
/// read as property values. Both are states of one [Lexicon]; the switches between them are
/// declared on the rules for `[`, `{{`, `]` and `}}`.
///
/// The initial state disables automatic whitespace skipping
/// ([LexiconBuilder#noWhitespaceSkipping()]): there, runs of whitespace are themselves
/// meaningful tokens (see [MdcTokenType#WORD_END_CANDIDATE]). In [#PROPERTIES], whitespace is
/// mere layout, and is skipped.
///
/// A handful of rules are genuinely ambiguous with another rule on an
/// equal-length match; where that happens it's called out below, next to the rule it resolves
/// against. Every other ordering choice here is inherited for free from [MdcTokenType]'s
/// declaration order and doesn't need to be justified rule by rule.
///
/// Compiling every rule into its DFA is pure and only needs doing once, so [#instance()] hands
/// out one shared, immutable instance. Use [#newLexer(String)] or [#newLexer(Reader)] to start
/// scanning actual input with it.
public final class MdcLexicon {
    // ---- Character classes shared by several rules

    private static final Expression DIGIT = characterRange('0', '9');
    private static final Expression INTEGER = oneOrMore(DIGIT);
    /// `TRUESPACE=([ \t\n\015_])`; `\015` is octal for CR.
    private static final Expression TRUESPACE = oneOf(" \t\n\r_");
    /// `ESPSO=([ \t\n\015_-]*)`: zero or more of [#TRUESPACE] or `-`.
    private static final Expression ESPSO = repeat(union(TRUESPACE, character('-')));
    private static final Expression UPPER = characterRange('A', 'Z');
    private static final Expression LOWER = characterRange('a', 'z');

    // Must come after the character-class constants above: building the lexicons reads them.
    private static final MdcLexicon INSTANCE = new MdcLexicon(build());

    /// The lexical state for property lists, inside `[...]` and `{{...}}`.
    public static final String PROPERTIES = "PROPERTIES";

    private final Lexicon<MdcTokenType> lexicon;

    private MdcLexicon(Lexicon<MdcTokenType> lexicon) {
        this.lexicon = lexicon;
    }

    /// The shared, immutable MDC lexicon.
    public static MdcLexicon instance() {
        return INSTANCE;
    }

    /// Creates a new stateful lexer scanning `source`.
    public MdcLexer newLexer(String source) {
        return new MdcLexer(this, source);
    }

    /// Creates a new stateful lexer scanning `reader`.
    public MdcLexer newLexer(Reader reader) {
        return new MdcLexer(this, reader);
    }

    /// The underlying two-state lexicon, which raw [MdcTokenType] tokens can be scanned with directly.
    public Lexicon<MdcTokenType> lexicon() {
        return lexicon;
    }

    private static Lexicon<MdcTokenType> build() {
        return LexiconBuilder.<MdcTokenType>newBuilder()
                .noWhitespaceSkipping()
                .rule(MdcTokenType.PAGE_END, sequence(literal("!!"), ESPSO))
                .rule(MdcTokenType.LINE_END, lineEnd())
                .rule(MdcTokenType.ABSOLUTE_TAB, sequence(character('?'), INTEGER))
                .rule(MdcTokenType.HRULE_THIN, hrule('l'))
                .rule(MdcTokenType.HRULE_WIDE, hrule('L'))
                .rule(MdcTokenType.ALPHABETIC_TEXT, alphabeticText())
                .rule(MdcTokenType.ZONE, literal("%zone"))
                .rule(MdcTokenType.MARGIN_NOTE, literal("%inmargin"))
                .rule(MdcTokenType.PICTURE, literal("%picture"))
                .rule(MdcTokenType.TAB, literal("%tab"))
                .rule(MdcTokenType.QUADRAT, literal("%quadrat"))
                .rule(MdcTokenType.INSERT, literal("%insert"))
                .rule(MdcTokenType.STACK, literal("%stack"))
                .rule(MdcTokenType.HKERN, literal("%hkern"))
                .rule(MdcTokenType.VKERN, literal("%vkern"))
                .rule(MdcTokenType.HAPLOGRAPHY, literal("%haplography"))
                .rule(MdcTokenType.LACUNA, literal("%lacuna"))
                // Longer than the one-character toggles "^" and "?", so they win on length.
                .rule(MdcTokenType.RUNNING_HAPLOGRAPHY, runningLine('^'))
                .rule(MdcTokenType.RUNNING_LACUNA, runningLine('?'))
                .rule(MdcTokenType.START_HIEROGLYPHS, literal("+s"))
                .rule(MdcTokenType.TEXT_SUPER, superscript())
                .rule(MdcTokenType.WORD_END_CANDIDATE, TRUESPACE)
                .rule(MdcTokenType.SENTENCE_END_CANDIDATE, oneOrMore(sequence(TRUESPACE, TRUESPACE)))
                .rule(MdcTokenType.SEPARATOR, sequence(character('-'), repeat(union(TRUESPACE, character('-')))))
                .rule(MdcTokenType.SHADING_TOGGLE_LITERAL, union(literal("-#-"), literal("-#")))
                // Ambiguous with HASH_ALONE and SHADING on a bare "#-space"-less prefix? No: both
                // alternatives here need a second character ('-' or ' '), so they never tie with
                // HASH_ALONE/SHADING's bare "#" match; declared before SHADING regardless.
                .rule(MdcTokenType.HASH_DASH_OR_SPACES, union(literal("#-"), sequence(character('#'), oneOrMore(character(' ')))))
                // Ties with SHADING on a bare "#" (both match length 1: HASH_ALONE always, SHADING
                // when no 1-4 digit follows). Declared first, so a bare "#"
                // resolves to HASH_ALONE.
                .rule(MdcTokenType.HASH_ALONE, character('#'))
                .rule(MdcTokenType.SHADING_ON, sequence(optional(character('-')), literal("#b")))
                .rule(MdcTokenType.SHADING_OFF, sequence(optional(character('-')), literal("#e")))
                .rule(MdcTokenType.TOGGLE_RED, literal("$r"))
                .rule(MdcTokenType.TOGGLE_BLACK, literal("$b"))
                .rule(MdcTokenType.TOGGLE_LACUNA, character('?'))
                .rule(MdcTokenType.TOGGLE_LINE_LACUNA, literal("??"))
                .rule(MdcTokenType.TOGGLE_OMIT, character('^'))
                .rule(MdcTokenType.TOGGLE_BLACK_RED, character('$'))
                .rule(MdcTokenType.SHADING, shadingDigits())
                .rule(MdcTokenType.COLON, character(':'))
                .rule(MdcTokenType.STAR, character('*'))
                .rule(MdcTokenType.OPEN_BRACE, character('['), PROPERTIES)
                .rule(MdcTokenType.OLD_CARTOUCHE_PLAIN, character('<'))
                .rule(MdcTokenType.OLD_CARTOUCHE_TYPED_PART, sequence(character('<'), oneOf("SFH"), oneOf("bme")))
                .rule(MdcTokenType.OLD_CARTOUCHE_TYPED, sequence(character('<'), oneOf("SFHG")))
                .rule(MdcTokenType.OLD_CARTOUCHE_PART, sequence(character('<'), oneOf("bme")))
                .rule(MdcTokenType.CARTOUCHE_START_TYPED_PART, sequence(character('<'), oneOf("sfhg"), oneOf("0123")))
                .rule(MdcTokenType.CARTOUCHE_START_TYPED, sequence(character('<'), oneOf("sfhg")))
                .rule(MdcTokenType.CARTOUCHE_START_PART, sequence(character('<'), oneOf("012")))
                .rule(MdcTokenType.CARTOUCHE_END_DEFAULT, character('>'))
                .rule(MdcTokenType.CARTOUCHE_END_TYPED_PART, sequence(oneOf("sfhg"), oneOf("0123"), character('>')))
                .rule(MdcTokenType.CARTOUCHE_END_TYPED, sequence(oneOf("sfhg"), character('>')))
                .rule(MdcTokenType.CARTOUCHE_END_PART, sequence(oneOf("012"), character('>')))
                .rule(MdcTokenType.PHIL_ERASED_SIGNS_BEGIN, literal("[["))
                .rule(MdcTokenType.PHIL_EDITOR_SUPERFLUOUS_BEGIN, literal("[{"))
                .rule(MdcTokenType.PHIL_PREVIOUSLY_READABLE_BEGIN, literal("[\""))
                .rule(MdcTokenType.PHIL_SCRIBE_ADDITION_BEGIN, literal("['"))
                .rule(MdcTokenType.PHIL_EDITOR_ADDITION_BEGIN, literal("[&"))
                .rule(MdcTokenType.PHIL_ERASED_SIGNS_END, literal("]]"))
                .rule(MdcTokenType.PHIL_EDITOR_SUPERFLUOUS_END, literal("}]"))
                .rule(MdcTokenType.PHIL_PREVIOUSLY_READABLE_END, literal("\"]"))
                .rule(MdcTokenType.PHIL_SCRIBE_ADDITION_END, literal("']"))
                .rule(MdcTokenType.PHIL_EDITOR_ADDITION_END, literal("&]"))
                .rule(MdcTokenType.PHIL_MINOR_ADDITION_END, literal(")]"))
                .rule(MdcTokenType.PHIL_MINOR_ADDITION_BEGIN, literal("[("))
                .rule(MdcTokenType.PHIL_DUBIOUS_END, literal("?]"))
                .rule(MdcTokenType.PHIL_DUBIOUS_BEGIN, literal("[?"))
                .rule(MdcTokenType.LPAREN, character('('))
                .rule(MdcTokenType.RPAREN, character(')'))
                .rule(MdcTokenType.OVERWRITE_DOUBLE_HASH, literal("##"))
                .rule(MdcTokenType.AMP, character('&'))
                .rule(MdcTokenType.GRAMMAR_EQUALS, character('='))
                .rule(MdcTokenType.MODIFIER_QUESTION, literal("\\?"))
                // Ties with MODIFIER_GENERIC on e.g. "\R" alone (both length 2). Declared first.
                .rule(MdcTokenType.MODIFIER_R, modifierR())
                .rule(MdcTokenType.MODIFIER_GENERIC, sequence(character('\\'), repeat(union(UPPER, LOWER)), repeat(DIGIT)))
                .rule(MdcTokenType.SIGN_BACKTICK, character('`'))
                .rule(MdcTokenType.SIGN_RED_POINT, character('o'))
                .rule(MdcTokenType.SIGN_BLACK_POINT, character('O'))
                .rule(MdcTokenType.SIGN_SMALL_TEXT, smallText())
                .rule(MdcTokenType.SIGN_CODE, signCode())
                .rule(MdcTokenType.SIGN_HALF_SPACE, character('.'))
                .rule(MdcTokenType.SIGN_FULL_SPACE, literal(".."))
                .rule(MdcTokenType.SIGN_FULL_SHADE, literal("//"))
                .rule(MdcTokenType.SIGN_VERTICAL_SHADE, literal("v/"))
                .rule(MdcTokenType.SIGN_QUARTER_SHADE, character('/'))
                .rule(MdcTokenType.SIGN_HORIZONTAL_SHADE, literal("h/"))
                .rule(MdcTokenType.DOUBLE_AMP, union(literal("&&"), literal("**")))
                .rule(MdcTokenType.LIG_AFTER, literal("&&&"))
                .rule(MdcTokenType.LIG_BEFORE, union(literal("^^^"), literal("^^")))
                .rule(MdcTokenType.DOUBLE_LEFT_CURLY, literal("{{"), PROPERTIES)
                .rule(MdcTokenType.UNKNOWN, anyCharacter())
                .rule(MdcTokenType.COMMA, character(',')) 
                .state(PROPERTIES)
                .skipWhitespace(oneOf(" \t\n\r"))
                .rule(MdcTokenType.DOUBLE_RIGHT_CURLY, literal("}}"), Lexicon.INITIAL_STATE)
                .rule(MdcTokenType.CLOSE_BRACE, character(']'), Lexicon.INITIAL_STATE)
                .rule(MdcTokenType.COMMA, character(','))
                .rule(MdcTokenType.EQUAL, character('='))
                .rule(MdcTokenType.PROPERTY_INTEGER, sequence(optional(character('-')), INTEGER))
                .rule(MdcTokenType.PROPERTY_IDENTIFIER, sequence(union(UPPER, LOWER, character('_')),
                        repeat(union(UPPER, LOWER, DIGIT, character('_')))))
                .rule(MdcTokenType.UNKNOWN, anyCharacter())
                .build();
    }

    /// `"!"("="{INTEGER}"%")?{ESPSO}`
    private static Expression lineEnd() {
        Expression percentage = sequence(character('='), INTEGER, character('%'));
        return sequence(character('!'), optional(percentage), ESPSO);
    }

    /// `"{" type {INTEGER} "," {INTEGER} "}"`
    private static Expression hrule(char type) {
        return sequence(character('{'), character(type), INTEGER, character(','), INTEGER, character('}'));
    }

    /// `mark "-" dots ("-" dots)* "-" mark`, where `dots` is `"."` or `".."`: the legacy
    /// running variant (`mark` is `^`) or running lacuna (`mark` is `?`), as in `^-..-..-^`.
    private static Expression runningLine(char mark) {
        Expression dots = union(literal(".."), character('.'));
        return sequence(character(mark), character('-'), dots,
                repeat(sequence(character('-'), dots)), character('-'), character(mark));
    }

    /// `"+"[a-rt-z+](\+|[^+]|"+"[^a-z+])*`
    private static Expression alphabeticText() {
        Expression startLetter = union(characterRange('a', 'r'), characterRange('t', 'z'), character('+'));
        Expression escapedPlus = literal("\\+");
        Expression notPlus = noneOf("+");
        Expression plusThenNotLowerOrPlus =
                sequence(character('+'), difference(anyCharacter(), union(LOWER, character('+'))));
        Expression body = repeat(union(escapedPlus, notPlus, plusThenNotLowerOrPlus));
        return sequence(character('+'), startLetter, body);
    }

    /// `\|([^-\\]|\\.)*\\?` (see [MdcTokenType#TEXT_SUPER]).
    ///
    /// A backslash always escapes the character after it, so `\-` is a literal hyphen and `\\`
    /// a literal backslash: `|a\\-` is the superscript `a\`, terminated by the final hyphen.
    /// The alternatives are mutually exclusive, so there is no ambiguity on `\\-`.
    private static Expression superscript() {
        Expression body = union(noneOf("-\\"), sequence(character('\\'), anyCharacter()));
        return sequence(character('|'), repeat(body), optional(character('\\')));
    }

    /// `"#""1"?"2"?"3"?"4"?`
    private static Expression shadingDigits() {
        return sequence(character('#'), optional(character('1')), optional(character('2')),
                optional(character('3')), optional(character('4')));
    }

    /// `\R"-"?[0-9]*` (see [MdcTokenType#MODIFIER_R]).
    private static Expression modifierR() {
        return sequence(literal("\\R"), optional(character('-')), repeat(DIGIT));
    }

    /// `\"([^\"\\\]]|\\.)*\"`
    private static Expression smallText() {
        Expression bodyChar = union(noneOf("\"\\]"), sequence(character('\\'), anyCharacter()));
        return sequence(character('"'), repeat(bodyChar), character('"'));
    }

    /// `(([A-Z]|"Aa")[0-9]+A*|[@a-zA-Z0-9]+|"@".)`
    private static Expression signCode() {
        Expression gardinerLike = sequence(union(UPPER, literal("Aa")), INTEGER, repeat(character('A')));
        Expression alphanumericRun = oneOrMore(union(character('@'), UPPER, LOWER, DIGIT));
        Expression escapedAny = sequence(character('@'), anyCharacter());
        return union(gardinerLike, alphanumericRun, escapedAny);
    }
}

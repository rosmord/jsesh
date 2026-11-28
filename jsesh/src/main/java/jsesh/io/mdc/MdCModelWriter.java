/*
 * Created on 1 oct. 2004 by rosmord
 * This code can be distributed under the Gnu Library Public Licence.
 **/
package jsesh.io.mdc;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;

import jsesh.model.tools.AlphabeticRuns;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;
import jsesh.model.constants.Dialect;
import jsesh.model.constants.LexicalSymbolsUtils;
import jsesh.sharedvocabulary.WordEnding;
import jsesh.signcodes.ManuelDeCodage;
import jsesh.model.AbsoluteGroup;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.BasicItemList;
import jsesh.model.Cadrat;
import jsesh.model.MdcComment;
import jsesh.model.Cartouche;
import jsesh.model.ComplexLigature;
import jsesh.model.HBox;
import jsesh.model.HRule;
import jsesh.model.Hieroglyph;
import jsesh.model.InnerGroup;
import jsesh.model.Ligature;
import jsesh.model.LineBreak;
import jsesh.model.LineEnd;
import jsesh.sharedvocabulary.LineAlignment;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElement;
import jsesh.model.ModelElementVisitor;
import jsesh.model.Modifier;
import jsesh.model.ModifiersList;
import jsesh.model.OptionsMap;
import jsesh.model.Insert;
import jsesh.model.Kerning;
import jsesh.model.Overwrite;
import jsesh.model.Picture;
import jsesh.model.PictureParameters;
import jsesh.model.Stack;
import jsesh.model.PageBreak;
import jsesh.model.Philology;
import jsesh.model.ShadingCode;
import jsesh.model.SubCadrat;
import jsesh.model.Superscript;
import jsesh.model.AbsoluteTab;
import jsesh.model.RunningAnnotation;
import jsesh.model.Tab;
import jsesh.model.TopItem;
import jsesh.model.HieroglyphicText;
import jsesh.model.TopItemState;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.model.ZoneParameters;
import jsesh.model.LayoutSetting;

/**
 * A MdCModelWriter knows how to write a MDCModel to a file, in the manuel de
 * codage encoding.
 * 
 * @author rosmord
 */

public class MdCModelWriter {
	private Writer out;
	private int startIndex;
	private int endIndex;
	private Dialect inDialect = Dialect.JSESH1;
	private Dialect outDialect = Dialect.JSESH1;
	private boolean normalized = false;

	public MdCModelWriter() {
		out = null;
	}

	public void write(String fileName, HieroglyphicText top) throws IOException {
		write(new File(fileName), top);
	}

	public void write(File f, HieroglyphicText top) throws IOException {
		if (f.getName().endsWith(".hie"))
			setOutDialect(Dialect.TKSESH);
		else if (f.getName().endsWith(".gly"))
			setOutDialect(Dialect.JSESH1);
		Writer w = new FileWriter(f);
		write(w, top);
		w.close();
	}

	/**
	 * Write the model to the writer.
	 * <p>
	 * Note that this method doesn't close the writer ! (thus one can write
	 * more than one model to a stream). You should then call close
	 * explicitely. An easier alternative is to call write(File, top) or
	 * write(String, top).
	 * 
	 * @param out
	 * @param top
	 */
	public void write(Writer out, HieroglyphicText top) {
		checkDialectCompatibility();
		write(out, top, new MDCPosition(0), top.getLastPosition());
	}

	private void checkDialectCompatibility() {
		if (!inDialect.equals(outDialect)) {
			if (outDialect.equals(Dialect.TKSESH)) {
				throw new MdcDialectConversionException("Can't convert from " + inDialect + " into " + outDialect);
			}
		}
	}

	/**
	 * Returns a MdC Representation for this object.
	 * 
	 * @param top the top item list for which we want a string representation.
	 * @return a Manuel de codage representation of the top item list.
	 */
	public String toMdC(HieroglyphicText top) {
		return toMdC(top, new MDCPosition(0), top.getLastPosition());
	}

	/// Returns a MdC Representation for the cadrats between positions start and
	/// end.
	///
	/// @param top the top item list for which we want a string
	///            representation.
	/// @param start the first position.
	/// @param end the last position.
	/// @return a Manuel de codage representation of the top item list.
	public String toMdC(HieroglyphicText top, MDCPosition start, MDCPosition end) {
		return toMdC(top, start, end, false);
	}

	/// Gets a MdC representation for the quadrats between start and end, with
	/// possible normalization.
	///
	/// @param top the top item list for which we want a string
	///            representation.
	/// @param start the first position.
	/// @param end the last position.
	/// @param normalized if true, phonetic codes will be replaced by their
	///                   Gardiner counterpart.
	/// @return a Manuel de codage representation of the top item list.
	public String toMdC(HieroglyphicText top, MDCPosition start, MDCPosition end, boolean normalized) {
		// As requested by the IFAO, we save the Manuel de codage content in
		// the picture as a comment.
		setNormalized(normalized);
		StringWriter comment = new StringWriter();
		write(comment, top, start, end);

		String mdcText = comment.toString();
		return mdcText;
	}

	/**
	 * Returns a MdC Representation for this object, with possible
	 * normalization.
	 *
	 * @param top        the top item list for which we want a string
	 *                   representation.
	 * @param normalized if true, phonetic codes will be replaced by their Gardiner
	 *                   counterpart.
	 * @return a Manuel de codage representation of the top item list.
	 */
	public String toMdC(HieroglyphicText top, boolean normalized) {
		return toMdC(top, new MDCPosition(0), top.getLastPosition(), normalized);
	}

	class ModelWriterAux implements ModelElementVisitor {

		/**
		 * avoid writing two minus signs after |....-
		 */
		boolean wantsMinus = true;

		private void write(String s) {
			try {
				out.write(s);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		private void write(char s) {
			try {
				out.write(s);
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		private void visitElementList(ModelElement elt, String separator) {
			int i = 0;
			while (i < elt.getNumberOfChildren()) {
				if (i > 0)
					write(separator);
				i = writeElementOrRun(elt, i, elt.getNumberOfChildren());
			}
		}

		/// Writes the child of `container` at `index`, or, if it's an alphabetic
		/// character, the whole run of text it starts (cut at `end`).
		///
		/// @return the index of the next child to write.
		private int writeElementOrRun(ModelElement container, int index, int end) {
			if (container.getChildAt(index) instanceof AlphabeticCharacter c) {
				int runEnd = Math.min(AlphabeticRuns.runEnd(container, index, true), end);
				writeTextBlock(c.getMdcScriptCode(), AlphabeticRuns.mdcText(container, index, runEnd));
				return runEnd;
			} else {
				container.getChildAt(index).accept(this);
				return index + 1;
			}
		}

		/// Writes `+` code text `+s`, escaping `\` and `+` in the text.
		private void writeTextBlock(char code, String text) {
			write("+" + code);
			write(text.replace("\\", "\\\\").replace("+", "\\+"));
			write("+s");
		}

		@Override
		public void visitAlphabeticCharacter(AlphabeticCharacter c) {
			// Normally written by runs (see writeElementOrRun); only used when
			// a lone character is visited directly.
			writeTextBlock(c.getMdcScriptCode(), c.getMdcText());
		}

		@Override
		public void visitComment(MdcComment c) {
			writeTextBlock('+', c.getText());
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see
		 * jsesh.model.ModelElementVisitor#visitBasicItemList(jsesh.model.BasicItemList)
		 */
		public void visitBasicItemList(BasicItemList l) {
			visitElementList(l, "-");
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitCadrat(jsesh.model.Cadrat)
		 */
		public void visitCadrat(Cadrat c) {
			// Useless sub-quadrats, as in i-(mn:n), are not written.
			c = c.withoutUselessSubCadrats().orElse(c);
			visitElementList(c, ":");
			write(ShadingCode.toString("#", c.getShading()));
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitCartouche(jsesh.model.Cartouche)
		 */
		public void visitCartouche(Cartouche c) {
			String cartoucheCode = "";
			String start;
			String end;
			if (c.getType() != CartoucheType.CARTOUCHE)
				cartoucheCode = "" + c.getType().code();
			if (c.getStartPart() == CartouchePart.FIRST && c.getEndPart() == CartouchePart.SECOND) {
				start = "<" + cartoucheCode.toUpperCase(Locale.ENGLISH) + "-";
				end = "->";
			} else {
				start = "<" + cartoucheCode + c.getStartPart().digit() + "-";
				end = "-" + cartoucheCode + c.getEndPart().digit() + ">";
			}
			write(start);
			c.getBasicItemList().accept(this);
			write(end);
			if (c.isFill()) {
				write("[fill]");
			}
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitHBox(jsesh.model.HBox)
		 */
		public void visitHBox(HBox b) {
			visitElementList(b, "*");
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitHieroglyph(jsesh.model.Hieroglyph)
		 */
		public void visitHieroglyph(Hieroglyph h) {
			boolean explicitPosition = false;
			if (h.isGrammar())
				write("=");
			// grammar
			// Well I would write something for SMALLTEXT, but it already works !
			String code;
			if (normalized)
				code = ManuelDeCodage.getInstance().getCanonicalCode(h.getCode()).code();
			else
				code = h.getCode();

			write(code);

			ModifiersList l = h.getModifiers();
			// Inversion
			if (l.isReversed())
				write("\\");

			// scaling
			// scaling will be written with the explicit positioning if
			// specified.
			if (h.getX() != 0 || h.getY() != 0)
				explicitPosition = true;
			if (!explicitPosition && l.getScale() != 100)
				write("\\" + l.getScale());
			// Rotation
			if (l.getAngle() != 0)
				write("\\R" + l.getAngle());
			visitModifierList(l);

			if (explicitPosition) {
				write("{{");
				write("" + h.getX() + "," + h.getY() + "," + l.getScale());
				write("}}");
			}
			// ending
			if (h.getEndingCode().equals(WordEnding.WORD_END)) {
				write("_");
			} else if (h.getEndingCode().equals(WordEnding.SENTENCE_END)) {
				write("__");
			}
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitHRule(jsesh.model.HRule)
		 */
		public void visitHRule(HRule h) {
			write("{");
			write(h.getType());
			write("" + h.getStartPos());
			write("," + h.getEndPos() + "}");
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitLigature(jsesh.model.Ligature)
		 */
		public void visitLigature(Ligature l) {
			visitElementList(l, "&");
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitModifier(jsesh.model.Modifier)
		 */
		public void visitModifier(Modifier mod) {
			write('\\');
			if (mod.getName() != null)
				write(mod.getName());
			if (mod.getValue() != null)
				write(mod.getValue().toString());

		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see
		 * jsesh.model.ModelElementVisitor#visitModifierList(jsesh.model.ModifiersList)
		 */
		public void visitModifierList(ModifiersList l) {
			for (int i = 0; i < l.getNumberOfChildren(); i++) {
				visitModifier(l.getModifierAt(i));
			}

		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitOverwrite(jsesh.model.Overwrite)
		 */
		public void visitOverwrite(Overwrite o) {
			o.getFirst().accept(this);
			write("##");
			o.getSecond().accept(this);
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitPhilology(jsesh.model.Philology)
		 */
		public void visitPhilology(Philology p) {
			String open = LexicalSymbolsUtils.getOpenCodeForPhilology(p
					.getType());
			String close = LexicalSymbolsUtils.getCloseCodeForPhilology(p
					.getType());
			if (outDialect.isEditorialMarksAsSign()) {
				write('(');
			}
			write(open);
			write('-');
			visitElementList(p, "-");
			write('-');
			write(close);
			if (outDialect.isEditorialMarksAsSign()) {
				write(')');
			}
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitSubCadrat(jsesh.model.SubCadrat)
		 */
		public void visitSubCadrat(SubCadrat c) {
			write("(");
			visitElementList(c, "-");
			write(")");

		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see
		 * jsesh.model.ModelElementVisitor#visitSuperScript(jsesh.model.Superscript)
		 */
		public void visitSuperScript(Superscript s) {
			String txt = s.getText();
			// protect txt :
			txt = txt.replaceAll("\\\\", "\\\\\\\\").replaceAll("-", "\\\\-");
			// done...
			write("|" + txt + "-");
			wantsMinus = false;
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitAbsoluteTab(jsesh.model.AbsoluteTab)
		 */
		public void visitAbsoluteTab(AbsoluteTab t) {
			write("?" + t.getStopPos());
		}

		/// Writes `%tab`, with the `n` and `align` options only when they
		/// are not the default ones.
		@Override
		public void visitTab(Tab t) {
			List<String> options = new ArrayList<>();
			if (t.hasExplicitIndex()) {
				options.add("n=" + t.getIndex());
			}
			if (t.getAlignment() != LineAlignment.START) {
				options.add("align=" + t.getAlignment().mdcName());
			}
			write("%tab");
			if (!options.isEmpty()) {
				write("[" + String.join(",", options) + "]");
			}
		}

		/// Writes `%haplography[size=200]` or `%lacuna[size=fill]`. The size is
		/// always written, to be explicit.
		@Override
		public void visitRunningAnnotation(RunningAnnotation a) {
			write("%" + a.getKind().mdcName() + "[size=" + (a.isFill() ? "fill" : a.getPercent()) + "]");
		}

		/**
		 * Writes the top item to the output. ABout toggles : HieroTeX won't
		 * like the way we deal with them, but then a) HieroTeX user know how
		 * to correct syntax errors ; and b) I will write a java port of
		 * hierotex anyway.
		 * 
		 * @param t
		 */
		public void visitHieroglyphicText(HieroglyphicText t) {
			writeSequence(t, startIndex, endIndex);
		}

		/// Writes the items of a text or of a zone between two gaps, with the
		/// toggles needed for their states. All toggles are closed at the
		/// end, so that a zone is self-contained.
		private void writeSequence(ModelElement t, int start, int end) {
			TopItemState state = new TopItemState();
			// Was the last opening red toggle closer than the last opening gray
			// toggle ?
			boolean redCloser = false;

			int i = start;
			while (i < end) {
				TopItem sub = (TopItem) t.getChildAt(i);
				TopItemState newState = sub.getState();

				if (i > start && wantsMinus)
					write('-');
				wantsMinus = true;
				// For reasons of compatibility with HieroTeX, we close all
				// toggles at line or page breaks. A zone has no state of its
				// own (its content has), so toggles are closed before it too.
				if (sub instanceof LineBreak || sub instanceof PageBreak || sub instanceof Zone)
					newState = new TopItemState();

				redCloser = fixToggles(state, newState, redCloser);

				// A run of text shares one state, so the toggles above hold for all of it.
				i = writeElementOrRun(t, i, end);
				state = newState;
			}
			fixToggles(state, new TopItemState(), redCloser);
		}

		/**
		 * Avoid toggle crossing.
		 * 
		 * @param state
		 * @param newState
		 * @param redCloser
		 * @return true if a red toggle was closer than a gray toggle.
		 *         TODO : perhaps move the whole "closer" business to fields of this
		 *         class.
		 */
		private boolean fixToggles(TopItemState state, TopItemState newState,
				boolean redCloser) {
			// see if a toggle is needed.
			// we don't want closing toggles to cross.

			if (newState.isRed() != state.isRed()
					|| newState.isShaded() != state.isShaded()) {
				boolean closeGray = !newState.isShaded() && state.isShaded();
				boolean openGray = newState.isShaded() && !state.isShaded();
				boolean closeRed = !newState.isRed() && state.isRed();
				boolean openRed = newState.isRed() && !state.isRed();

				// Close before opening :
				if (closeGray && closeRed) {
					if (redCloser) {
						write("$b-#e-");

					} else {
						write("#e-$b-");
					}
				} else if (closeGray) {
					// Avoid crossing :
					if (state.isRed() && redCloser) {
						write("$b-#e-$r-");
						redCloser = true;
					} else {
						write("#e-");
					}
				} else if (closeRed) {
					if (state.isShaded() && !redCloser) {
						write("#e-$b-#b-");
						redCloser = false;
					} else {
						write("$b-");
					}
				}

				// Note that we won't write #b or $r twice,
				// as $r, for instance, is only written when state.isRed(),
				// which means openRed is false !
				if (openGray) {
					write("#b-");
					redCloser = false;
				}

				if (openRed) {
					write("$r-");
					redCloser = true;
				}
			}
			return redCloser;
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitLineBreak(jsesh.model.LineBreak)
		 */
		public void visitLineBreak(LineBreak b) {
			write("!");
			if (b.getSpacing() != 100)
				write("=" + b.getSpacing() + "%");
			writeAlignment(b);
			write("\n");
			wantsMinus = false;
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitPageBreak(jsesh.model.PageBreak)
		 */
		public void visitPageBreak(PageBreak b) {
			write("!!");
			writeAlignment(b);
			write("\n");
			wantsMinus = false;
		}

		/// Writes the `[align=...]` option of a line or page break, unless the
		/// alignment is the default one.
		private void writeAlignment(LineEnd end) {
			if (end.getAlignment() != LineAlignment.START) {
				write("[align=" + end.getAlignment().mdcName() + "]");
			}
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see
		 * jsesh.model.ModelElementVisitor#visitAbsoluteGroup(jsesh.model.AbsoluteGroup)
		 */
		public void visitAbsoluteGroup(AbsoluteGroup g) {
			// TODO : generate "&&" if the correct option is selected.
			// visitElementList(g, "&&");
			visitElementList(g, "**");
		}

		/// Writes `%zone[options](content)`, with only the options which are
		/// set.
		@Override
		public void visitZone(Zone zone) {
			ZoneParameters p = zone.getParameters();
			List<String> options = new ArrayList<>();
			if (p.free()) {
				options.add("layout=free");
			}
			for (Map.Entry<LayoutSetting, Object> e : p.settings().asMap().entrySet()) {
				LayoutSetting setting = e.getKey();
				// The lexer only reads integer option values.
				Object value = setting.kind() == LayoutSetting.Kind.LENGTH
						? (double) Math.round((Double) e.getValue())
						: e.getValue();
				options.add(setting.settingName() + "=" + setting.format(value));
			}
			addLengthOption(options, "scale", p.scale());
			addLengthOption(options, "width", p.width());
			addLengthOption(options, "height", p.height());
			addLengthOption(options, "tabgap", p.tabGap());
			addLengthOption(options, "separator", p.separator());
			if (p.frame()) {
				options.add("frame");
			}
			if (p.fill()) {
				options.add("fill=yes");
			}
			if (isInFreeZone(zone)) {
				addLengthOption(options, "x", p.x());
				addLengthOption(options, "y", p.y());
			}
			write("%zone");
			if (!options.isEmpty()) {
				write("[" + String.join(",", options) + "]");
			}
			write("(");
			zone.getContent().accept(this);
			write(")");
			wantsMinus = true;
		}

		private void addLengthOption(List<String> options, String name, int value) {
			if (value != ZoneParameters.UNSET) {
				options.add(name + "=" + value);
			}
		}

		/// Is an item placed directly in a free zone (where it has a
		/// position)?
		private boolean isInFreeZone(TopItem item) {
			return item.getParent() instanceof ZoneContent c && c.isFree();
		}

		/// Writes `%picture[ref=pic1,x=..,y=..,width=..,height=..]`. The
		/// position is only written in a free zone, and the lengths only when
		/// they are set.
		@Override
		public void visitPicture(Picture picture) {
			PictureParameters p = picture.getParameters();
			List<String> options = new ArrayList<>();
			if (!p.ref().isEmpty()) {
				options.add("ref=" + p.ref());
			}
			if (isInFreeZone(picture)) {
				addLengthOption(options, "x", p.x());
				addLengthOption(options, "y", p.y());
			}
			addLengthOption(options, "width", p.width());
			addLengthOption(options, "height", p.height());
			write("%picture");
			if (!options.isEmpty()) {
				write("[" + String.join(",", options) + "]");
			}
		}

		@Override
		public void visitZoneContent(ZoneContent content) {
			writeSequence(content, 0, content.getNumberOfChildren());
		}

		/*
		 * (non-Javadoc)
		 * 
		 * @see jsesh.model.ModelElementVisitor#visitOptionList(jsesh.model.OptionsMap)
		 */
		public void visitOptionList(OptionsMap list) {
			// TODO Auto-generated method stub

		}

		public void visitInsert(Insert insert) {
			write("%insert[dir=" + insert.getDirection().getCode());
			if (insert.getTarget() != Insert.TARGET_FIRST) {
				write(",target=" + insert.getTarget());
			}
			if (insert.getDw() != 0) {
				write(",dw=" + insert.getDw());
			}
			if (insert.getDh() != 0) {
				write(",dh=" + insert.getDh());
			}
			write("](");
			insert.getFirst().getBasicItemList().accept(this);
			write(",");
			insert.getSecond().getBasicItemList().accept(this);
			write(")");
		}

		public void visitStack(Stack stack) {
			write("%stack(");
			stack.getFirst().getBasicItemList().accept(this);
			write(",");
			stack.getSecond().getBasicItemList().accept(this);
			write(")");
		}

		public void visitKerning(Kerning kerning) {
			write("%" + kerning.getAxis().getCode());
			if (!kerning.getOptions().isEmpty()) {
				write("[" + kerning.getOptions() + "]");
			}
		}

		public void visitComplexLigature(ComplexLigature ligature) {
			// TODO finish this and propose "&&" and "^^" as operators if possible
			// (according to some switch)
			// TODO CHANGE THE GRAMMAR TO AVOID PROBLEMS WITH ASSOCIATIVITY AND PARENTHESIS.
			// LIGATURES SHOULD NOT BE INNERGROUPS... OR AT LEAST THEIR SECOND PART SHOULD
			// NOT BE...
			InnerGroup before = ligature.getBeforeGroup();
			InnerGroup after = ligature.getAfterGroup();

			if (before != null) {
				before.accept(this);
				write("^^^");
			}
			ligature.getHieroglyph().accept(this);
			if (after != null) {
				write("&&&");
				after.accept(this);
			}
		}
	}

	/// Writes the elements between positions `start` and `end`.
	///
	/// @param w the writer.
	/// @param top the text.
	/// @param start the first position.
	/// @param end the last position.
	public void write(Writer w, HieroglyphicText top, MDCPosition start, MDCPosition end) {
		this.out = w;
		ModelWriterAux aux = new ModelWriterAux();
		startIndex = start.getIndex();
		endIndex = end.getIndex();
		top.accept(aux);
	}

	public void setInDialect(Dialect inDialect) {
		this.inDialect = inDialect;
	}

	public void setOutDialect(Dialect outDialect) {
		this.outDialect = outDialect;
	}

	/**
	 * Should we normalize the hieroglyph codes to their Gardiner form.
	 * 
	 * @param normalized
	 */
	public void setNormalized(boolean normalized) {
		this.normalized = normalized;
	}

	/**
	 * Should we normalize the hieroglyph codes to their Gardiner form.
	 * 
	 * @return true if signs are normalized.
	 */
	public boolean isNormalized() {
		return normalized;
	}

}
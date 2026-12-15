package jsesh.model;


/**
 * This file is free Software
 * (c) Serge Rosmorduc
 * @author rosmord
 *
 */
public interface ModelElementVisitor {
	void visitAlphabeticCharacter(AlphabeticCharacter c);
	void visitComment(MdcComment c);
	void visitBasicItemList(BasicItemList l);
	void visitCadrat(Cadrat c);
	void visitCartouche(Cartouche c);
	void visitHBox(HBox b);
	void visitHieroglyph(Hieroglyph h);
	void visitHRule(HRule h);
	void visitLigature(Ligature l);
	void visitModifier(Modifier mod);
	void visitModifierList(ModifiersList l);
	void visitOverwrite(Overwrite o);
	void visitPhilology(Philology p);
	void visitSubCadrat(SubCadrat c);
	void visitSuperScript(Superscript s);
	void visitAbsoluteTab(AbsoluteTab t);
	void visitTab(Tab t);
	void visitRunningAnnotation(RunningAnnotation a);
	void visitHieroglyphicText(HieroglyphicText t);
	void visitLineBreak(LineBreak b);
	void visitPageBreak(PageBreak b);
	void visitAbsoluteGroup(AbsoluteGroup g);
	void visitZone(Zone zone);
	void visitZoneContent(ZoneContent content);
	void visitMarginNote(MarginNote marginNote);
	void visitPicture(Picture picture);
	void visitComplexLigature(ComplexLigature ligature);
	void visitInsert(Insert insert);

	void visitStack(Stack stack);
	void visitKerning(Kerning kerning);
}

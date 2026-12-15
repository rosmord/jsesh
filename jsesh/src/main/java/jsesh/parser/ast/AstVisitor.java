/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.parser.ast;

/**
 * Visitor for the literal Manuel de Codage AST, one method per node type.
 * Mirrors {@link jsesh.model.ModelElementVisitor}.
 *
 * @author rosmord
 * @see AstVisitorAdapter
 */
public interface AstVisitor {

    void visitDocument(AstDocument node);

    void visitTopItemList(AstTopItemList node);

    void visitBasicItemList(AstBasicItemList node);

    void visitCadrat(AstCadrat node);

    void visitHBox(AstHBox node);

    void visitHieroglyph(AstHieroglyph node);

    void visitCartouche(AstCartouche node);

    void visitLigature(AstLigature node);

    void visitComplexLigature(AstComplexLigature node);

    void visitSubCadrat(AstSubCadrat node);

    void visitOverwrite(AstOverwrite node);

    void visitPhilology(AstPhilology node);

    void visitAbsoluteGroup(AstAbsoluteGroup node);

    void visitAlphabeticText(AstAlphabeticText node);

    void visitHRule(AstHRule node);

    void visitLineBreak(AstLineBreak node);

    void visitPageBreak(AstPageBreak node);

    void visitAbsoluteTab(AstAbsoluteTab node);

    void visitTab(AstTab node);

    void visitRunningAnnotation(AstRunningAnnotation node);

    void visitSuperscript(AstSuperscript node);

    void visitToggle(AstToggle node);

    void visitStartHieroglyphicText(AstStartHieroglyphicText node);

    void visitZone(AstZone node);

    void visitMarginNote(AstMarginNote node);

    void visitPicture(AstPicture node);

    void visitModifierList(AstModifierList node);

    void visitModifier(AstModifier node);

    void visitInsert(AstInsert astInsert);

    void visitStack(AstStack astStack);

    void visitKerning(AstKerning astKerning);
}

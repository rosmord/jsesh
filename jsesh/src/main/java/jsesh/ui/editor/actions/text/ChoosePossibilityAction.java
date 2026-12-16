/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.actions.text;

import java.awt.event.ActionEvent;

import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.actionsUtils.EditingAction;

/// Opens a list of the possible signs for the code just typed.
///
/// The space key cycles through the possibilities; this action lets the user
/// pick one from a list instead. In the editor, Shift+Space does the same.
///
/// @see jsesh.ui.editor.EditorPopups#showPossibilities()
@SuppressWarnings("serial")
public class ChoosePossibilityAction extends EditingAction {

	public ChoosePossibilityAction(JMDCEditor editor) {
		super(editor);
	}

	@Override
	protected void edit(ActionEvent e) {
		editor.popups().showPossibilities();
	}

}

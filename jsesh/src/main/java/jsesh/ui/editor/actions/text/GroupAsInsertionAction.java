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

/// Groups two items into an insertion (`%insert`), or, used again, lets the
/// user choose another way of inserting from a list.
///
/// @see jsesh.ui.editor.EditorPopups#groupAsInsertion()
@SuppressWarnings("serial")
public class GroupAsInsertionAction extends EditingAction {

	public GroupAsInsertionAction(JMDCEditor editor) {
		super(editor);
	}

	@Override
	protected void edit(ActionEvent e) {
		editor.popups().groupAsInsertion();
	}

}

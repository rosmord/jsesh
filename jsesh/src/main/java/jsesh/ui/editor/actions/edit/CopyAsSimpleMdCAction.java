/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.actions.edit;

import java.awt.event.ActionEvent;

import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.actionsUtils.EditorAction;

/// Copies the selection as simple MdC (see [jsesh.io.mdc.SimpleMdCConverter]).
@SuppressWarnings("serial")
public class CopyAsSimpleMdCAction extends EditorAction {

    public CopyAsSimpleMdCAction(JMDCEditor editor) {
        super(editor);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        editor.clipboard().copyAsSimpleMdC();
    }
}

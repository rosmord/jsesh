/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.text;

import java.util.List;

import javax.swing.JOptionPane;

import jsesh.document.pictures.EmbeddedPicture;
import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.dialogs.PictureParametersPanel;
import jsesh.jhotdraw.documentview.JSeshViewCore;
import jsesh.jhotdraw.utils.JSimpleDialog;
import jsesh.model.PictureParameters;
import jsesh.ui.editor.JMDCEditor;

/// Asks for the size (and, in a free zone, the position) of a picture, and
/// inserts it at the cursor. Shared by *Insert Picture* and the *Pictures* tab
/// of the *Document Resources* window.
public final class PictureInsertion {

    /// The width proposed for a new picture: ten quadrats (its height follows
    /// its proportions).
    static final int DEFAULT_WIDTH = 1000;

    private PictureInsertion() {
    }

    /// The codes of the pictures of the document of a view.
    static List<String> codes(JSeshViewCore view) {
        return view.getPictures().asList().stream().map(EmbeddedPicture::code).toList();
    }

    /// Asks for the settings of a new picture showing `code`, and inserts it.
    ///
    /// @param view the view.
    /// @param code the code of the picture (`pic1`...).
    public static void askAndInsert(JSeshViewCore view, String code) {
        JMDCEditor editor = view.getEditor();
        PictureParameters initial = new PictureParameters(code).withSize(DEFAULT_WIDTH, PictureParameters.UNSET);
        PictureParametersPanel panel = new PictureParametersPanel(initial, codes(view),
                editor.getWorkflow().isCaretInFreeZone());
        JSimpleDialog dialog = new JSimpleDialog(editor, panel,
                BundleHelper.getInstance().getLabel("picture.dialog.insertTitle"));
        int choice = dialog.show();
        dialog.dispose();
        if (choice == JOptionPane.OK_OPTION) {
            if (!editor.getWorkflow().insertPicture(panel.getParameters())) {
                // In a cartouche, for instance.
                JOptionPane.showMessageDialog(editor,
                        BundleHelper.getInstance().getLabel("picture.insert.refused"));
            }
            editor.requestFocusInWindow();
        }
    }
}

/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.widgets.pictures;

import java.awt.Component;
import java.io.File;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.model.HieroglyphicText;
import jsesh.resources.JSeshMessages;

/// A modal dialog listing the pictures stored in a document, to add, insert,
/// replace, describe, remove and export them: a [PicturesPanel] in a window of
/// its own.
///
/// The dialog is modal so that it always shows the pictures of the document
/// it was opened for (as [jsesh.ui.widgets.embeddedsigns.EmbeddedSignsDialog]).
public final class PicturesDialog {

    private final Component parent;
    private final PicturesPanel panel;
    private JDialog dialog;

    /// @param parent    the component the dialog is centred on.
    /// @param pictures  the pictures of the document.
    /// @param text      the text of the document, to count the uses of a
    ///                  picture before removing it.
    /// @param inserter  inserts a picture in the text, from its code (the
    ///                  dialog closes before).
    /// @param directory the directory file dialogs start from, or `null`.
    public PicturesDialog(Component parent, EmbeddedPictureList pictures, HieroglyphicText text,
            Consumer<String> inserter, File directory) {
        this.parent = parent;
        this.panel = new PicturesPanel(pictures, text, code -> {
            dialog.dispose();
            inserter.accept(code);
        }, directory);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JButton closeButton = new JButton(JSeshMessages.getString("pictures.button.close"));
        closeButton.addActionListener(e -> dialog.dispose());
        panel.addButton(closeButton);
    }

    /// The directory last used by the file dialogs.
    public File getDirectory() {
        return panel.getDirectory();
    }

    /// Shows the dialog, and returns when it is closed.
    public void show() {
        dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                JSeshMessages.getString("pictures.dialog.title"), JDialog.DEFAULT_MODALITY_TYPE);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(panel);
        dialog.getRootPane().setDefaultButton(panel.getInsertButton());
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}

/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.widgets.embeddedsigns;

import java.awt.Component;
import java.io.File;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.glyphs.fonts.HieroglyphShapeRepository;
import jsesh.model.HieroglyphicText;
import jsesh.render.draw.MDCIconFactory;
import jsesh.resources.JSeshMessages;

/// A modal dialog listing the signs embedded in a document, to add, insert,
/// edit, remove and export them. Its content is an [EmbeddedSignsPanel].
///
/// The dialog is modal so that it always shows the signs of the document
/// it was opened for.
public final class EmbeddedSignsDialog {

    private final Component parent;
    private final EmbeddedSignsPanel panel;
    private JDialog dialog;

    /// @param parent    the component the dialog is centred on.
    /// @param signs     the signs of the document.
    /// @param shapes    the shapes used to draw the icons (they must include
    ///                  the embedded signs).
    /// @param text      the text of the document, to count the uses of a
    ///                  sign before removing it.
    /// @param inserter  inserts a sign code in the text (the dialog closes
    ///                  after inserting).
    /// @param directory the directory file dialogs start from, or `null`.
    public EmbeddedSignsDialog(Component parent, EmbeddedSignList signs, HieroglyphShapeRepository shapes,
            HieroglyphicText text, Consumer<String> inserter, File directory) {
        this(parent, signs, shapes, text, inserter, directory, new MDCIconFactory(shapes));
    }

    /// Same, with the icon factory provided by the caller (e.g. set to the
    /// icon height of a scaled interface). It must draw with `shapes`.
    ///
    /// @param icons the factory for the icons of the signs.
    public EmbeddedSignsDialog(Component parent, EmbeddedSignList signs, HieroglyphShapeRepository shapes,
            HieroglyphicText text, Consumer<String> inserter, File directory, MDCIconFactory icons) {
        this.parent = parent;
        this.panel = new EmbeddedSignsPanel(signs, text, code -> {
            dialog.dispose();
            inserter.accept(code);
        }, directory, icons);
        JButton closeButton = new JButton(JSeshMessages.getString("embeddedSigns.button.close"));
        closeButton.addActionListener(e -> dialog.dispose());
        panel.addButton(closeButton);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    }

    /// The directory last used by the file dialogs.
    public File getDirectory() {
        return panel.getDirectory();
    }

    /// Shows the dialog, and returns when it is closed.
    public void show() {
        dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                JSeshMessages.getString("embeddedSigns.dialog.title"), JDialog.DEFAULT_MODALITY_TYPE);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(panel);
        dialog.getRootPane().setDefaultButton(panel.getInsertButton());
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}

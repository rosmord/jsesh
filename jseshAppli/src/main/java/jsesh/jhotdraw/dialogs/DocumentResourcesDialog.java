/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.dialogs;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.function.BooleanSupplier;

import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import jsesh.resources.JSeshMessages;
import jsesh.ui.widgets.embeddedsigns.EmbeddedSignsPanel;
import jsesh.ui.widgets.pictures.PicturesPanel;
import net.miginfocom.swing.MigLayout;

/// The *Document Resources* window: what a document stores besides its text.
///
/// - *Signs*: the text-specific signs ([EmbeddedSignsPanel]), and, apart, the
///   import of a sign into the user's own font folder;
/// - *Pictures*: the SVG pictures of the document
///   ([jsesh.ui.widgets.pictures.PicturesPanel]);
/// - *Sign Ids*: numbering the signs, or removing their ids.
///
/// The window is modal: it always shows the resources of the document it was
/// opened for.
public final class DocumentResourcesDialog {

    private final Component parent;
    private final JTabbedPane tabs = new JTabbedPane();
    private final JLabel numberingState = new JLabel();
    private final BooleanSupplier numbered;
    private JDialog dialog;

    /// @param parent        the component the window is centred on.
    /// @param signsPanel    the list of the text-specific signs.
    /// @param picturesPanel the list of the pictures.
    /// @param importNewSign imports a sign in the user's font folder, or null.
    /// @param numberSigns   gives an id to each sign.
    /// @param removeSignIds removes the sign ids (the window asks first).
    /// @param numbered      tells if the document gives ids to its signs.
    public DocumentResourcesDialog(Component parent, EmbeddedSignsPanel signsPanel, PicturesPanel picturesPanel,
            Action importNewSign, Runnable numberSigns, Runnable removeSignIds, BooleanSupplier numbered) {
        this.parent = parent;
        this.numbered = numbered;
        tabs.addTab(JSeshMessages.getString("documentResources.tab.signs"),
                buildSignsTab(signsPanel, importNewSign));
        picturesPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tabs.addTab(JSeshMessages.getString("documentResources.tab.pictures"), picturesPanel);
        tabs.addTab(JSeshMessages.getString("documentResources.tab.signIds"),
                buildSignIdsTab(numberSigns, removeSignIds));
    }

    private Component buildSignsTab(EmbeddedSignsPanel signsPanel, Action importNewSign) {
        JPanel panel = new JPanel(new BorderLayout(4, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(signsPanel, BorderLayout.CENTER);
        if (importNewSign != null) {
            JPanel importPanel = new JPanel(new MigLayout("insets 0", "[grow, fill]", ""));
            importPanel.add(new JSeparator(), "wrap");
            importPanel.add(new JLabel(JSeshMessages.getString("documentResources.importNewSign.explanation")),
                    "split 2");
            importPanel.add(new JButton(importNewSign), "growx 0");
            panel.add(importPanel, BorderLayout.SOUTH);
        }
        return panel;
    }

    private Component buildSignIdsTab(Runnable numberSigns, Runnable removeSignIds) {
        JPanel panel = new JPanel(new MigLayout("", "[]", ""));
        panel.add(new JLabel(JSeshMessages.getString("documentResources.signIds.explanation")), "wrap 16");
        panel.add(numberingState, "wrap 16");
        JButton numberButton = new JButton(JSeshMessages.getString("text.numberSigns.text"));
        numberButton.addActionListener(e -> {
            numberSigns.run();
            refreshNumberingState();
        });
        JButton removeButton = new JButton(JSeshMessages.getString("text.removeSignIds.text"));
        removeButton.addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(dialog,
                    JSeshMessages.getString("text.removeSignIds.confirm"),
                    JSeshMessages.getString("text.removeSignIds.text"),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice == JOptionPane.OK_OPTION) {
                removeSignIds.run();
                refreshNumberingState();
            }
        });
        panel.add(numberButton, "split 2");
        panel.add(removeButton);
        refreshNumberingState();
        return panel;
    }

    private void refreshNumberingState() {
        numberingState.setText(JSeshMessages.getString(numbered.getAsBoolean()
                ? "documentResources.signIds.numbered"
                : "documentResources.signIds.notNumbered"));
    }

    /// Closes the window (e.g. before inserting a sign in the text).
    public void close() {
        if (dialog != null) {
            dialog.dispose();
        }
    }

    /// Shows the window, and returns when it is closed.
    public void show() {
        dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                JSeshMessages.getString("documentResources.title"), JDialog.DEFAULT_MODALITY_TYPE);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JButton closeButton = new JButton(JSeshMessages.getString("embeddedSigns.button.close"));
        closeButton.addActionListener(e -> dialog.dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        bottom.add(closeButton);
        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
        content.add(tabs, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }
}

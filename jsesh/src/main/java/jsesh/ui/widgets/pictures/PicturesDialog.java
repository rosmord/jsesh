/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.widgets.pictures;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.document.pictures.EmbeddedPicture;
import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.EmbeddedPictureListChangedEvent;
import jsesh.model.HieroglyphicText;
import jsesh.resources.JSeshMessages;

/// A modal dialog listing the pictures stored in a document, to add, insert,
/// replace, describe, remove and export them.
///
/// The dialog is modal so that it always shows the pictures of the document
/// it was opened for (as [jsesh.ui.widgets.embeddedsigns.EmbeddedSignsDialog]).
public final class PicturesDialog {

    /// The size of the thumbnails, in pixels.
    private static final int THUMBNAIL_SIZE = 64;

    private final Component parent;
    private final EmbeddedPictureList pictures;
    private final HieroglyphicText text;
    private final Consumer<String> inserter;
    private File directory;
    /// The thumbnails, by picture (the record compares the SVG).
    private final Map<EmbeddedPicture, Icon> thumbnails = new HashMap<>();

    private final DefaultListModel<EmbeddedPicture> model = new DefaultListModel<>();
    private final JList<EmbeddedPicture> list = new JList<>(model);
    private final JButton addButton = new JButton(JSeshMessages.getString("pictures.button.add"));
    private final JButton insertButton = new JButton(JSeshMessages.getString("pictures.button.insert"));
    private final JButton replaceButton = new JButton(JSeshMessages.getString("pictures.button.replace"));
    private final JButton editButton = new JButton(JSeshMessages.getString("pictures.button.edit"));
    private final JButton removeButton = new JButton(JSeshMessages.getString("pictures.button.remove"));
    private final JButton exportButton = new JButton(JSeshMessages.getString("pictures.button.export"));
    private final JButton closeButton = new JButton(JSeshMessages.getString("pictures.button.close"));
    private JDialog dialog;

    private final ObservableEventListener<EmbeddedPictureListChangedEvent> listener = e -> SwingUtilities
            .invokeLater(this::reload);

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
        this.pictures = pictures;
        this.text = text;
        this.inserter = inserter;
        this.directory = directory;
    }

    /// The directory last used by the file dialogs.
    public File getDirectory() {
        return directory;
    }

    /// Shows the dialog, and returns when it is closed.
    public void show() {
        dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                JSeshMessages.getString("pictures.dialog.title"), JDialog.DEFAULT_MODALITY_TYPE);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(buildContent());
        dialog.getRootPane().setDefaultButton(insertButton);
        reload();
        pictures.addListener(listener);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        try {
            dialog.setVisible(true);
        } finally {
            pictures.removeListener(listener);
        }
    }

    private JComponent buildContent() {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(5);
        list.setCellRenderer(new PictureRenderer());
        list.addListSelectionListener(e -> updateButtons());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && list.getSelectedValue() != null) {
                    insert();
                }
            }
        });

        addButton.addActionListener(e -> add());
        insertButton.addActionListener(e -> insert());
        replaceButton.addActionListener(e -> replace());
        editButton.addActionListener(e -> edit());
        removeButton.addActionListener(e -> remove());
        exportButton.addActionListener(e -> export());
        closeButton.addActionListener(e -> dialog.dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        buttons.add(addButton);
        buttons.add(insertButton);
        buttons.add(replaceButton);
        buttons.add(editButton);
        buttons.add(removeButton);
        buttons.add(exportButton);
        buttons.add(closeButton);

        JPanel content = new JPanel(new BorderLayout(4, 4));
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new java.awt.Dimension(520, 360));
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        return content;
    }

    private void reload() {
        String selected = list.getSelectedValue() == null ? null : list.getSelectedValue().code();
        model.clear();
        for (EmbeddedPicture p : pictures.asList()) {
            model.addElement(p);
            if (p.code().equals(selected)) {
                list.setSelectedIndex(model.size() - 1);
            }
        }
        if (list.getSelectedIndex() < 0 && !model.isEmpty()) {
            list.setSelectedIndex(0);
        }
        updateButtons();
    }

    private void updateButtons() {
        boolean hasSelection = list.getSelectedValue() != null;
        insertButton.setEnabled(hasSelection);
        replaceButton.setEnabled(hasSelection);
        editButton.setEnabled(hasSelection);
        removeButton.setEnabled(hasSelection);
        exportButton.setEnabled(!pictures.isEmpty());
    }

    private void add() {
        PictureOperations.addFromSvgFile(dialog, pictures, directory).ifPresent(p -> {
            reload();
            list.setSelectedValue(p, true);
        });
    }

    private void insert() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            dialog.dispose();
            inserter.accept(p.code());
        }
    }

    private void replace() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            PictureOperations.replaceSvg(dialog, pictures, p.code(), directory);
            reload();
        }
    }

    private void edit() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            PictureOperations.editDescription(dialog, pictures, p.code());
            reload();
        }
    }

    private void remove() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            PictureOperations.remove(dialog, pictures, text, p.code());
            reload();
        }
    }

    private void export() {
        PictureOperations.exportSvgFiles(dialog, pictures, directory).ifPresent(f -> directory = f);
    }

    /// One line per picture: a thumbnail, its code, the number of uses and
    /// the description.
    private final class PictureRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean isSelected,
                boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(l, value, index, isSelected, cellHasFocus);
            EmbeddedPicture p = (EmbeddedPicture) value;
            int uses = PictureOperations.countUses(text, p.code());
            StringBuilder b = new StringBuilder("<html><b>").append(p.code()).append("</b> — ")
                    .append(JSeshMessages.format("pictures.uses", Integer.toString(uses)));
            if (!p.description().isEmpty()) {
                b.append("<br>").append(escape(p.description()));
            }
            label.setText(b.append("</html>").toString());
            label.setIcon(thumbnails.computeIfAbsent(p, q -> PictureOperations.thumbnail(q, THUMBNAIL_SIZE)));
            label.setIconTextGap(12);
            return label;
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}

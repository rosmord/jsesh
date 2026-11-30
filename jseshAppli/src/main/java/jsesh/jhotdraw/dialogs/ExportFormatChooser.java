/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.dialogs;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.function.Supplier;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.ListSelectionModel;

import jsesh.jhotdraw.actions.file.ExportFormat;
import jsesh.jhotdraw.utils.JSimpleDialog;
import jsesh.resources.JSeshMessages;
import net.miginfocom.swing.MigLayout;

/// The first step of *File ▸ Export…*: the choice of a format, each with a
/// few words on what it's good for.
///
/// The second step (options and file) is the dialog of the chosen format.
/// The folder of *Quick PDF Export* is shown and changed here too.
public final class ExportFormatChooser {

    private final JList<ExportFormat> list = new JList<>(ExportFormat.values());
    private final JLabel quickFolderLabel = new JLabel();
    private final Supplier<File> quickFolder;
    private final JPanel panel;
    private JSimpleDialog dialog;

    /// @param initial           the format selected when the dialog opens.
    /// @param quickFolder       gives the folder of Quick PDF Export.
    /// @param changeQuickFolder lets the user choose another folder for Quick
    ///                          PDF Export, or null.
    public ExportFormatChooser(ExportFormat initial, Supplier<File> quickFolder, Runnable changeQuickFolder) {
        this.quickFolder = quickFolder;
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new FormatRenderer());
        list.setSelectedValue(initial, true);
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && list.getSelectedValue() != null && dialog != null) {
                    dialog.ok();
                }
            }
        });
        panel = new JPanel(new MigLayout("", "[grow, fill]", "[][grow, fill][][]"));
        panel.add(new JLabel(JSeshMessages.getString("export.chooser.prompt")), "wrap");
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(480, 360));
        panel.add(scroll, "wrap");
        panel.add(new JSeparator(), "wrap");
        panel.add(quickFolderLabel, "split 2, growx");
        if (changeQuickFolder != null) {
            JButton change = new JButton(JSeshMessages.getString("export.chooser.quickFolder.change"));
            change.addActionListener(e -> {
                changeQuickFolder.run();
                refreshQuickFolder();
            });
            panel.add(change, "growx 0");
        }
        refreshQuickFolder();
    }

    private void refreshQuickFolder() {
        File folder = quickFolder.get();
        quickFolderLabel.setText(JSeshMessages.format("export.chooser.quickFolder",
                folder == null ? "" : folder.getAbsolutePath()));
    }

    /// Shows the dialog.
    ///
    /// @param parent the parent component.
    /// @return the chosen format, or null if the user cancelled.
    public ExportFormat show(Component parent) {
        dialog = new JSimpleDialog(parent, panel, JSeshMessages.getString("export.chooser.title"));
        int result = dialog.show();
        dialog.dispose();
        dialog = null;
        return result == JOptionPane.OK_OPTION ? list.getSelectedValue() : null;
    }

    /// The name of the format in bold, its description below.
    private static final class FormatRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean isSelected,
                boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(l, value, index, isSelected, cellHasFocus);
            ExportFormat f = (ExportFormat) value;
            label.setText("<html><b>" + f.label() + "</b><br>" + f.description() + "</html>");
            return label;
        }
    }
}

/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.commands;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import jsesh.resources.JSeshMessages;

/// The *Help ▸ Where Did My Menu Go?* window: the former menu entries of
/// JSesh 7, and where they are now ([MenuHistory]).
///
/// The window isn't modal, so that it can stay open while the user looks in
/// the menus.
public final class MenuChangesPage {

    private final JDialog dialog;

    /// @param owner    the document window.
    /// @param lines    the lines of the table.
    /// @param shortcut the shortcut of *Find Command…*, as text (may be empty).
    public MenuChangesPage(Window owner, List<MenuHistory.Line> lines, String shortcut) {
        dialog = new JDialog(owner, JSeshMessages.getString("menuChanges.title"));
        JEditorPane pane = new JEditorPane("text/html", html(lines, shortcut));
        pane.setEditable(false);
        pane.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(pane);
        scroll.setPreferredSize(new Dimension(820, 600));
        JButton close = new JButton(JSeshMessages.getString("menuChanges.close"));
        close.addActionListener(e -> dialog.dispose());
        JPanel buttons = new JPanel(new BorderLayout());
        buttons.add(close, BorderLayout.EAST);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(scroll, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(close);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
    }

    public void show() {
        dialog.setVisible(true);
    }

    /// The page, as HTML (Swing's HTML 3.2).
    static String html(List<MenuHistory.Line> lines, String shortcut) {
        StringBuilder b = new StringBuilder("<html><body style='font-family: sans-serif; margin: 6px'>");
        b.append("<h2>").append(escape(JSeshMessages.getString("menuChanges.title"))).append("</h2>");
        b.append("<p>").append(escape(JSeshMessages.getString("menuChanges.intro"))).append("</p>");
        String find = shortcut == null || shortcut.isEmpty()
                ? JSeshMessages.getString("menuChanges.findCommand.noShortcut")
                : JSeshMessages.format("menuChanges.findCommand", shortcut);
        b.append("<p>").append(escape(find)).append("</p>");
        b.append("<table border='0' cellspacing='0' cellpadding='4' width='100%'>");
        // No colours: they would clash with a dark look and feel.
        b.append("<tr><th align='left'>").append(escape(JSeshMessages.getString("menuChanges.before")))
                .append("</th><th align='left'>").append(escape(JSeshMessages.getString("menuChanges.now")))
                .append("</th></tr>");
        for (MenuHistory.Line line : lines) {
            b.append("<tr><td valign='top'>").append(escape(line.formerPath())).append("</td><td valign='top'>");
            b.append(line.now() == null ? "<i>" + escape(JSeshMessages.getString("menuChanges.notHere")) + "</i>"
                    : escape(line.now()));
            b.append("</td></tr>");
        }
        b.append("</table></body></html>");
        return b.toString();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

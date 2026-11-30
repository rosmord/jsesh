/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.commands;

import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.KeyStroke;

/// A command of a document window, as listed by *Edit ▸ Find Command…*: a
/// menu item, or an action which is not in the menus but which is still
/// useful on its own.
///
/// A command knows where it is now (its [#location()]), and where it was in
/// the menus of JSesh 7 ([#formerPaths()], filled from [MenuHistory]).
public final class Command {

    /// The separator between the levels of a menu path.
    public static final String PATH_SEPARATOR = " ▸ ";

    private final String label;
    private final List<String> path;
    private final KeyStroke accelerator;
    private final String id;
    private final AbstractButton item;
    private final Action action;
    private final List<String> formerPaths = new ArrayList<>();
    private String keywords = "";

    /// @param label       the name of the command, as shown in its menu.
    /// @param path        the titles of the menus which lead to it; for a
    ///                    command which isn't in the menus, the path of the
    ///                    menu item which gives access to it.
    /// @param accelerator its shortcut, or null.
    /// @param id          the id of its action, or null if unknown.
    /// @param item        its menu item, or null if it is not in the menus.
    /// @param action      its action, or null (then `item` is not null).
    public Command(String label, List<String> path, KeyStroke accelerator, String id,
            AbstractButton item, Action action) {
        if (item == null && action == null) {
            throw new IllegalArgumentException("A command needs a menu item or an action");
        }
        this.label = label;
        this.path = List.copyOf(path);
        this.accelerator = accelerator;
        this.id = id;
        this.item = item;
        this.action = action;
    }

    public String label() {
        return label;
    }

    /// The titles of the menus which lead to this command.
    public List<String> path() {
        return path;
    }

    /// The menus which lead to this command, as text ("Format ▸ Size").
    public String location() {
        return String.join(PATH_SEPARATOR, path);
    }

    /// The location followed by the label ("Format ▸ Size ▸ 50%").
    public String fullPath() {
        return path.isEmpty() ? label : location() + PATH_SEPARATOR + label;
    }

    public KeyStroke accelerator() {
        return accelerator;
    }

    /// The id of the action, or null.
    public String id() {
        return id;
    }

    /// True if the command is a menu item (false for the commands which can
    /// only be found by Find Command).
    public boolean isInMenus() {
        return item != null;
    }

    /// Where the command was in older versions of JSesh (texts of
    /// [MenuHistory]).
    public List<String> formerPaths() {
        return Collections.unmodifiableList(formerPaths);
    }

    void addFormerPath(String formerPath) {
        if (!formerPaths.contains(formerPath)) {
            formerPaths.add(formerPath);
        }
    }

    /// Other words to find this command with (from the `*.keywords` labels).
    public String keywords() {
        return keywords;
    }

    void setKeywords(String keywords) {
        this.keywords = keywords == null ? "" : keywords;
    }

    public boolean isEnabled() {
        return item != null ? item.isEnabled() : action.isEnabled();
    }

    /// Runs the command. A menu item is clicked (which also updates check
    /// boxes and radio buttons); an action is called directly.
    ///
    /// @param source the source of the event, for an action.
    public void run(Object source) {
        if (!isEnabled()) {
            return;
        }
        if (item != null) {
            item.doClick(0);
        } else {
            action.actionPerformed(new ActionEvent(source, ActionEvent.ACTION_PERFORMED, id));
        }
    }

    @Override
    public String toString() {
        return fullPath();
    }
}

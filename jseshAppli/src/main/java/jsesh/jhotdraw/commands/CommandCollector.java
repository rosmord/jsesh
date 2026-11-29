/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.commands;

import java.awt.Component;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

/// Lists the [Command]s of a window from its menu bar.
///
/// The menu bar is read as it is, so the paths are always those the user
/// sees, in the user's language, whatever the changes in
/// `jsesh.jhotdraw.JSeshMenuBuilder`.
public final class CommandCollector {

    private final Function<Action, String> idOf;
    private final List<Command> commands = new ArrayList<>();

    /// @param idOf gives the id of an action, or null if unknown.
    public CommandCollector(Function<Action, String> idOf) {
        this.idOf = idOf;
    }

    /// An id finder for the actions of an action map (and of its parents).
    ///
    /// For an action which isn't in the map (some menu items create their own),
    /// the public static `ID` field of its class is used, if there is one.
    public static Function<Action, String> idsOf(ActionMap map) {
        Map<Action, String> ids = new IdentityHashMap<>();
        Object[] keys = map.allKeys();
        if (keys != null) {
            for (Object key : keys) {
                Action action = map.get(key);
                if (action != null && key instanceof String s) {
                    ids.putIfAbsent(action, s);
                }
            }
        }
        return action -> {
            String id = ids.get(action);
            return id != null ? id : staticId(action);
        };
    }

    private static String staticId(Action action) {
        try {
            Object value = action.getClass().getField("ID").get(null);
            return value instanceof String s ? s : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /// Adds the items of all the menus of a menu bar, in menu order.
    public CommandCollector addMenuBar(JMenuBar menuBar) {
        if (menuBar != null) {
            for (int i = 0; i < menuBar.getMenuCount(); i++) {
                JMenu menu = menuBar.getMenu(i);
                if (menu != null) {
                    addMenu(menu, List.of(menu.getText()));
                }
            }
        }
        return this;
    }

    /// Adds the items of a menu, and of its submenus.
    ///
    /// @param menu the menu.
    /// @param path the titles of the menus which lead to its items (its own
    ///             title included).
    public CommandCollector addMenu(JMenu menu, List<String> path) {
        for (Component component : menu.getMenuComponents()) {
            if (component instanceof JMenu submenu) {
                List<String> subPath = new ArrayList<>(path);
                subPath.add(submenu.getText());
                addMenu(submenu, subPath);
            } else if (component instanceof JMenuItem item) {
                Action action = item.getAction();
                String label = labelOf(item.getText(), action);
                if (label != null) {
                    KeyStroke accelerator = item.getAccelerator();
                    if (accelerator == null && action != null
                            && action.getValue(Action.ACCELERATOR_KEY) instanceof KeyStroke k) {
                        accelerator = k;
                    }
                    commands.add(new Command(label, path, accelerator,
                            action == null ? null : idOf.apply(action), item, action));
                }
            }
        }
        return this;
    }

    /// Adds an action which is not in the menus, but which is still useful on
    /// its own (e.g. *Export as SVG*, now behind *File ▸ Export…*).
    ///
    /// Its path is the full path of the menu command which gives access to it.
    /// Nothing is added if the action or that command are missing.
    ///
    /// @param map      the action map of the window.
    /// @param id       the id of the action.
    /// @param accessId the id of the menu command which gives access to it.
    public CommandCollector addOutOfMenus(ActionMap map, String id, String accessId) {
        Action action = map.get(id);
        Optional<Command> access = find(accessId);
        if (action != null && access.isPresent() && find(id).isEmpty()) {
            String label = labelOf(null, action);
            if (label != null) {
                List<String> path = new ArrayList<>(access.get().path());
                path.add(access.get().label());
                KeyStroke accelerator = action.getValue(Action.ACCELERATOR_KEY) instanceof KeyStroke k ? k : null;
                commands.add(new Command(label, path, accelerator, id, null, action));
            }
        }
        return this;
    }

    /// The first command with this action id.
    public Optional<Command> find(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return commands.stream().filter(c -> id.equals(c.id())).findFirst();
    }

    /// All the commands with this action id (usually one).
    public List<Command> findAll(String id) {
        return commands.stream().filter(c -> id.equals(c.id())).toList();
    }

    public List<Command> commands() {
        return List.copyOf(commands);
    }

    /// The text of a menu item, or else the name or the tooltip of its action
    /// (some items only have an icon). Null if there is none.
    private static String labelOf(String text, Action action) {
        if (text != null && !text.isBlank()) {
            return text.strip();
        }
        if (action != null) {
            for (String key : new String[] { Action.NAME, Action.SHORT_DESCRIPTION }) {
                if (action.getValue(key) instanceof String s && !s.isBlank()) {
                    return s.strip();
                }
            }
        }
        return null;
    }
}

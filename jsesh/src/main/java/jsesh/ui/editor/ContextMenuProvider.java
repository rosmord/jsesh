/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import javax.swing.JPopupMenu;

/// Builds the context menu of a [JMDCEditor] (right-click, Ctrl-click on a
/// Mac, or the context menu key).
///
/// The editor itself doesn't know which commands an application offers: the
/// application gives it a provider ([JMDCEditor#setContextMenuProvider]).
/// When the menu is asked, the cursor is already where the user clicked (or
/// the selection is kept, if the click was inside it), so the provider can
/// look at the editor's workflow to choose the entries.
@FunctionalInterface
public interface ContextMenuProvider {

    /// @param editor the editor.
    /// @return the menu, or null for no menu.
    JPopupMenu createContextMenu(JMDCEditor editor);
}

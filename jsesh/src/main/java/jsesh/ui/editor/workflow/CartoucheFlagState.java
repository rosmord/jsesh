/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

/// Whether a setting is on for the cartouches of the selection (or the
/// cartouche around the cursor): they fill their tab cell, or their content
/// slips into their ends. See [CartoucheEditing].
public enum CartoucheFlagState {
    /// There is no cartouche concerned.
    NONE,
    /// The setting is off for all the cartouches.
    OFF,
    /// The setting is on for all the cartouches.
    ON,
    /// It is on for some, off for some.
    MIXED
}

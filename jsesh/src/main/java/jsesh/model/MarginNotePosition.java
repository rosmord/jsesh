/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model;

/// The side of the line (or column) where a [MarginNote] is written.
public enum MarginNotePosition {
    /// Above a line; in columns, on the side where the columns start (left
    /// when writing left to right).
    START("start"),
    /// The other side: below a line.
    END("end");

    private final String mdcName;

    MarginNotePosition(String mdcName) {
        this.mdcName = mdcName;
    }

    /// @return the value of the `pos` option in MdC.
    public String mdcName() {
        return mdcName;
    }
}

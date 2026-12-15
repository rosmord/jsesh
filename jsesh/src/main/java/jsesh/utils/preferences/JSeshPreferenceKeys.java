/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 * 
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.utils.preferences;

public class JSeshPreferenceKeys {
    
    /**
     * preference key for the folder where users can put their glyphs.
     */
    public static final String GLYPH_DIRECTORY = "glyphDirectory";

    /// preference key for the last folder an embedded sign (SVG file) was
    /// added from.
    public static final String EMBEDDED_SIGNS_DIRECTORY = "embeddedSignsDirectory";

    /// preference key for the last folder a picture (SVG file) was added
    /// from.
    public static final String PICTURES_DIRECTORY = "picturesDirectory";

    private JSeshPreferenceKeys() {}

}

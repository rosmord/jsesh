/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

import type { InputMode } from "@jsesh/editor";

/// The texts of `JSeshEditorToolbar`'s buttons.
export interface ToolbarLabels {
  undo: string;
  redo: string;
  stack: string;
  sideBySide: string;
  ligature: string;
  cartouche: string;
  red: string;
  /// The names of the input modes, in the mode selector.
  modes: Record<InputMode, string>;
  /// The tooltip of the mode selector.
  mode: string;
}

export const DEFAULT_TOOLBAR_LABELS: ToolbarLabels = {
  undo: "Undo",
  redo: "Redo",
  stack: "Stack",
  sideBySide: "Side by side",
  ligature: "Ligature",
  cartouche: "Cartouche",
  red: "Red",
  mode: "Input mode",
  modes: {
    HIEROGLYPHS: "Hieroglyphs",
    LATIN: "Latin",
    ITALIC: "Italic",
    BOLD: "Bold",
    TRANSLITERATION: "Transliteration",
    UPPERCASE_TRANSLITERATION: "Uppercase transliteration",
    LINE_NUMBER: "Line numbers",
  },
};

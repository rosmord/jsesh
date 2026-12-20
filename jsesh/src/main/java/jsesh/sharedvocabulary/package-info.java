/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
/// Constants shared by packages which should not depend on each other: mostly the
/// Manuel de Codage values common to the parser's literal AST (`jsesh.parser.ast`)
/// and the document model (`jsesh.model`), and also values common to the document
/// preferences and the rendering (e.g. [PageTextPosition]).
///
/// These are pure, immutable values (directions, axes, cartouche kinds...) which mean
/// exactly the same thing on both sides. Putting them here avoids duplicating them in
/// each package, converting between the copies, or creating upward dependencies.
///
/// This is a leaf package: it must not import any other `jsesh` package.
package jsesh.sharedvocabulary;

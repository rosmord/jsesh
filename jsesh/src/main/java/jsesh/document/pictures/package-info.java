/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
/// SVG pictures stored in a document (`pic1`, `pic2`...), drawn by
/// `%picture[ref=pic1,...]` ([jsesh.model.Picture]), usually in a free zone
/// (`%zone[layout=free]`), behind the hieroglyphs.
///
/// - [jsesh.document.pictures.EmbeddedPictureList] holds the pictures of one
///   document ([jsesh.document.MDCDocument#getPictures()]);
/// - [jsesh.document.pictures.SvgSanitizer] cleans the untrusted SVG, and
///   [jsesh.document.pictures.SvgPicture] reads and draws it (with JSVG);
/// - [jsesh.document.pictures.PictureRepository] keeps the pictures of a
///   document ready to be drawn, and is the [jsesh.document.pictures.PictureSource]
///   of the render context;
/// - the header format is read and written by `jsesh.io.document.PicturesHeaderCodec`.
package jsesh.document.pictures;

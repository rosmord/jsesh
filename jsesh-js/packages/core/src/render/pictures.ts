/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// Where the layout and the SVG drawing find the pictures of a text
/// (`%picture[ref=pic1,...]`): port of `jsesh.document.pictures.PictureSource`.

import { pictureRendering, type EmbeddedPictures } from "../document/pictures.js";

/// A picture, ready to be laid out and drawn.
export interface PictureData {
  /// Its own width, in SVG user units (one unit is one point in the layout).
  width: number;
  /// Its own height.
  height: number;
  /// The SVG file, base64-encoded. It is drawn as `<image href="data:image/svg+xml;base64,...">`:
  /// a browser runs no script and loads no external resource for an SVG used as an image.
  svgBase64: string;
}

/// The pictures of a text.
export interface PictureProvider {
  /// The picture with a given code, or undefined if there is none.
  picture(ref: string): PictureData | undefined;
}

/// No picture at all: `%picture` items are drawn as crossed frames.
export const NO_PICTURES: PictureProvider = { picture: () => undefined };

/// The pictures stored in a document header. The size of each picture is
/// decoded once, when it is first needed.
export class DocumentPictureProvider implements PictureProvider {
  private readonly cache = new Map<string, PictureData | undefined>();

  constructor(private readonly pictures: EmbeddedPictures) {}

  picture(ref: string): PictureData | undefined {
    if (!this.cache.has(ref)) {
      const p = this.pictures.pictures.find((q) => q.code === ref);
      let data: PictureData | undefined;
      if (p !== undefined) {
        try {
          const r = pictureRendering(p);
          data = { width: r.w, height: r.h, svgBase64: p.svg };
        } catch {
          console.warn(`Picture ${ref}: unreadable rendering data`);
        }
      }
      this.cache.set(ref, data);
    }
    return this.cache.get(ref);
  }
}

/// The pictures of a document, or [NO_PICTURES] if it has none.
export function documentPictures(pictures: EmbeddedPictures | undefined): PictureProvider {
  return pictures === undefined ? NO_PICTURES : new DocumentPictureProvider(pictures);
}

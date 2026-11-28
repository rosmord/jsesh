/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// The SVG pictures stored in a document (`pic1`, `pic2`...), drawn by
/// `%picture[ref=pic1,...]`: port of `jsesh.document.pictures.EmbeddedPictureList`
/// and of `jsesh.io.document.PicturesHeaderCodec`.
///
/// In the header, each picture is a property
/// `JSesh_picture_pic1 v0 <base64(description)|-> <svg> <rendering>`, where
/// `v0` is the version of the storage format (a picture in another version is
/// skipped), and `JSesh_max_picture_id` is the highest number ever used.
/// `svg` (the user's file) and `rendering` (its own size, `{"w":..,"h":..}`,
/// computed by JSesh) are base64-encoded, not compressed. They are kept as they
/// are; the port never parses the SVG itself.

/// One picture.
export interface EmbeddedPicture {
  /// `pic1`, `pic2`...
  code: string;
  /// A description, possibly empty.
  description: string;
  /// The user's SVG file, base64-encoded, as in the header.
  svg: string;
  /// The own size of the picture ([PictureRendering] as JSON), base64-encoded,
  /// as in the header.
  rendering: string;
}

/// The pictures of a document.
export interface EmbeddedPictures {
  /// The highest number ever given to a picture (numbers are not reused).
  maxId: number;
  /// The pictures, by increasing number.
  pictures: EmbeddedPicture[];
}

/// The own size of a picture, in SVG user units, as JSesh reads it.
export interface PictureRendering {
  w: number;
  h: number;
}

const MAX_ID = "JSesh_max_picture_id";
const PICTURE_PREFIX = "JSesh_picture_";
const NONE = "-";
/// The version of the storage format of a picture, its first field.
export const PICTURE_FORMAT_VERSION = "v0";

/// The number of a picture code (12 for `pic12`), if it is one.
export function pictureId(code: string): number | undefined {
  const m = /^pic([1-9][0-9]{0,8})$/.exec(code);
  return m === null ? undefined : Number(m[1]);
}

/// Reads the pictures from header properties. Malformed pictures, and
/// pictures in an unknown format version, are skipped (with a warning).
export function picturesFromMap(properties: Record<string, string>): EmbeddedPictures {
  const byId = new Map<number, EmbeddedPicture>();
  let maxId = 0;
  for (const [key, value] of Object.entries(properties)) {
    if (!key.startsWith(PICTURE_PREFIX)) continue;
    const code = key.substring(PICTURE_PREFIX.length);
    const id = pictureId(code);
    const parts = value.trim().split(/ +/);
    try {
      if (id === undefined || parts[0] !== PICTURE_FORMAT_VERSION || parts.length !== 4) throw new Error("malformed");
      byId.set(id, {
        code,
        description: parts[1] === NONE ? "" : decodeText(parts[1]!),
        svg: parts[2]!,
        rendering: parts[3]!,
      });
      maxId = Math.max(maxId, id);
    } catch {
      console.warn(`Malformed picture ${code} in document header`);
    }
  }
  const declared = Number.parseInt(properties[MAX_ID] ?? "", 10);
  if (Number.isFinite(declared)) maxId = Math.max(maxId, declared);
  const pictures = [...byId.entries()].sort(([a], [b]) => a - b).map(([, p]) => p);
  return { maxId, pictures };
}

/// The header properties of pictures (empty if there has never been one).
export function picturesToMap(pictures: EmbeddedPictures): Record<string, string> {
  const result: Record<string, string> = {};
  if (pictures.maxId > 0) result[MAX_ID] = String(pictures.maxId);
  for (const p of pictures.pictures) {
    const description = p.description === "" ? NONE : encodeText(p.description);
    result[PICTURE_PREFIX + p.code] = `${PICTURE_FORMAT_VERSION} ${description} ${p.svg} ${p.rendering}`;
  }
  return result;
}

/// The own size of a picture, as JSesh reads it from its SVG.
export function pictureRendering(picture: EmbeddedPicture): PictureRendering {
  return JSON.parse(decodeText(picture.rendering)) as PictureRendering;
}

function base64ToBytes(text: string): Uint8Array {
  const binary = atob(text);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

function decodeText(text: string): string {
  return new TextDecoder("utf-8", { fatal: true }).decode(base64ToBytes(text));
}

function encodeText(text: string): string {
  let binary = "";
  for (const b of new TextEncoder().encode(text)) binary += String.fromCharCode(b);
  return btoa(binary);
}

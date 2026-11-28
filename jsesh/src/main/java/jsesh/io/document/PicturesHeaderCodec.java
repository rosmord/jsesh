/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.io.document;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import jsesh.document.pictures.EmbeddedPicture;
import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.SvgPicture;
import jsesh.model.constants.JSeshInfoConstants;

/// Reads and writes the pictures of a document as header properties.
///
/// ```
/// ++JSesh_max_picture_id 2 +s
/// ++JSesh_picture_pic1 <version> <description> <svg> <rendering> +s
/// ```
///
/// - `version` is the version of the storage format of the picture
///   ([#FORMAT_VERSION]); a picture in another version is skipped when
///   reading, as JSesh doesn't know how its other fields are written;
/// - `description` is the description in UTF-8, base64-encoded, or `-` if
///   it is empty;
/// - `svg` is the user's SVG file, base64-encoded (not compressed, so that
///   it stays easy to recover);
/// - `rendering` is `{"w":...,"h":...}`, the own size of the picture as JSesh
///   reads it (SVG user units), base64-encoded. It is written for the
///   JavaScript port, which doesn't read the SVG itself; JSesh recomputes it at
///   each writing and ignores it when reading.
///
/// No value contains spaces. `JSesh_max_picture_id` is the highest number
/// ever given to a picture of the document. Older versions of JSesh ignore
/// these properties (and the `%picture` items).
public final class PicturesHeaderCodec {

    private static final Logger LOGGER = Logger.getLogger(PicturesHeaderCodec.class.getName());

    /// The property holding the highest picture number used.
    public static final String MAX_ID = JSeshInfoConstants.JSESH_INFO_PREFIX + "max_picture_id";

    /// The prefix of the properties holding one picture; the code follows.
    public static final String PICTURE_PREFIX = JSeshInfoConstants.JSESH_INFO_PREFIX + "picture_";

    /// The version of the storage format of a picture, its first field.
    public static final String FORMAT_VERSION = "v0";

    /// The size written for a picture JSesh can't read.
    private static final double UNKNOWN_SIZE = 100;

    private static final String NONE = "-";

    private PicturesHeaderCodec() {
    }

    /// Reads the pictures from header properties. Other properties are
    /// ignored; malformed pictures are skipped (and logged).
    public static EmbeddedPictureList fromHeader(Map<String, String> header) {
        EmbeddedPictureList list = new EmbeddedPictureList();
        for (Map.Entry<String, String> e : header.entrySet()) {
            if (e.getKey().startsWith(PICTURE_PREFIX)) {
                String code = e.getKey().substring(PICTURE_PREFIX.length());
                try {
                    list.put(decodePicture(code, e.getValue()));
                } catch (IllegalArgumentException ex) {
                    LOGGER.log(Level.WARNING, "Malformed picture " + code + " in document header", ex);
                }
            }
        }
        String maxId = header.get(MAX_ID);
        if (maxId != null) {
            try {
                list.raiseMaxId(Integer.parseInt(maxId.trim()));
            } catch (NumberFormatException ex) {
                LOGGER.log(Level.WARNING, "Malformed " + MAX_ID + " in document header: " + maxId);
            }
        }
        return list;
    }

    /// The header properties for a list of pictures; empty if the list has
    /// never held a picture.
    public static Map<String, String> toHeader(EmbeddedPictureList list) {
        Map<String, String> map = new TreeMap<>();
        if (list.getMaxId() > 0) {
            map.put(MAX_ID, Integer.toString(list.getMaxId()));
        }
        for (EmbeddedPicture picture : list.asList()) {
            map.put(PICTURE_PREFIX + picture.code(), encodePicture(picture));
        }
        return map;
    }

    /// The rendering data of a picture: its own size, as JSON.
    ///
    /// @param svg the SVG file.
    /// @return `{"w":...,"h":...}`, with four decimals at most.
    public static String renderingData(byte[] svg) {
        double w = UNKNOWN_SIZE;
        double h = UNKNOWN_SIZE;
        try {
            SvgPicture picture = SvgPicture.read(svg);
            w = picture.getWidth();
            h = picture.getHeight();
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "A picture can't be read; its size is unknown", e);
        }
        return "{\"w\":" + number(w) + ",\"h\":" + number(h) + "}";
    }

    private static String number(double value) {
        String text = String.format(Locale.ROOT, "%.4f", value);
        // Strip the useless zeros: 12.5000 -> 12.5, 12.0000 -> 12.
        text = text.replaceAll("0+$", "");
        return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
    }

    private static String encodePicture(EmbeddedPicture picture) {
        String description = picture.description().isEmpty() ? NONE : encode(picture.description());
        byte[] svg = picture.svg();
        byte[] rendering = renderingData(svg).getBytes(StandardCharsets.UTF_8);
        return FORMAT_VERSION + " " + description + " " + base64(svg) + " " + base64(rendering);
    }

    private static EmbeddedPicture decodePicture(String code, String value) {
        OptionalInt id = EmbeddedPictureList.idOf(code);
        if (id.isEmpty()) {
            throw new IllegalArgumentException("bad code " + code);
        }
        String[] parts = value.trim().split(" +");
        if (parts.length < 1 || !FORMAT_VERSION.equals(parts[0])) {
            throw new IllegalArgumentException("unknown format version " + parts[0]);
        }
        if (parts.length != 4) {
            throw new IllegalArgumentException("expected 4 fields, found " + parts.length);
        }
        String description = NONE.equals(parts[1]) ? "" : decode(parts[1]);
        // parts[3], the rendering data, is recomputed from the SVG.
        return new EmbeddedPicture(code, unbase64(parts[2]), description);
    }

    private static String base64(byte[] data) {
        return Base64.getEncoder().encodeToString(data);
    }

    /// @throws IllegalArgumentException if `text` is not valid base64.
    private static byte[] unbase64(String text) {
        return Base64.getDecoder().decode(text);
    }

    private static String encode(String text) {
        return base64(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String text) {
        return new String(unbase64(text), StandardCharsets.UTF_8);
    }
}

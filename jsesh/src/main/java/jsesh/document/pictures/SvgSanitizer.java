/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

import jsesh.utils.io.SecureXml;

/// Cleans an untrusted SVG file before it is given to the SVG library.
///
/// The SVG of a picture comes from the document, so anybody who sends a
/// `.gly` file chooses its bytes. This class reads it with the hardened XML
/// reader of [SecureXml] (no XXE), and writes a new SVG which keeps only:
///
/// - the SVG elements of a whitelist (shapes, groups, text, gradients,
///   patterns, clips, masks, markers, filters but `feImage`, `style`...);
///   `a` becomes `g`. Other elements, with their whole content, are dropped:
///   `script`, `foreignObject`, the elements of other namespaces (Inkscape,
///   Sodipodi...);
/// - the attributes without namespace, `xlink:href` and `xml:space`; never
///   the `on...` (event) attributes;
/// - links (`href`) to the document itself (`#id`), and, in an `image`,
///   embedded bitmaps (`data:image/png`, `jpeg`, `gif`, `webp`);
/// - `url(...)` values which point into the document (`url(#id)`): an
///   attribute or a `style` element with any other `url(...)`, or with an
///   `@import`, is dropped.
///
/// The result is UTF-8. It has the same geometry as the original file.
public final class SvgSanitizer {

    /// The SVG namespace.
    public static final String SVG_NS = "http://www.w3.org/2000/svg";
    private static final String XLINK_NS = "http://www.w3.org/1999/xlink";
    private static final String XML_NS = "http://www.w3.org/XML/1998/namespace";

    private static final Set<String> ELEMENTS = Set.of(
            "svg", "g", "defs", "symbol", "use", "switch",
            "path", "rect", "circle", "ellipse", "line", "polyline", "polygon",
            "text", "tspan", "textPath", "title", "desc",
            "linearGradient", "radialGradient", "stop", "pattern",
            "clipPath", "mask", "marker", "style", "image",
            "filter", "feBlend", "feColorMatrix", "feComponentTransfer", "feComposite",
            "feConvolveMatrix", "feDiffuseLighting", "feDisplacementMap", "feDistantLight",
            "feDropShadow", "feFlood", "feFuncA", "feFuncB", "feFuncG", "feFuncR",
            "feGaussianBlur", "feMerge", "feMergeNode", "feMorphology", "feOffset",
            "fePointLight", "feSpecularLighting", "feSpotLight", "feTile", "feTurbulence");

    private static final Pattern URL = Pattern.compile("url\\s*\\(\\s*['\"]?\\s*([^)'\"\\s]*)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern DATA_IMAGE = Pattern.compile(
            "data:image/(png|jpeg|jpg|gif|webp)[;,].*", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private SvgSanitizer() {
    }

    /// Cleans an SVG file.
    ///
    /// @param svg the SVG file, byte for byte.
    /// @return the cleaned SVG, in UTF-8.
    /// @throws IOException if the data is not well-formed XML, or its root is
    ///         not an SVG `svg` element.
    public static byte[] sanitize(byte[] svg) throws IOException {
        Handler handler = new Handler();
        try {
            XMLReader reader = SecureXml.newXmlReader();
            reader.setContentHandler(handler);
            reader.setErrorHandler(handler);
            reader.parse(new InputSource(new ByteArrayInputStream(svg)));
        } catch (SAXException e) {
            throw new IOException("Not a valid SVG file: " + e.getMessage(), e);
        }
        if (!handler.rootSeen) {
            throw new IOException("Not an SVG file: the root element is not <svg>");
        }
        return handler.out.toString().getBytes(StandardCharsets.UTF_8);
    }

    /// Is a value with `url(...)` references safe: do they all point into the
    /// document?
    static boolean urlsAreLocal(String value) {
        Matcher m = URL.matcher(value);
        while (m.find()) {
            if (!m.group(1).startsWith("#")) {
                return false;
            }
        }
        return true;
    }

    /// Is a CSS text (a `style` attribute or element) safe?
    static boolean cssIsSafe(String css) {
        String lower = css.toLowerCase(Locale.ROOT);
        return !lower.contains("@import") && !lower.contains("expression(")
                && !lower.contains("javascript:") && urlsAreLocal(css);
    }

    private static final class Handler extends DefaultHandler {

        private final StringBuilder out = new StringBuilder();
        /// Depth of the element being skipped (0: none).
        private int skipDepth = 0;
        private int depth = 0;
        private boolean rootSeen = false;
        /// Content of the current `style` element (checked when it ends).
        private StringBuilder styleText = null;
        /// The position in `out` where the current `style` element starts.
        private int styleStart = -1;

        @Override
        public void startElement(String uri, String localName, String qName, Attributes attributes)
                throws SAXException {
            depth++;
            if (skipDepth > 0) {
                return;
            }
            boolean svgNamespace = SVG_NS.equals(uri) || uri == null || uri.isEmpty();
            if (depth == 1) {
                if (!svgNamespace || !"svg".equals(localName)) {
                    throw new SAXException("the root element is not <svg>");
                }
                rootSeen = true;
            }
            String name = "a".equals(localName) ? "g" : localName;
            if (!svgNamespace || !ELEMENTS.contains(name)) {
                skipDepth = depth;
                return;
            }
            out.append('<').append(name);
            if (depth == 1) {
                out.append(" xmlns=\"").append(SVG_NS).append('"');
                out.append(" xmlns:xlink=\"").append(XLINK_NS).append('"');
            }
            for (int i = 0; i < attributes.getLength(); i++) {
                String attributeName = attributeName(name, attributes, i);
                if (attributeName != null) {
                    out.append(' ').append(attributeName).append("=\"");
                    escape(attributes.getValue(i), true);
                    out.append('"');
                }
            }
            out.append('>');
            if ("style".equals(name)) {
                styleText = new StringBuilder();
                styleStart = out.length();
            }
        }

        /// The name to write for an attribute, or `null` to drop it.
        private String attributeName(String element, Attributes attributes, int i) {
            String uri = attributes.getURI(i);
            String local = attributes.getLocalName(i);
            String value = attributes.getValue(i);
            String name;
            if (uri == null || uri.isEmpty()) {
                name = local;
            } else if (XLINK_NS.equals(uri) && "href".equals(local)) {
                name = "xlink:href";
            } else if (XML_NS.equals(uri) && "space".equals(local)) {
                name = "xml:space";
            } else {
                return null;
            }
            if (name.isEmpty() || name.toLowerCase(Locale.ROOT).startsWith("on")) {
                return null;
            }
            if (name.equals("href") || name.equals("xlink:href")) {
                String v = value.trim();
                boolean local_ = v.startsWith("#");
                boolean bitmap = "image".equals(element) && DATA_IMAGE.matcher(v).matches();
                return local_ || bitmap ? name : null;
            }
            if (name.equals("style")) {
                return cssIsSafe(value) ? name : null;
            }
            return urlsAreLocal(value) ? name : null;
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            if (skipDepth > 0) {
                if (depth == skipDepth) {
                    skipDepth = 0;
                }
                depth--;
                return;
            }
            String name = "a".equals(localName) ? "g" : localName;
            if ("style".equals(name) && styleText != null) {
                if (!cssIsSafe(styleText.toString())) {
                    // Drop the content of the style element.
                    out.setLength(styleStart);
                }
                styleText = null;
            }
            out.append("</").append(name).append('>');
            depth--;
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            if (skipDepth > 0 || depth == 0) {
                return;
            }
            if (styleText != null) {
                styleText.append(ch, start, length);
            }
            escape(new String(ch, start, length), false);
        }

        private void escape(String text, boolean attribute) {
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                switch (c) {
                    case '<' -> out.append("&lt;");
                    case '>' -> out.append("&gt;");
                    case '&' -> out.append("&amp;");
                    case '"' -> out.append(attribute ? "&quot;" : "\"");
                    default -> out.append(c);
                }
            }
        }

        @Override
        public void error(SAXParseException e) throws SAXException {
            throw e;
        }

        @Override
        public void fatalError(SAXParseException e) throws SAXException {
            throw e;
        }
    }
}

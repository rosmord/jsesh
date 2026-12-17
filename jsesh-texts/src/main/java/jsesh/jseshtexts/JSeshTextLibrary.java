/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jseshtexts;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import jsesh.model.tools.YODChoice;
import jsesh.model.transliteration.TransliterationEncoding;
import jsesh.model.transliteration.TransliterationUtilities;

/// Read access to the texts of the JSesh library, directly from the bundled zip file,
/// without exporting them first.
///
/// The library is read once, on first use. Only the `.gly` files are considered "texts".
/// Each text has a *title*, see [#extractTitle(String, String)].
public final class JSeshTextLibrary {

    private static final System.Logger LOGGER = System.getLogger(JSeshTextLibrary.class.getName());

    private static final String TEXTS_ZIP_RESOURCE = "jsesh-texts.zip";
    private static final String TEXT_EXTENSION = ".gly";

    /// How many lines are inspected when looking for a title.
    private static final int MAX_LINES_FOR_TITLE = 60;

    /// Transliteration in titles: Unicode, with the default choices of JSesh.
    private static final TransliterationEncoding TITLE_ENCODING =
            new TransliterationEncoding(true, YODChoice.UA7BD, true);

    /// A text of the library.
    ///
    /// @param path  path of the text inside the library (with `/` as separator), e.g. `jsesh-texts/Sinuhe.gly`.
    /// @param title the human-readable title: the alphabetic text of the first line which has some, or the file name.
    public record Entry(String path, String title) {
    }

    private static JSeshTextLibrary instance;

    private final Map<String, byte[]> contents;
    private final List<Entry> entries;

    private JSeshTextLibrary(Map<String, byte[]> contents) {
        this.contents = contents;
        List<Entry> list = new ArrayList<>();
        for (Map.Entry<String, byte[]> e : contents.entrySet()) {
            String text = new String(e.getValue(), StandardCharsets.UTF_8);
            list.add(new Entry(e.getKey(), extractTitle(e.getKey(), text)));
        }
        Collator collator = Collator.getInstance();
        list.sort(Comparator.comparing(Entry::title, collator)
                .thenComparing(Entry::path));
        this.entries = Collections.unmodifiableList(list);
    }

    /// @return the library bundled with the software.
    public static synchronized JSeshTextLibrary getInstance() {
        if (instance == null) {
            long start = System.nanoTime();
            instance = new JSeshTextLibrary(readZip());
            long millis = (System.nanoTime() - start) / 1_000_000;
            LOGGER.log(Level.DEBUG, () -> "Text library read: " + instance.entries.size()
                    + " texts in " + millis + " ms");
        }
        return instance;
    }

    /// @return all the texts, sorted alphabetically by title.
    public List<Entry> getEntries() {
        return entries;
    }

    /// Raw content of a text.
    ///
    /// @param path path of the text, as in [Entry#path()].
    /// @return a copy of the bytes of the text file.
    /// @throws IllegalArgumentException if there is no such text.
    public byte[] readBytes(String path) {
        byte[] bytes = contents.get(path);
        if (bytes == null) {
            throw new IllegalArgumentException("No such text in the library: " + path);
        }
        return bytes.clone();
    }

    /// Compute the title of a text.
    ///
    /// The title is the alphabetic text at the start of the first line which has some:
    /// from the first text segment (`+b`, `+i`, `+l`, `+t`...) of the line, the consecutive
    /// text segments are joined, up to the first element which is not alphabetic text
    /// (hieroglyphs, line break...). Segments separated by a switch back to signs (`+s-`)
    /// are joined with a space, and transliteration (`+t`) is converted to Unicode.
    /// Header lines (`++...`) are skipped. If no line has any non-blank alphabetic text,
    /// the title is the file name without its extension.
    ///
    /// For instance, `+bAutobiographie de +tWni+s-!` gives `Autobiographie de Wnj`
    /// (with the Unicode yod).
    ///
    /// @param path        path or file name of the text.
    /// @param fileContent content of the text file (already decoded).
    /// @return the title, never empty.
    public static String extractTitle(String path, String fileContent) {
        String[] lines = fileContent.split("\r\n|\r|\n", MAX_LINES_FOR_TITLE + 1);
        for (int i = 0; i < lines.length && i < MAX_LINES_FOR_TITLE; i++) {
            String line = lines[i];
            if (line.startsWith("++") || line.startsWith("+O")) {
                continue;
            }
            String title = leadingAlphabeticText(line);
            if (title != null) {
                return title;
            }
        }
        return fileNameWithoutExtension(path);
    }

    /// @return the alphabetic text which starts at the first text segment of a line
    /// (see [#extractTitle(String, String)]), or null if it is blank.
    private static String leadingAlphabeticText(String line) {
        int pos = firstTextSwitch(line);
        if (pos == -1) {
            return null;
        }
        StringBuilder result = new StringBuilder();
        while (pos != -1) {
            char code = line.charAt(pos + 1);
            int end = nextSwitch(line, pos + 2);
            String segment = line.substring(pos + 2, end).replace("\\+", "+");
            if (code == 't') {
                segment = TransliterationUtilities.getActualTransliterationString(segment, TITLE_ENCODING);
            }
            result.append(segment);
            pos = -1;
            if (end + 1 < line.length()) {
                if (isTextCode(line.charAt(end + 1))) {
                    // Direct switch to another font: the segments are glued.
                    pos = end;
                } else if (line.charAt(end + 1) == 's') {
                    // Back to signs: go on only if the next item is text again.
                    int next = end + 2;
                    while (next < line.length() && (line.charAt(next) == '-' || line.charAt(next) == ' ')) {
                        next++;
                    }
                    if (next + 1 < line.length() && line.charAt(next) == '+' && isTextCode(line.charAt(next + 1))) {
                        result.append(' ');
                        pos = next;
                    }
                }
            }
        }
        String title = result.toString().strip().replaceAll("\\s+", " ");
        return title.isEmpty() ? null : title;
    }

    /// @return the position of the first `+x` switch to alphabetic text in the line, or -1.
    private static int firstTextSwitch(String line) {
        int pos = nextSwitch(line, 0);
        while (pos < line.length()) {
            if (pos + 1 < line.length() && isTextCode(line.charAt(pos + 1))) {
                return pos;
            }
            pos = nextSwitch(line, pos + 1);
        }
        return -1;
    }

    /// @return the position of the next unescaped `+` from `from` on, or the length of the line.
    private static int nextSwitch(String line, int from) {
        int pos = line.indexOf('+', from);
        while (pos > 0 && line.charAt(pos - 1) == '\\') {
            pos = line.indexOf('+', pos + 1);
        }
        return pos == -1 ? line.length() : pos;
    }

    private static boolean isTextCode(char code) {
        return code == 'b' || code == 'i' || code == 'l' || code == 'o' || code == 'u' || code == 't';
    }

    private static String fileNameWithoutExtension(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static Map<String, byte[]> readZip() {
        Map<String, byte[]> result = new LinkedHashMap<>();
        try (InputStream in = JSeshTextLibrary.class.getResourceAsStream(TEXTS_ZIP_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Resource " + TEXTS_ZIP_RESOURCE + " not found");
            }
            try (ZipInputStream zip = new ZipInputStream(in)) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    if (!entry.isDirectory() && entry.getName().toLowerCase().endsWith(TEXT_EXTENSION)) {
                        ByteArrayOutputStream out = new ByteArrayOutputStream();
                        zip.transferTo(out);
                        result.put(entry.getName(), out.toByteArray());
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return result;
    }
}

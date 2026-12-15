/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.TreeMap;

import org.qenherkhopeshef.observable.ObservableEventListener;
import org.qenherkhopeshef.observable.ObservableEventSupport;

import jsesh.model.ModelElement;
import jsesh.model.ModelElementDeepAdapter;
import jsesh.model.Picture;

/// The pictures stored in one document.
///
/// Each picture gets the code `pic<n>`, where `n` is one more than the highest
/// number ever used in the document ([#getMaxId()]). Removing a picture does
/// **not** free its number, so an old copy of the text never silently shows
/// another picture (as for [jsesh.document.embeddedsigns.EmbeddedSignList]).
///
/// The list keeps the pictures the text doesn't use any more, so that an
/// undone deletion finds its picture again. Only the pictures used are written
/// in the file.
///
/// The list is observable; changes are not undoable.
public final class EmbeddedPictureList {

    /// The prefix of all picture codes.
    public static final String CODE_PREFIX = "pic";

    private final TreeMap<Integer, EmbeddedPicture> pictures = new TreeMap<>();
    private int maxId = 0;
    private final ObservableEventSupport<EmbeddedPictureListChangedEvent> eventSupport = new ObservableEventSupport<>();

    /// Is `code` of the form `pic<n>`, with `n > 0`.
    public static boolean isPictureCode(String code) {
        return idOf(code).isPresent();
    }

    /// The number of a picture code: 12 for `pic12`.
    public static OptionalInt idOf(String code) {
        if (code == null || !code.startsWith(CODE_PREFIX) || code.length() == CODE_PREFIX.length()) {
            return OptionalInt.empty();
        }
        String digits = code.substring(CODE_PREFIX.length());
        if (!digits.chars().allMatch(c -> c >= '0' && c <= '9') || digits.startsWith("0")
                || digits.length() > 9) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(Integer.parseInt(digits));
    }

    /// The codes of the pictures (`%picture[ref=...]`) used in a text or a
    /// part of it, in the order of the text.
    ///
    /// @param element a text, or any element of a text.
    /// @return the codes, without duplicates.
    public static Set<String> usedIn(ModelElement element) {
        Set<String> codes = new LinkedHashSet<>();
        element.accept(new ModelElementDeepAdapter() {
            @Override
            public void visitPicture(Picture picture) {
                codes.add(picture.getRef());
            }
        });
        return codes;
    }

    /// Adds a new picture, with a fresh code.
    ///
    /// @param svg         the SVG file, byte for byte.
    /// @param description a description, or `null`.
    /// @return the new picture.
    public EmbeddedPicture add(byte[] svg, String description) {
        int id = maxId + 1;
        EmbeddedPicture picture = new EmbeddedPicture(CODE_PREFIX + id, svg, description);
        pictures.put(id, picture);
        maxId = id;
        eventSupport.fireEvent(new EmbeddedPictureListChangedEvent(picture.code()));
        return picture;
    }

    /// Puts a picture with its own code, replacing any picture with the same
    /// code.
    ///
    /// Used when reading a document. [#getMaxId()] grows if needed.
    public void put(EmbeddedPicture picture) {
        int id = idOf(picture.code()).getAsInt();
        pictures.put(id, picture);
        maxId = Math.max(maxId, id);
        eventSupport.fireEvent(new EmbeddedPictureListChangedEvent(picture.code()));
    }

    /// Raises the highest number used so far. A smaller value is ignored.
    public void raiseMaxId(int id) {
        maxId = Math.max(maxId, id);
    }

    /// The highest number ever used for a picture of this document.
    public int getMaxId() {
        return maxId;
    }

    /// The picture with this code, if any.
    public Optional<EmbeddedPicture> get(String code) {
        OptionalInt id = idOf(code);
        if (id.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(pictures.get(id.getAsInt()));
    }

    /// Is there a picture with this code.
    public boolean contains(String code) {
        return get(code).isPresent();
    }

    /// Removes a picture. Its number is not reused.
    ///
    /// @return true if a picture was removed.
    public boolean remove(String code) {
        OptionalInt id = idOf(code);
        if (id.isEmpty() || pictures.remove(id.getAsInt()) == null) {
            return false;
        }
        eventSupport.fireEvent(new EmbeddedPictureListChangedEvent(code));
        return true;
    }

    /// Changes the description of a picture.
    ///
    /// @return the updated picture.
    /// @throws IllegalArgumentException if there is no such picture.
    public EmbeddedPicture updateDescription(String code, String description) {
        EmbeddedPicture old = get(code).orElseThrow(() -> new IllegalArgumentException("No picture " + code));
        return replace(old.withDescription(description));
    }

    /// Replaces the SVG of a picture (the code and the description are kept).
    ///
    /// @return the updated picture.
    /// @throws IllegalArgumentException if there is no such picture.
    public EmbeddedPicture updateSvg(String code, byte[] svg) {
        EmbeddedPicture old = get(code).orElseThrow(() -> new IllegalArgumentException("No picture " + code));
        return replace(new EmbeddedPicture(code, svg, old.description()));
    }

    private EmbeddedPicture replace(EmbeddedPicture updated) {
        pictures.put(idOf(updated.code()).getAsInt(), updated);
        eventSupport.fireEvent(new EmbeddedPictureListChangedEvent(updated.code()));
        return updated;
    }

    /// A new list holding the pictures of this one whose codes are in
    /// `codes`, with the same [#getMaxId()].
    ///
    /// Used to write only the pictures a text uses.
    public EmbeddedPictureList restrictedTo(Collection<String> codes) {
        EmbeddedPictureList result = new EmbeddedPictureList();
        for (EmbeddedPicture p : pictures.values()) {
            if (codes.contains(p.code())) {
                result.put(p);
            }
        }
        result.raiseMaxId(maxId);
        return result;
    }

    /// Plans the addition of pictures coming from another document, for
    /// instance with pasted text. Changes nothing (see [EmbeddedPictureImport]).
    ///
    /// - A picture whose SVG is the same, byte for byte, as a picture of this
    ///   list takes the code of that picture. The picture with the same code
    ///   is preferred, so copying and pasting in one document changes
    ///   nothing.
    /// - The other pictures get new codes, after [#getMaxId()], and keep their
    ///   description. Incoming pictures with the same SVG share one new
    ///   picture.
    public EmbeddedPictureImport planImport(Collection<EmbeddedPicture> incoming) {
        Map<String, String> renaming = new LinkedHashMap<>();
        List<EmbeddedPicture> added = new ArrayList<>();
        int next = maxId;
        for (EmbeddedPicture p : incoming) {
            byte[] svg = p.svg();
            Optional<EmbeddedPicture> same = get(p.code()).filter(t -> t.hasSameSvg(svg))
                    .or(() -> pictures.values().stream().filter(t -> t.hasSameSvg(svg)).findFirst())
                    .or(() -> added.stream().filter(t -> t.hasSameSvg(svg)).findFirst());
            String code;
            if (same.isPresent()) {
                code = same.get().code();
            } else {
                next++;
                code = CODE_PREFIX + next;
                added.add(p.withCode(code));
            }
            if (!code.equals(p.code())) {
                renaming.put(p.code(), code);
            }
        }
        return new EmbeddedPictureImport(this, maxId, renaming, added);
    }

    /// The pictures, by increasing number.
    public List<EmbeddedPicture> asList() {
        return Collections.unmodifiableList(new ArrayList<>(pictures.values()));
    }

    public boolean isEmpty() {
        return pictures.isEmpty();
    }

    public int size() {
        return pictures.size();
    }

    public void addListener(ObservableEventListener<? super EmbeddedPictureListChangedEvent> listener) {
        eventSupport.addListener(listener);
    }

    public void removeListener(ObservableEventListener<? super EmbeddedPictureListChangedEvent> listener) {
        eventSupport.removeListener(listener);
    }
}

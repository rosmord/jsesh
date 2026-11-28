/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.qenherkhopeshef.observable.ObservableEventListener;
import org.qenherkhopeshef.observable.ObservableEventSupport;

/// The pictures of one document, read and kept ready to be drawn.
///
/// It can be re-bound to another document's list with
/// [#bind(EmbeddedPictureList)], for views which load another document. It
/// fires an [EmbeddedPictureListChangedEvent] whenever its pictures change, so
/// that the views can be laid out again.
public final class PictureRepository implements PictureSource {

    private static final Logger LOGGER = Logger.getLogger(PictureRepository.class.getName());

    private EmbeddedPictureList pictures;
    /// The pictures read so far; an unreadable picture is stored as empty.
    private final Map<String, Optional<SvgPicture>> cache = new HashMap<>();
    private final ObservableEventSupport<EmbeddedPictureListChangedEvent> eventSupport = new ObservableEventSupport<>();
    private final ObservableEventListener<EmbeddedPictureListChangedEvent> listListener = this::pictureChanged;

    /// A repository for the given list.
    public PictureRepository(EmbeddedPictureList pictures) {
        this.pictures = pictures;
        pictures.addListener(listListener);
    }

    /// An empty repository, to be bound later.
    public PictureRepository() {
        this(new EmbeddedPictureList());
    }

    /// Uses the pictures of another list (for instance, when a view loads a
    /// new document).
    public void bind(EmbeddedPictureList newPictures) {
        if (newPictures == pictures) {
            return;
        }
        pictures.removeListener(listListener);
        pictures = newPictures;
        pictures.addListener(listListener);
        cache.clear();
        eventSupport.fireEvent(new EmbeddedPictureListChangedEvent(null));
    }

    @Override
    public Optional<EmbeddedPictureList> getPictureList() {
        return Optional.of(pictures);
    }

    @Override
    public synchronized Optional<SvgPicture> get(String ref) {
        return cache.computeIfAbsent(ref, this::read);
    }

    private Optional<SvgPicture> read(String ref) {
        Optional<EmbeddedPicture> picture = pictures.get(ref);
        if (picture.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(SvgPicture.read(picture.get().svg()));
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Picture " + ref + " can't be read", e);
            return Optional.empty();
        }
    }

    private synchronized void pictureChanged(EmbeddedPictureListChangedEvent event) {
        cache.remove(event.code());
        eventSupport.fireEvent(event);
    }

    public void addListener(ObservableEventListener<EmbeddedPictureListChangedEvent> listener) {
        eventSupport.addListener(listener);
    }

    public void removeListener(ObservableEventListener<EmbeddedPictureListChangedEvent> listener) {
        eventSupport.removeListener(listener);
    }
}

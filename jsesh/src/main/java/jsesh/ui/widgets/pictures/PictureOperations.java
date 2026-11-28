/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.widgets.pictures;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import org.qenherkhopeshef.swingUtils.portableFileDialog.FileExtensionFilter;
import org.qenherkhopeshef.swingUtils.portableFileDialog.FileOperationResult;
import org.qenherkhopeshef.swingUtils.portableFileDialog.PortableFileDialog;
import org.qenherkhopeshef.swingUtils.portableFileDialog.PortableFileDialogFactory;

import jsesh.document.pictures.EmbeddedPicture;
import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.SvgPicture;
import jsesh.model.HieroglyphicText;
import jsesh.model.ModelElementDeepAdapter;
import jsesh.model.Picture;
import jsesh.resources.JSeshMessages;
import jsesh.utils.preferences.JSeshPreferenceKeys;
import jsesh.utils.preferences.JSeshPreferencesRoot;

/// The user interactions on the pictures stored in a document
/// (`%picture[ref=pic1]`): adding a picture from an SVG file, replacing its
/// SVG, editing its description, removing it, exporting the files.
///
/// Each method shows its own dialogs, relative to a parent component. They
/// are shared by [PicturesDialog] and the menu actions of the application.
public final class PictureOperations {

    private PictureOperations() {
    }

    /// Asks for an SVG file and adds it to the pictures, with an empty
    /// description.
    ///
    /// The folder of the last SVG file chosen is remembered (in the user
    /// preferences), and used as the starting point next time.
    ///
    /// @param parent    the parent of the dialogs.
    /// @param pictures  the list to add the picture to.
    /// @param directory the directory to start from if no folder has been
    ///                  remembered yet, or `null`.
    /// @return the new picture, or nothing if the user cancelled or the file
    ///         couldn't be read (an error message has then been shown).
    public static Optional<EmbeddedPicture> addFromSvgFile(Component parent, EmbeddedPictureList pictures,
            File directory) {
        return chooseSvg(parent, directory).map(svg -> pictures.add(svg, ""));
    }

    /// Asks for an SVG file and puts it in place of the SVG of a picture (its
    /// code and description are kept, so the text shows the new drawing).
    ///
    /// @return the updated picture, or nothing if the user cancelled.
    public static Optional<EmbeddedPicture> replaceSvg(Component parent, EmbeddedPictureList pictures, String code,
            File directory) {
        if (!pictures.contains(code)) {
            return Optional.empty();
        }
        return chooseSvg(parent, directory).map(svg -> pictures.updateSvg(code, svg));
    }

    /// Asks for an SVG file, reads it and checks that it can be drawn.
    private static Optional<byte[]> chooseSvg(Component parent, File directory) {
        PortableFileDialog chooser = PortableFileDialogFactory.createFileOpenDialog(parent);
        chooser.setTitle(JSeshMessages.getString("pictures.chooseSvg.title"));
        chooser.setFileFilters(new FileExtensionFilter[] {
                new FileExtensionFilter("svg", JSeshMessages.getString("pictures.svgFiles")) });
        File startDirectory = lastSvgDirectory();
        if (startDirectory == null) {
            startDirectory = directory;
        }
        if (startDirectory != null) {
            chooser.setCurrentDirectory(startDirectory);
        }
        if (chooser.show() != FileOperationResult.OK || chooser.getSelectedFile() == null) {
            return Optional.empty();
        }
        File file = chooser.getSelectedFile();
        rememberSvgDirectory(file.getParentFile());
        try {
            byte[] svg = Files.readAllBytes(file.toPath());
            SvgPicture.read(svg);
            return Optional.of(svg);
        } catch (IOException | RuntimeException e) {
            JOptionPane.showMessageDialog(parent,
                    JSeshMessages.format("pictures.readError.message", file.getName()),
                    JSeshMessages.getString("pictures.readError.title"), JOptionPane.ERROR_MESSAGE);
            return Optional.empty();
        }
    }

    /// The folder SVG pictures were last added from, if it still exists.
    private static File lastSvgDirectory() {
        try {
            String path = JSeshPreferencesRoot.getPreferences().get(JSeshPreferenceKeys.PICTURES_DIRECTORY, null);
            if (path != null) {
                File dir = new File(path);
                if (dir.isDirectory()) {
                    return dir;
                }
            }
        } catch (RuntimeException e) {
            // preferences unavailable: just start from the default folder.
        }
        return null;
    }

    private static void rememberSvgDirectory(File dir) {
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        try {
            JSeshPreferencesRoot.getPreferences().put(JSeshPreferenceKeys.PICTURES_DIRECTORY, dir.getAbsolutePath());
        } catch (RuntimeException e) {
            // not being able to remember the folder is harmless.
        }
    }

    /// Lets the user change the description of a picture.
    ///
    /// @return the updated picture, or nothing if the user cancelled.
    public static Optional<EmbeddedPicture> editDescription(Component parent, EmbeddedPictureList pictures,
            String code) {
        Optional<EmbeddedPicture> picture = pictures.get(code);
        if (picture.isEmpty()) {
            return Optional.empty();
        }
        JTextArea area = new JTextArea(picture.get().description(), 4, 30);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.add(new JLabel(JSeshMessages.getString("pictures.description.label")), BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);
        int answer = JOptionPane.showConfirmDialog(parent, panel,
                JSeshMessages.format("pictures.edit.title", code), JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return Optional.empty();
        }
        return Optional.of(pictures.updateDescription(code, area.getText()));
    }

    /// Removes a picture, after a warning if the text uses it.
    ///
    /// @param text the text of the document, to count the uses of the picture.
    /// @return true if the picture was removed.
    public static boolean remove(Component parent, EmbeddedPictureList pictures, HieroglyphicText text,
            String code) {
        int uses = countUses(text, code);
        String message = uses == 0
                ? JSeshMessages.format("pictures.remove.unused", code)
                : JSeshMessages.format("pictures.remove.used", code, Integer.toString(uses));
        int answer = JOptionPane.showConfirmDialog(parent, message,
                JSeshMessages.getString("pictures.remove.title"), JOptionPane.OK_CANCEL_OPTION,
                uses == 0 ? JOptionPane.QUESTION_MESSAGE : JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.OK_OPTION && pictures.remove(code);
    }

    /// The number of `%picture` items of a text which show a picture.
    public static int countUses(HieroglyphicText text, String code) {
        List<String> refs = new ArrayList<>();
        text.accept(new ModelElementDeepAdapter() {
            @Override
            public void visitPicture(Picture picture) {
                refs.add(picture.getRef());
            }
        });
        return Collections.frequency(refs, code);
    }

    /// Asks for a folder and writes one `pic<n>.svg` file per picture in it
    /// (the user's original files).
    ///
    /// @param directory the directory to start from, or `null`.
    /// @return the folder written to, or nothing if the user cancelled or
    ///         writing failed (an error message has then been shown).
    public static Optional<File> exportSvgFiles(Component parent, EmbeddedPictureList pictures, File directory) {
        if (pictures.isEmpty()) {
            JOptionPane.showMessageDialog(parent, JSeshMessages.getString("pictures.export.none"));
            return Optional.empty();
        }
        PortableFileDialog chooser = PortableFileDialogFactory.createDirectorySaveDialog(parent);
        chooser.setTitle(JSeshMessages.getString("pictures.export.title"));
        if (directory != null) {
            chooser.setCurrentDirectory(directory);
        }
        if (chooser.show() != FileOperationResult.OK || chooser.getSelectedFile() == null) {
            return Optional.empty();
        }
        File folder = chooser.getSelectedFile();
        long existing = pictures.asList().stream().filter(p -> svgFile(folder, p).exists()).count();
        if (existing > 0) {
            int answer = JOptionPane.showConfirmDialog(parent,
                    JSeshMessages.format("pictures.export.overwrite", Long.toString(existing), folder.getName()),
                    JSeshMessages.getString("pictures.export.title"), JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return Optional.empty();
            }
        }
        try {
            for (EmbeddedPicture p : pictures.asList()) {
                Files.write(svgFile(folder, p).toPath(), p.svg());
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, JSeshMessages.format("pictures.export.error", e.getMessage()),
                    JSeshMessages.getString("pictures.export.title"), JOptionPane.ERROR_MESSAGE);
            return Optional.empty();
        }
        JOptionPane.showMessageDialog(parent,
                JSeshMessages.format("pictures.export.done", Integer.toString(pictures.size()), folder.getPath()));
        return Optional.of(folder);
    }

    private static File svgFile(File folder, EmbeddedPicture picture) {
        return new File(folder, picture.code() + ".svg");
    }

    /// A small image of a picture, for lists.
    ///
    /// @param picture the picture.
    /// @param size    the largest side of the image, in pixels.
    /// @return the icon; an empty grey square if the picture can't be read.
    public static ImageIcon thumbnail(EmbeddedPicture picture, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            SvgPicture svg = SvgPicture.read(picture.svg());
            svg.draw(g, size, size);
        } catch (IOException | RuntimeException e) {
            g.setColor(Color.LIGHT_GRAY);
            g.drawRect(0, 0, size - 1, size - 1);
            g.drawLine(0, 0, size - 1, size - 1);
            g.drawLine(0, size - 1, size - 1, 0);
        } finally {
            g.dispose();
        }
        return new ImageIcon(image);
    }
}

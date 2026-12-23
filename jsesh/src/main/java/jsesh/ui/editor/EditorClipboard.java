/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.util.Objects;
import java.util.Optional;

import org.qenherkhopeshef.swingUtils.PortableToolKit;

import jsesh.document.embeddedsigns.EmbeddedSignImport;
import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.io.mdc.SimpleMdCConverter;
import jsesh.document.embeddedsigns.EmbeddedSignShapeRepository;
import jsesh.document.pictures.EmbeddedPictureImport;
import jsesh.model.HieroglyphicText;
import jsesh.model.ListOfTopItems;
import jsesh.model.unicode.MdCToUnicodeConverter;
import jsesh.ui.clipboard.JSeshFragment;
import jsesh.ui.clipboard.JSeshPasteFlavors;
import jsesh.ui.clipboard.MDCModelTransferable;

/// Copy, cut and paste for one editor, through the system clipboard.
///
/// Obtained from the editor ([JMDCEditor#clipboard()]).
public final class EditorClipboard {

    private static final Logger LOGGER = System.getLogger(EditorClipboard.class.getName());

    private final JMDCEditor editor;

    /// Builds the transferables copied to the clipboard.
    private MDCModelTransferableBroker transferableBroker = new SimpleMDCModelTransferableBroker();

    EditorClipboard(JMDCEditor editor) {
        this.editor = editor;
    }

    /// Copies the selection to the clipboard, in all the formats the broker
    /// proposes.
    public void copy() {
        HieroglyphicText top = editor.getWorkflow().getSelectionAsHieroglyphicText();
        MDCModelTransferable transferable = transferableBroker
                .buildTransferable(top, editor.getRenderContext());
        setContents(transferable);
    }

    /// Copies the selection to the clipboard, in the given formats only.
    ///
    /// @param dataFlavors the formats wanted.
    public void copy(DataFlavor[] dataFlavors) {
        HieroglyphicText top = editor.getWorkflow().getSelectionAsHieroglyphicText();
        MDCModelTransferable transferable = transferableBroker
                .buildTransferable(top, editor.getRenderContext(), dataFlavors);
        setContents(transferable);
    }

    /// Copies the selection as simple MdC: only the basic constructs of the
    /// Manuel de Codage, with no sign lost (see [SimpleMdCConverter]).
    public void copyAsSimpleMdC() {
        HieroglyphicText top = editor.getWorkflow().getSelectionAsHieroglyphicText();
        EmbeddedSignList signs = EmbeddedSignShapeRepository
                .find(editor.getRenderContext().hieroglyphShapeRepository())
                .orElseGet(EmbeddedSignList::new);
        setContents(new StringSelection(new SimpleMdCConverter(signs).toSimpleMdC(top)));
    }

    /// Copies the selection as plain Unicode text.
    public void copyAsUnicode() {
        copyAsUnicode(false);
    }

    /// Copies the selection as Unicode text, with the Unicode format controls
    /// for the groups.
    public void copyAsUnicodeWithFormatControls() {
        copyAsUnicode(true);
    }

    private void copyAsUnicode(boolean useFormatChars) {
        HieroglyphicText top = editor.getWorkflow().getSelectionAsHieroglyphicText();
        MdCToUnicodeConverter converter = new MdCToUnicodeConverter();
        converter.setIncludeFormatControlChars(useFormatChars);
        converter.setIncludeApproximations(transferableBroker.isUnicodeApproximationsWanted());
        converter.setTextDirection(editor.getTextDirection());
        setContents(new StringSelection(converter.convertToPlainUnicode(top)));
    }

    /// Copies the selection, then removes it from the text.
    public void cut() {
        copy();
        editor.getWorkflow().removeSelectedText();
    }

    /// Pastes the content of the clipboard at the cursor.
    ///
    /// Supports text copied from JSesh editors, and plain text from other
    /// software. (Pasting plain text as Manuel de Codage, or basic HTML, might
    /// come later.)
    ///
    /// Text which uses signs embedded in its document (`sign1`...) comes with
    /// these signs ([JSeshFragment]). They are added to the signs of this
    /// editor's document (if its shape repository has them, see
    /// [EmbeddedSignShapeRepository#find]), and the codes of the pasted text
    /// are renumbered to match. A sign whose SVG is already in the document is
    /// not added twice. Embedded pictures work the same way.
    public void paste() {
        Clipboard clipboard = PortableToolKit.createToolkit().getSystemClipboard();
        try {
            Transferable t = clipboard.getContents(editor);
            if (t != null) {
                if (t.isDataFlavorSupported(JSeshPasteFlavors.JSeshFragmentFlavor)) {
                    pasteFragment((JSeshFragment) t.getTransferData(JSeshPasteFlavors.JSeshFragmentFlavor));
                } else if (t.isDataFlavorSupported(JSeshPasteFlavors.ListOfTopItemsFlavor)) {
                    ListOfTopItems l = (ListOfTopItems) t
                            .getTransferData(JSeshPasteFlavors.ListOfTopItemsFlavor);
                    editor.getWorkflow().insertElements(l);
                } else if (t.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                    String string = (String) t.getTransferData(DataFlavor.stringFlavor);
                    editor.getWorkflow().insertPlainText(string);
                }
            }
        } catch (IllegalStateException | UnsupportedFlavorException | IOException exception) {
            LOGGER.log(Level.WARNING, "Paste failed", exception);
        }
    }

    /// Pastes text with its embedded signs and pictures. They are added only
    /// if the text could be inserted. Without embedded signs (or pictures) in
    /// this editor, the codes are pasted as they are.
    private void pasteFragment(JSeshFragment fragment) {
        Optional<EmbeddedSignImport> plan = EmbeddedSignShapeRepository
                .find(editor.getRenderContext().hieroglyphShapeRepository())
                .map(fragment::adaptTo);
        Optional<EmbeddedPictureImport> picturePlan = editor.getPictureSource().getPictureList()
                .map(fragment::adaptPicturesTo);
        if (editor.getWorkflow().insertElements(fragment.items())) {
            plan.ifPresent(EmbeddedSignImport::commit);
            picturePlan.ifPresent(EmbeddedPictureImport::commit);
        }
    }

    private static void setContents(Transferable transferable) {
        PortableToolKit.createToolkit().getSystemClipboard().setContents(transferable, null);
    }

    /// @return the object which builds the transferables copied to the clipboard.
    public MDCModelTransferableBroker getTransferableBroker() {
        return transferableBroker;
    }

    /// Sets the object which builds the transferables copied to the clipboard.
    ///
    /// The default broker uses default values, and can't be customised. The
    /// JSesh application uses its own broker, built from its preferences.
    ///
    /// (A factory method to share preferences between editors in a consistent
    /// way might be useful.)
    ///
    /// @param transferableBroker the new broker, not null.
    public void setTransferableBroker(MDCModelTransferableBroker transferableBroker) {
        this.transferableBroker = Objects.requireNonNull(transferableBroker);
    }
}

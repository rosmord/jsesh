/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.text;

import java.awt.event.ActionEvent;
import java.util.Optional;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.model.PictureParameters;
import jsesh.resources.JSeshMessages;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.widgets.pictures.PictureOperations;

/// Puts another SVG file in place of the drawing of the picture at the cursor
/// (see [EditPictureAction] for which one it is). The picture keeps its code, so
/// every `%picture` of the document which shows it changes.
///
/// It is in the context menu; in the menu bar, the same operation is in
/// *File ▸ Document Resources… ▸ Pictures*.
@SuppressWarnings("serial")
public class ReplacePictureAction extends AbstractCoreViewAction {

    public static final String ID = "text.replacePicture";

    public ReplacePictureAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> {
            JMDCEditor editor = v.getEditor();
            Optional<PictureParameters> current = editor.getWorkflow().pictures().getParametersAtCaret();
            if (current.isEmpty()) {
                JOptionPane.showMessageDialog(editor, BundleHelper.getInstance().getLabel("picture.edit.none"));
                return;
            }
            String code = current.get().ref();
            if (!v.getPictures().contains(code)) {
                JOptionPane.showMessageDialog(editor, JSeshMessages.format("picture.replace.missing", code));
                return;
            }
            PictureOperations.replaceSvg(editor, v.getPictures(), code, getCurrentDirectory());
            editor.requestFocusInWindow();
        });
    }
}

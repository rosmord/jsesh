/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;
import java.io.File;
import java.util.Objects;

import com.formdev.flatlaf.util.UIScale;

import jhd.applicationframework.app.Application;
import jsesh.appli.JSeshStartup;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.actions.text.PictureInsertion;
import jsesh.appli.dialogs.DocumentResourcesDialog;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.document.HieroglyphicTextModel;
import jsesh.render.draw.MDCIconFactory;
import jsesh.ui.widgets.embeddedsigns.EmbeddedSignsPanel;
import jsesh.ui.widgets.pictures.PicturesPanel;

/// Opens the *Document Resources* window: the text-specific signs, the
/// pictures and the sign ids of the document. See [DocumentResourcesDialog].
///
/// It replaces, in the menus, the *Document Resources* submenu (Text-Specific
/// Signs, Add from SVG, Export as SVG, Import new Sign, Number Signs, Remove
/// Sign Ids).
@SuppressWarnings("serial")
public class DocumentResourcesAction extends AbstractCoreViewAction {

    public static final String ID = "file.documentResources";

    public DocumentResourcesAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> {
            MDCIconFactory icons = new MDCIconFactory(v.getHieroglyphResources().hieroglyphShapeRepository());
            icons.setCadratHeight(UIScale.scale(JSeshStartup.ACTION_ICON_HEIGHT));
            HieroglyphicTextModel textModel = v.getEditor().getHieroglyphicTextModel();
            DocumentResourcesDialog[] dialog = new DocumentResourcesDialog[1];
            File directory = getCurrentDirectory();
            EmbeddedSignsPanel signsPanel = new EmbeddedSignsPanel(v.getEmbeddedSigns(), v.getHieroglyphicText(),
                    code -> {
                        dialog[0].close();
                        v.getEditor().getWorkflow().typing().addSign(code);
                        v.getEditor().requestFocusInWindow();
                    },
                    directory, icons);
            PicturesPanel picturesPanel = new PicturesPanel(v.getPictures(), v.getHieroglyphicText(),
                    code -> {
                        dialog[0].close();
                        PictureInsertion.askAndInsert(v, code);
                    },
                    directory);
            dialog[0] = new DocumentResourcesDialog(v.getViewComponent(), signsPanel, picturesPanel,
                    getApplication().getActionMap(getActiveView()).get(ImportNewSignAction.ID),
                    textModel::numberSigns, textModel::removeSignIds,
                    () -> textModel.getSignIds().isNumbered());
            dialog[0].show();
            // The folder of the last export, from one tab or the other.
            File used = Objects.equals(picturesPanel.getDirectory(), directory) ? signsPanel.getDirectory()
                    : picturesPanel.getDirectory();
            if (used != null) {
                setCurrentDirectory(used);
            }
        });
    }
}

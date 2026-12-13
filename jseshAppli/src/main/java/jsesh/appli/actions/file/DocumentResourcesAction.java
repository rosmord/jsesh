/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;

import com.formdev.flatlaf.util.UIScale;

import jsesh.document.HieroglyphicTextModel;
import jsesh.appli.JSeshStartup;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.dialogs.DocumentResourcesDialog;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.render.draw.MDCIconFactory;
import jsesh.ui.widgets.embeddedsigns.EmbeddedSignsPanel;

/// Opens the *Document Resources* window: the text-specific signs and the
/// sign ids of the document. See [DocumentResourcesDialog].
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
            EmbeddedSignsPanel signsPanel = new EmbeddedSignsPanel(v.getEmbeddedSigns(), v.getHieroglyphicText(),
                    code -> {
                        dialog[0].close();
                        v.getEditor().insert(code);
                        v.getEditor().requestFocusInWindow();
                    },
                    getCurrentDirectory(), icons);
            dialog[0] = new DocumentResourcesDialog(v.getViewComponent(), signsPanel,
                    getApplication().getActionMap(getActiveView()).get(ImportNewSignAction.ID),
                    textModel::numberSigns, textModel::removeSignIds,
                    () -> textModel.getSignIds().isNumbered());
            dialog[0].show();
            if (signsPanel.getDirectory() != null) {
                setCurrentDirectory(signsPanel.getDirectory());
            }
        });
    }
}

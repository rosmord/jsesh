/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import jsesh.appli.documentview.JSeshView;
import java.awt.event.ActionEvent;
import java.util.Optional;

import javax.swing.Action;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.JSeshApplicationActionsID;
import jsesh.resources.JSeshMessages;

/// The formats of the *Export…* dialog, most used first.
///
/// Each format is exported by an existing action of the view (with its own
/// options and file dialog). The name and description shown to the user are
/// in the labels, under `export.format.<NAME>.text` and
/// `export.format.<NAME>.description`.
public enum ExportFormat {
    PDF(ExportAsPDFAction.ID),
    BITMAP(ExportAsBitmapAction.ID),
    SVG(JSeshApplicationActionsID.EXPORT_SVG),
    RTF(ExportAsRTFAction.ID),
    HTML(ExportAsHTMLAction.ID),
    EMF(JSeshApplicationActionsID.EXPORT_EMF),
    WMF(JSeshApplicationActionsID.EXPORT_WMF),
    EPS(JSeshApplicationActionsID.EXPORT_EPS),
    MACPICT(JSeshApplicationActionsID.EXPORT_MACPICT);

    private final String actionID;

    ExportFormat(String actionID) {
        this.actionID = actionID;
    }

    /// The id of the action which exports in this format.
    public String actionID() {
        return actionID;
    }

    /// The short name of the format (PDF, JPEG or PNG...).
    public String label() {
        return JSeshMessages.getString("export.format." + name() + ".text");
    }

    /// What the format is good for, in a few words.
    public String description() {
        return JSeshMessages.getString("export.format." + name() + ".description");
    }

    /// Exports the current selection of a view (or its current page) in this
    /// format.
    ///
    /// @param app  the application.
    /// @param view the view.
    /// @param source the source of the event, for the action.
    public void export(Application<JSeshView> app, JSeshView view, Object source) {
        Action action = app.getActionMap(view).get(actionID);
        if (action != null && action.isEnabled()) {
            action.actionPerformed(new ActionEvent(source, ActionEvent.ACTION_PERFORMED, actionID));
        }
    }

    /// Finds a format by its name.
    ///
    /// @param name the name of the format (as given by [#name()]), maybe empty.
    /// @return the format, or nothing if the name is unknown.
    public static Optional<ExportFormat> fromName(String name) {
        for (ExportFormat f : values()) {
            if (f.name().equals(name)) {
                return Optional.of(f);
            }
        }
        return Optional.empty();
    }
}

/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.dialogs;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.utils.FormLayoutHelper;
import jsesh.model.MarginNoteParameters;
import jsesh.model.MarginNotePosition;
import net.miginfocom.swing.MigLayout;

/// A panel to choose the settings of a margin note.
@SuppressWarnings("serial")
public class MarginNoteParametersPanel extends JPanel {

    private final JComboBox<String> position = new JComboBox<>();
    private final JSpinner scale = new JSpinner(
            new SpinnerNumberModel(MarginNoteParameters.DEFAULT_SCALE, 1, 1000, 5));
    private final JSpinner sep = new JSpinner(
            new SpinnerNumberModel(MarginNoteParameters.DEFAULT_SEP, 0, 1000, 5));

    /// A panel with the default settings, to create a margin note.
    public MarginNoteParametersPanel() {
        this(MarginNoteParameters.DEFAULT);
    }

    /// A panel showing existing settings, to edit them.
    ///
    /// @param initial the settings to show.
    public MarginNoteParametersPanel(MarginNoteParameters initial) {
        super(new MigLayout("insets 0, wrap 2", "[][grow, fill]"));
        BundleHelper labels = BundleHelper.getInstance();
        // In the order of MarginNotePosition.
        position.addItem(labels.getLabel("marginNote.position.start"));
        position.addItem(labels.getLabel("marginNote.position.end"));
        add(FormLayoutHelper.wrappingLabel(labels.getLabel("marginNote.position")));
        add(position);
        add(FormLayoutHelper.wrappingLabel(labels.getLabel("marginNote.scale")));
        add(scale, "growx 0");
        add(FormLayoutHelper.wrappingLabel(labels.getLabel("marginNote.sep")));
        add(sep, "growx 0");
        position.setSelectedIndex(initial.position().ordinal());
        scale.setValue(initial.scale());
        sep.setValue(initial.sep());
    }

    /// @return the settings chosen by the user.
    public MarginNoteParameters getParameters() {
        return new MarginNoteParameters(MarginNotePosition.values()[position.getSelectedIndex()],
                (Integer) scale.getValue(), (Integer) sep.getValue());
    }
}

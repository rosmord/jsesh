/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.dialogs;

import java.awt.Component;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JPanel;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.dialogs.ZoneParametersPanel.OptionalLength;
import jsesh.jhotdraw.utils.FormLayoutHelper;
import jsesh.model.PictureParameters;
import net.miginfocom.swing.MigLayout;

/// A panel to choose the settings of a [jsesh.model.Picture]: which picture
/// of the document it shows, its size and, in a free zone, its position.
///
/// Lengths are in percent of the height of a quadrat, as in the
/// `%picture[...]` syntax. Without width nor height, the picture has its own
/// size; with one of them, the other follows from its proportions.
@SuppressWarnings("serial")
public class PictureParametersPanel extends JPanel {

    private final JComboBox<String> ref;
    private final OptionalLength width = new OptionalLength(1000, 1, 10);
    private final OptionalLength height = new OptionalLength(500, 1, 10);
    private final OptionalLength x = new OptionalLength(0, 0, 10);
    private final OptionalLength y = new OptionalLength(0, 0, 10);

    /// @param parameters the settings shown first.
    /// @param codes      the codes of the pictures of the document.
    /// @param inFreeZone is the picture in a free zone? Its position is then
    ///                   shown; otherwise, it is kept as it is.
    public PictureParametersPanel(PictureParameters parameters, List<String> codes, boolean inFreeZone) {
        super(new MigLayout("insets 0"));
        BundleHelper labels = BundleHelper.getInstance();
        ref = new JComboBox<>(codes.toArray(String[]::new));
        if (!codes.contains(parameters.ref())) {
            // A picture which is not (or no longer) in the document.
            ref.insertItemAt(parameters.ref(), 0);
        }
        JPanel section = FormLayoutHelper.section(labels.getLabel("picture.section"));
        addRow(section, "picture.ref", ref);
        addRow(section, "picture.width", width.panel());
        addRow(section, "picture.height", height.panel());
        if (inFreeZone) {
            addRow(section, "picture.x", x.panel());
            addRow(section, "picture.y", y.panel());
        }
        add(FormLayoutHelper.wrappingLabel(labels.getLabel("picture.unitNote"),
                section.getPreferredSize().width), "wrap");
        add(section, "growx");
        setParameters(parameters);
    }

    private static void addRow(JPanel section, String labelKey, Component component) {
        section.add(FormLayoutHelper.wrappingLabel(BundleHelper.getInstance().getLabel(labelKey)));
        section.add(component, "growx 0, wrap");
    }

    /// Shows some settings.
    public void setParameters(PictureParameters p) {
        ref.setSelectedItem(p.ref());
        width.set(p.width());
        height.set(p.height());
        x.set(p.x());
        y.set(p.y());
    }

    /// @return the settings chosen by the user.
    public PictureParameters getParameters() {
        String code = (String) ref.getSelectedItem();
        return new PictureParameters(code, x.get(), y.get(), width.get(), height.get());
    }
}

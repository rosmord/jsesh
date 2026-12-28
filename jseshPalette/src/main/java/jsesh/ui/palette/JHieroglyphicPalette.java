/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 *
 * JSimplePalette.java
 *
 * Created on 2 juillet 2007, 15:10
 * 
 * ported to miglayout.
 * 
 * @author Serge Rosmorduc
 */

package jsesh.ui.palette;

import java.awt.Dimension;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import org.qenherkhopeshef.swingUtils.lists.ListItem;

import jsesh.glyphs.signdata.HieroglyphFamily;
import jsesh.resources.JSeshMessages;
import jsesh.utils.swing.OrientationUtils;
import net.miginfocom.swing.MigLayout;

/// Simple palette window: sign filters, list of signs, and a card describing
/// the selected sign ([SignInfoPanel]), beside the list or under it according to
/// the width of the window.
///
/// @author rosmord
@SuppressWarnings("serial")
public class JHieroglyphicPalette extends JPanel {

    /// Value of [#isSideBySide()], as a bound property.
    public static final String SIDE_BY_SIDE_PROPERTY = "sideBySide";

    /// Default width of the sign card, when it is beside the list, in "rem"
    /// (height of the interface font). The Swing fonts are smaller than the
    /// browser's, hence larger values than in the JavaScript palette.
    private static final double INFO_WIDTH_REM = 22;
    /// Below this width (in "rem"), the sign card is placed under the list.
    private static final double SIDE_BY_SIDE_MIN_WIDTH_REM = 48;
    /// Default height of the sign card, when it is under the list, as a fraction
    /// of the height of the split pane.
    private static final double INFO_HEIGHT_RATIO = 0.45;

    private JComboBox<ListItem<HieroglyphFamily>> categoryChooserCB;
    private JComboBox<ListItem<String>> containsCB;
    private JLabel jLabel1;
    private JLabel jLabel2;
    private JLabel jLabel3;
    private JLabel jLabel4;
    private JScrollPane jScrollPane2;
    private JComboBox<String> secondaryTagCB;
    private JCheckBox showAllCheckBox;
    private JList<String> signTable;
    private JComboBox<String> tagChooserCB;
    private JTextField translitterationFilterField;
    private JSlider signSizeSlider;
    private JLabel smallSignSizeLabel;
    private JLabel largeSignSizeLabel;

    private SignInfoPanel signInfoPanel;
    private JScrollPane infoScrollPane;
    private JSplitPane splitPane;

    /// Is the sign card beside the list (or under it)?
    private boolean sideBySide = true;
    /// Has the orientation of the split pane been chosen yet?
    private boolean orientationChosen = false;
    /// Size of the sign card (width when side by side, height when under the
    /// list), in pixels, or -1 for the default size.
    private int sideBySideInfoSize = -1;
    private int stackedInfoSize = -1;

    /** Creates new form JSimplePalette */
    public JHieroglyphicPalette() {
        initComponents();
    }

    /**
     * This method is called from within the constructor to
     * initialize the form.
     */
    private void initComponents() {
        categoryChooserCB = new JComboBox<>();
        showAllCheckBox = new JCheckBox();
        jLabel1 = new JLabel();
        translitterationFilterField = new JTextField();
        tagChooserCB = new JComboBox<>();
        jLabel2 = new JLabel();
        jLabel3 = new JLabel();
        jScrollPane2 = new JScrollPane();
        signTable = new JList<>();
        jLabel4 = new JLabel();
        secondaryTagCB = new JComboBox<>();
        containsCB = new JComboBox<>();
        signSizeSlider = new JSlider();
        smallSignSizeLabel = new JLabel();
        largeSignSizeLabel = new JLabel();

        showAllCheckBox.setText(JSeshMessages.getString("palette.showAll"));
        showAllCheckBox.setToolTipText(JSeshMessages.getString("palette.showAll.tooltip"));

        jLabel1.setText(JSeshMessages.getString("palette.search"));

        translitterationFilterField.setColumns(5);
        translitterationFilterField.setToolTipText(JSeshMessages.getString("palette.search.tooltip"));

        tagChooserCB.setToolTipText(JSeshMessages.getString("palette.subFamily.tooltip"));

        jLabel2.setText(JSeshMessages.getString("palette.family"));
        jLabel3.setText(JSeshMessages.getString("palette.subFamily"));
        jLabel4.setText(JSeshMessages.getString("palette.subSubFamily"));

        signTable.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        signTable.setVisibleRowCount(-1);
        jScrollPane2.setViewportView(signTable);
        jScrollPane2.setMinimumSize(new Dimension(0, 0));

        signInfoPanel = new SignInfoPanel();
        infoScrollPane = new JScrollPane(signInfoPanel,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        infoScrollPane.setMinimumSize(new Dimension(0, 0));

        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, jScrollPane2, infoScrollPane);
        splitPane.setOneTouchExpandable(true);
        splitPane.setContinuousLayout(true);
        // The sign card keeps its size: the list takes the extra space.
        splitPane.setResizeWeight(1.0);
        splitPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateOrientation();
            }
        });

        setLayout(new MigLayout("insets dialog", "[trailing][grow, fill]", ""));

        add(jLabel2, "sg lbl");
        add(categoryChooserCB, "growx, wrap");

        add(jLabel3, "sg lbl");
        add(tagChooserCB, "growx, wrap");

        add(jLabel4, "sg lbl");
        add(secondaryTagCB, "growx, wrap");

        add(showAllCheckBox);
        add(containsCB, "split 3, growx");
        add(jLabel1);
        add(translitterationFilterField, "wrap");

        add(splitPane, "span 2, grow, push, wrap");

        // The range and value of the slider are set by the presenter.
        signSizeSlider.setFocusable(false);
        signSizeSlider.setToolTipText(JSeshMessages.getString("palette.signSize.tooltip"));

        add(smallSignSizeLabel, "span 2, split 3, gapleft push, gapright 0");
        add(signSizeSlider, "w 60:100:140, gapleft 0, gapright 0");
        add(largeSignSizeLabel, "gapleft 0");

        OrientationUtils.fixComponentOrientation(this);
    }

    /// The size of a "rem" (height of the interface font), in pixels.
    private static double rem() {
        java.awt.Font font = UIManager.getFont("Label.font");
        return font == null ? 13 : font.getSize2D();
    }

    /// Places the sign card beside the list or under it, according to the width
    /// of the split pane.
    private void updateOrientation() {
        if (splitPane.getWidth() <= 0 || splitPane.getHeight() <= 0) {
            return;
        }
        boolean wide = splitPane.getWidth() >= SIDE_BY_SIDE_MIN_WIDTH_REM * rem();
        if (orientationChosen && wide == sideBySide) {
            return;
        }
        if (orientationChosen) {
            rememberInfoSize();
        }
        orientationChosen = true;
        sideBySide = wide;
        splitPane.setOrientation(wide ? JSplitPane.HORIZONTAL_SPLIT : JSplitPane.VERTICAL_SPLIT);
        // Wait for the split pane to be laid out in its new orientation.
        SwingUtilities.invokeLater(this::applyInfoSize);
        // Also sent for the first choice, so that listeners can adapt to it.
        firePropertyChange(SIDE_BY_SIDE_PROPERTY, !wide, wide);
    }

    /// Records the current size of the sign card, for the current orientation.
    private void rememberInfoSize() {
        if (sideBySide) {
            if (infoScrollPane.getWidth() > 0) {
                sideBySideInfoSize = infoScrollPane.getWidth();
            }
        } else if (infoScrollPane.getHeight() > 0) {
            stackedInfoSize = infoScrollPane.getHeight();
        }
    }

    /// Moves the divider so that the sign card has its size for the current orientation.
    private void applyInfoSize() {
        int total = sideBySide ? splitPane.getWidth() : splitPane.getHeight();
        if (total <= 0) {
            return;
        }
        int infoSize;
        if (sideBySide) {
            infoSize = sideBySideInfoSize > 0 ? sideBySideInfoSize : (int) Math.round(INFO_WIDTH_REM * rem());
        } else {
            infoSize = stackedInfoSize > 0 ? stackedInfoSize : (int) Math.round(total * INFO_HEIGHT_RATIO);
        }
        int location = total - infoSize - splitPane.getDividerSize();
        // Leave some room to the list.
        location = Math.max(location, Math.min(total / 4, (int) (6 * rem())));
        splitPane.setDividerLocation(location);
    }

    /// Is the sign card beside the list (true) or under it (false)?
    ///
    /// Changes are notified as the [#SIDE_BY_SIDE_PROPERTY] property.
    public boolean isSideBySide() {
        return sideBySide;
    }

    /// The size of the sign card for one placement, in pixels: its width when
    /// it is beside the list, its height when it is under the list.
    ///
    /// @param sideBySide the placement.
    /// @return the size, or -1 if it is the default one.
    public int getInfoSize(boolean sideBySide) {
        if (orientationChosen && sideBySide == this.sideBySide) {
            rememberInfoSize();
        }
        return sideBySide ? sideBySideInfoSize : stackedInfoSize;
    }

    /// Sets the size of the sign card for one placement (see [#getInfoSize(boolean)]).
    ///
    /// @param sideBySide the placement.
    /// @param size the size in pixels, or -1 for the default size.
    public void setInfoSize(boolean sideBySide, int size) {
        if (sideBySide) {
            sideBySideInfoSize = size;
        } else {
            stackedInfoSize = size;
        }
        if (orientationChosen && sideBySide == this.sideBySide) {
            SwingUtilities.invokeLater(this::applyInfoSize);
        }
    }

    /// The card which describes the selected sign.
    public SignInfoPanel getSignInfoPanel() {
        return signInfoPanel;
    }

    public JComboBox<ListItem<HieroglyphFamily>> getCategoryChooserCB() {
        return categoryChooserCB;
    }

    public JList<String> getSignTable() {
        return signTable;
    }

    public JCheckBox getShowAllCheckBox() {
        return showAllCheckBox;
    }

    public JTextField getTransliterationFilterField() {
        return translitterationFilterField;
    }

    public JComboBox<String> getTagChooserCB() {
        return tagChooserCB;
    }

    public JComboBox<String> getSecondaryTagCB() {
        return secondaryTagCB;
    }

    public JComboBox<ListItem<String>> getContainsCB() {
        return containsCB;
    }

    /// The slider which sets the height of the signs in the list.
    public JSlider getSignSizeSlider() {
        return signSizeSlider;
    }

    /// Legend of the size slider, on the "small" side.
    public JLabel getSmallSignSizeLabel() {
        return smallSignSizeLabel;
    }

    /// Legend of the size slider, on the "large" side.
    public JLabel getLargeSignSizeLabel() {
        return largeSignSizeLabel;
    }
}

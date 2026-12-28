package jsesh.ui.palette;

import javax.swing.DefaultListCellRenderer;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.Stack;
import java.util.TreeSet;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.ListModel;
import javax.swing.SwingUtilities;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import org.qenherkhopeshef.observable.ObservableEventListener;
import org.qenherkhopeshef.swingUtils.lists.ComboboxUtils;
import org.qenherkhopeshef.swingUtils.lists.DataListItem;
import org.qenherkhopeshef.swingUtils.lists.LabelListItem;
import org.qenherkhopeshef.swingUtils.lists.ListItem;

import jsesh.utils.preferences.JSeshPreferencesRoot;
import jsesh.glyphs.fonts.HieroglyphShapeRepository;
import jsesh.glyphs.fonts.HieroglyphShapeRepositoryChangedEvent;
import jsesh.glyphs.shape.ShapeChar;
import jsesh.glyphs.signdata.HieroglyphDatabase;
import jsesh.glyphs.signdata.HieroglyphFamily;
import jsesh.glyphs.signdata.SignDescriptionConstants;
import jsesh.glyphs.signdata.SignVariant;
import jsesh.glyphs.signpicture.HieroglyphIconBuilder;
import jsesh.glyphs.signpicture.IconRenderOptions;
import jsesh.signcodes.CanonicalCode;
import jsesh.signcodes.GardinerCode;
import jsesh.signcodes.ManuelDeCodage;
import jsesh.resources.JSeshMessages;
import jsesh.ui.palette.SignInfoPanel.CodeLink;

/**
 * Control and data feed for the simple palette.
 *
 * The palette ({@link #getSimplePalette()}) contains the list of signs and a
 * card which describes the selected sign; HieroglyphicPaletteDialog places it in
 * a window.
 *
 *
 * TODO : use a MultiLingual label instead of the plain tag name...
 *
 * Some cleanup done : minimized the number of public methods. TODO : remove the
 * back button to navigate in recent selection. The dropdown list is sufficient.
 *
 * @author rosmord
 *
 */
public class PalettePresenter {

    private static final String USER_PALETTE_PREF = "userPalette";
    private static final String OTHERS = "others";
    private static final String ALL = "all";
    private static final String USER_PALETTE = "1";
    private static final String LAST_USED = "0";
    private static final String ALL_FAMILIES = "all families";
    private static final String TALL_NARROW_SIGNS = "Tall Narrow Signs";
    private static final String LOW_BROAD_SIGNS = "Low Broad Signs";
    private static final String LOW_NARROW_SIGNS = "Low Narrow Signs";

    /// Preference key for the height of the signs in the list.
    private static final String SIGN_HEIGHT_PREF = "paletteSignHeight";
    /// Smallest height of the signs in the list, in pixels.
    public static final int MIN_SIGN_HEIGHT = 24;
    /// Largest height of the signs in the list, in pixels.
    public static final int MAX_SIGN_HEIGHT = 120;
    /// Default height of the signs in the list, in pixels.
    public static final int DEFAULT_SIGN_HEIGHT = 50;
    /// Step used when the size is changed with the mouse wheel.
    private static final int SIGN_HEIGHT_STEP = 4;

    /// Preference keys for the layout of the sign card ([SignInfoPanel]), for
    /// each of its placements (beside the list, under the list).
    private static final String NOTICE_EXPANDED_SIDE_BY_SIDE_PREF = "hieroglyphicPalette.noticeExpanded.sideBySide";
    private static final String NOTICE_EXPANDED_STACKED_PREF = "hieroglyphicPalette.noticeExpanded.stacked";
    private static final String INFO_SIZE_SIDE_BY_SIDE_PREF = "hieroglyphicPalette.infoSize.sideBySide";
    private static final String INFO_SIZE_STACKED_PREF = "hieroglyphicPalette.infoSize.stacked";

    /// Height of the sign picture in the sign card, at 100 %.
    private static final int CARD_SIGN_HEIGHT = 70;
    /// Height of the signs in the variant and part links of the sign card, at 100 %.
    private static final int LINK_SIGN_HEIGHT = 22;
    /// Scale of the notice text, at 100 %.
    private static final double NOTICE_SCALE = 1.4;

    /// Is the notice unfolded, when the sign card is beside the list? (by default, yes).
    private boolean noticeExpandedSideBySide = true;
    /// Is the notice unfolded, when the sign card is under the list? (by default, no:
    /// there is little room).
    private boolean noticeExpandedStacked = false;

    /// Current height of the signs in the list, in pixels, at 100 %.
    private int signHeight = DEFAULT_SIGN_HEIGHT;

    /// Scale of the user interface (1.5 for 150 %). The displayed signs are
    /// [#signHeight] × `displayScale` pixels high.
    private double displayScale = 1.0;

    /// Renderer of the sign list (its bitmap height follows [#signHeight]).
    private SignListCellRenderer signListRenderer;

    /// Renderer of the "contains" combo box (fixed sign height, at 100 %).
    private SignListCellRenderer containsRenderer;
    /// Height of the signs in the "contains" combo box, at 100 %.
    private static final int CONTAINS_SIGN_HEIGHT = 20;

    private class InsertSignAction extends AbstractAction {

        private static final long serialVersionUID = 6512709688609818997L;

        @Override
        public void actionPerformed(ActionEvent e) {
            String code = getSelectedCode();
            if (code != null) {
                sendCode(code);
            }
        }
    }

    /**
     * The graphic component.
     */
    private final JHieroglyphicPalette simplePalette;
    /**
     * The object which will receive events from this palette.
     */
    private HieroglyphPaletteListener hieroglyphPaletteListener;

    /**
     * Abstract data about codes.
     */
    private final HieroglyphDatabase hieroglyphsDatabase;

    /**
     * Font manager (knows about sign drawings).
     */
    private final HieroglyphShapeRepository hieroglyphicFontManager;

    private final ObservableEventListener<HieroglyphShapeRepositoryChangedEvent> shapeRepositoryListener =
            e -> SwingUtilities.invokeLater(() -> {
                signListRenderer.clearIconCache();
                containsRenderer.clearIconCache();
                updateAccordingToSelectedCategory();
            });

    /**
     * Signs already got from the palette, for faster retrieval.
     */
    private final Set<String> lastUsed = new TreeSet<>(
            ManuelDeCodage.getCodeComparator());
    /**
     * Signs placed in the user palette.
     */
    private final Set<String> userPalette = new TreeSet<>(
            ManuelDeCodage.getCodeComparator());
    private Set<String> partSet;
    private Set<String> variantSet;
    /**
     * Selected sign codes (may be empty strings)
     */
    private final String[] selectedSignCodes = { "", "", "", "", "", "" };
    /**
     * Index of the selected sign code in the buffer.
     */
    private int selectedSignCodeIndex = 0;

    /**
     * A dialog (which can be null or can be used to display this palette).
     */
    private HieroglyphicPaletteDialog dialog;

    public PalettePresenter(HieroglyphShapeRepository hieroglyphicFontManager,
            HieroglyphDatabase hieroglyphDatabase) {
        this.hieroglyphsDatabase = hieroglyphDatabase;
        this.hieroglyphicFontManager = hieroglyphicFontManager;
        simplePalette = new JHieroglyphicPalette();

        preparePalette();
        prepareSignCard();
        loadPalette();
        hieroglyphicFontManager.addListener(shapeRepositoryListener);
    }

    public void dispose() {
        hieroglyphicFontManager.removeListener(shapeRepositoryListener);
    }

    /// Sets up the size slider, its legend, and Cmd/Ctrl + wheel on the sign list,
    /// and applies the size stored in the preferences.
    private void prepareSignSizeControls() {
        javax.swing.JSlider slider = simplePalette.getSignSizeSlider();
        slider.setMinimum(MIN_SIGN_HEIGHT);
        slider.setMaximum(MAX_SIGN_HEIGHT);
        slider.addChangeListener(e -> setSignHeight(slider.getValue()));

        updateLegendIcons();

        JList<String> signTable = simplePalette.getSignTable();
        // A wheel listener on the list would hide the wheel events from the scroll pane,
        // so plain wheel events are passed on to it.
        signTable.addMouseWheelListener(e -> {
            int shortcutMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
            if ((e.getModifiersEx() & shortcutMask) != 0) {
                int steps = e.getWheelRotation();
                if (steps != 0) {
                    // Wheel "up" (negative rotation) enlarges the signs.
                    setSignHeight(signHeight - steps * SIGN_HEIGHT_STEP);
                }
                e.consume();
            } else {
                JScrollPane scrollPane = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, signTable);
                if (scrollPane != null) {
                    scrollPane.dispatchEvent(SwingUtilities.convertMouseEvent(signTable, e, scrollPane));
                }
            }
        });

        int stored = JSeshPreferencesRoot.getPreferences().getInt(SIGN_HEIGHT_PREF, DEFAULT_SIGN_HEIGHT);
        applySignHeight(clampSignHeight(stored));
    }

    /// Legend of the size slider: a small and a large A1, following [#displayScale].
    private void updateLegendIcons() {
        HieroglyphIconBuilder legendBuilder = new HieroglyphIconBuilder(hieroglyphicFontManager, simplePalette);
        CanonicalCode a1 = ManuelDeCodage.getInstance().getCanonicalCode("A1");
        int small = scaled(12);
        int large = scaled(20);
        simplePalette.getSmallSignSizeLabel().setIcon(legendBuilder.createHieroglyphIcon(a1,
                IconRenderOptions.DEFAULT.copy().transparent(true).dimension(small, small).padding(0).build()));
        simplePalette.getLargeSignSizeLabel().setIcon(legendBuilder.createHieroglyphIcon(a1,
                IconRenderOptions.DEFAULT.copy().transparent(true).dimension(large, large).padding(0).build()));
    }

    /// A size at 100 %, multiplied by [#displayScale].
    private int scaled(int size) {
        return (int) Math.round(size * displayScale);
    }

    private static int clampSignHeight(int height) {
        return Math.max(MIN_SIGN_HEIGHT, Math.min(MAX_SIGN_HEIGHT, height));
    }

    /// Sets the scale of the user interface, which multiplies the sign height.
    ///
    /// The sign height chosen by the user (slider, preferences) is given at 100 %;
    /// an application which scales its interface (e.g. with FlatLaf's
    /// `flatlaf.uiScale`) passes its factor here so that the palette follows.
    ///
    /// @param displayScale the scale factor (1 for no scaling); values ≤ 0 are ignored.
    public void setDisplayScale(double displayScale) {
        if (displayScale > 0 && displayScale != this.displayScale) {
            this.displayScale = displayScale;
            applySignHeight(signHeight);
            updateLegendIcons();
            containsRenderer.setBitmapHeight(scaled(CONTAINS_SIGN_HEIGHT));
            simplePalette.getContainsCB().revalidate();
            simplePalette.getSignInfoPanel().setNoticeScale(NOTICE_SCALE * displayScale);
            displaySelectedSignInfo();
        }
    }

    /// Returns the current height of the signs in the list, in pixels, at 100 %
    /// (see [#setDisplayScale(double)]).
    public int getSignHeight() {
        return signHeight;
    }

    /// Sets the height of the signs in the list, and stores it in the preferences.
    ///
    /// The value is clamped between [#MIN_SIGN_HEIGHT] and [#MAX_SIGN_HEIGHT].
    ///
    /// @param height the new height, in pixels.
    public void setSignHeight(int height) {
        int newHeight = clampSignHeight(height);
        if (newHeight == signHeight) {
            return;
        }
        applySignHeight(newHeight);
        // No sync() here: it would hit the disk at each step of the slider.
        // The preferences are flushed when the JVM exits.
        JSeshPreferencesRoot.getPreferences().putInt(SIGN_HEIGHT_PREF, newHeight);
    }

    private void applySignHeight(int height) {
        signHeight = height;
        int displayedHeight = scaled(height);
        signListRenderer.setBitmapHeight(displayedHeight);
        JList<String> signTable = simplePalette.getSignTable();
        String selected = signTable.getSelectedValue();
        signTable.setFixedCellHeight((int) (displayedHeight * 1.2));
        signTable.setFixedCellWidth((int) (2.5 * displayedHeight));
        javax.swing.JSlider slider = simplePalette.getSignSizeSlider();
        if (slider.getValue() != height) {
            slider.setValue(height);
        }
        signTable.revalidate();
        signTable.repaint();
        if (selected != null) {
            SwingUtilities.invokeLater(() -> signTable.ensureIndexIsVisible(signTable.getSelectedIndex()));
        }
    }

    /// A family computed by the palette. Its code is an internal key, so only
    /// its (translated) name is displayed.
    private static HieroglyphFamily pseudoFamily(String code, String labelKey) {
        return new HieroglyphFamily(code, JSeshMessages.getString(labelKey)) {
            @Override
            public String toString() {
                return getDescription();
            }
        };
    }

    /// Displays the two pseudo-tags [#ALL] and [#OTHERS] in the user's language.
    private static class TagRenderer extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            Object label = value;
            if (ALL.equals(value)) {
                label = JSeshMessages.getString("palette.tag.all");
            } else if (OTHERS.equals(value)) {
                label = JSeshMessages.getString("palette.tag.others");
            }
            return super.getListCellRendererComponent(list, label, index, isSelected, cellHasFocus);
        }
    }

    // Link the graphic component to its logic.
    private void preparePalette() {
        // Sign families
        DefaultComboBoxModel<ListItem<HieroglyphFamily>> familyCBModel = new DefaultComboBoxModel<>();
        // The same objects must be used for the model and for the initial selection:
        // families are compared by identity.
        List<HieroglyphFamily> families = HieroglyphFamilyHelper.localizedFamilies(hieroglyphsDatabase);
        familyCBModel.addElement(new LabelListItem<>(JSeshMessages.getString("palette.family.select")));
        familyCBModel.addElement(
                new DataListItem<>(new HieroglyphFamily(LAST_USED, JSeshMessages.getString("palette.family.latest"))));
        familyCBModel
                .addElement(
                        new DataListItem<>(
                                new HieroglyphFamily(USER_PALETTE, JSeshMessages.getString("palette.family.user"))));

        for (int i = 0; i < families.size(); i++) {
            familyCBModel.addElement(
                    new DataListItem<>(
                            families.get(i)));
        }
        HieroglyphFamily[] lastFamilies = {
                pseudoFamily(ALL_FAMILIES, "palette.family.all"),
                pseudoFamily(TALL_NARROW_SIGNS, "palette.family.tallNarrow"),
                pseudoFamily(LOW_BROAD_SIGNS, "palette.family.lowBroad"),
                pseudoFamily(LOW_NARROW_SIGNS, "palette.family.lowNarrow")
        };

        for (HieroglyphFamily f : lastFamilies) {
            familyCBModel.addElement(new DataListItem<>(f));
        }

        simplePalette.getCategoryChooserCB().setModel(familyCBModel);
        simplePalette.getCategoryChooserCB().setMaximumRowCount(28);

        simplePalette.getTransliterationFilterField().addActionListener(e -> {
            selectFromTransliterationOrCode();
        });

        simplePalette.getContainsCB().addActionListener(e -> {
            filterFromContainsCB();
        });
        // Sign table
        signListRenderer = new SignListCellRenderer(simplePalette, this.hieroglyphicFontManager);

        JList<String> signTable = simplePalette.getSignTable();
        // Aspect and drawing related stuff.
        signTable.setCellRenderer(signListRenderer);
        prepareSignSizeControls();

        signTable.getSelectionModel().addListSelectionListener(
                new PaletteRowSelectionListener());

        // Manage clicks on the individual signs.
        signTable.addMouseListener(new SimplePaletteMouseListener());
        // Manage keyboard selection of signs (space and enter)
        InputMap newInputMap = new InputMap();
        newInputMap.setParent(signTable.getInputMap());
        newInputMap.put(KeyStroke.getKeyStroke("ENTER"), "INSERT_SIGN");
        newInputMap.put(KeyStroke.getKeyStroke("SPACE"), "INSERT_SIGN");

        signTable.setInputMap(JComponent.WHEN_FOCUSED, newInputMap);

        containsRenderer = new SignListCellRenderer(
                simplePalette, hieroglyphicFontManager);
        containsRenderer.setDisplaySignsCodes(true);
        containsRenderer.setBitmapHeight(scaled(CONTAINS_SIGN_HEIGHT));
        simplePalette.getContainsCB().setRenderer(containsRenderer);
        simplePalette.getContainsCB().setPrototypeDisplayValue(new DataListItem<String>("A1"));

        ActionMap newActionMap = new ActionMap();
        newActionMap.setParent(signTable.getActionMap());
        newActionMap.put("INSERT_SIGN", new InsertSignAction());
        signTable.setActionMap(newActionMap);

        // Simple action, refreshes the list according to the selection.
        ActionListener updateToSelectedCategoryListener = (ActionEvent e) -> {
            updateAccordingToSelectedCategory();
        };

        // Control for tags
        simplePalette.getTagChooserCB().setRenderer(new TagRenderer());
        simplePalette.getTagChooserCB().addActionListener(e -> {
            selectTag();
        });

        simplePalette.getSecondaryTagCB().addActionListener(e -> {
            selectSecondaryTag();
        });
        // the table is refereshed when the selection changes, or when the
        // checkbox is checked.
        simplePalette.getCategoryChooserCB().addActionListener(
                updateToSelectedCategoryListener);
        simplePalette.getShowAllCheckBox().addActionListener(
                updateToSelectedCategoryListener);

        simplePalette.getCategoryChooserCB().setSelectedItem(new DataListItem<>(families.get(0)));

        simplePalette.getShowAllCheckBox().setSelected(true);

        updateAccordingToSelectedCategory();

    }

    /// Links the sign card (commands, links, notice) to its logic, and restores
    /// its layout from the preferences.
    private void prepareSignCard() {
        SignInfoPanel info = simplePalette.getSignInfoPanel();
        info.getInsertButton().addActionListener(e -> {
            String code = getSelectedCode();
            if (!"".equals(code)) {
                sendCode(code);
            }
        });
        info.getShowContainingButton().addActionListener(e -> selectContaining());
        info.getBackButton().addActionListener(e -> selectPreviousSign());
        info.getShowVariantsButton().addActionListener(e -> selectVariants());
        info.getInUserPaletteCheckBox().addActionListener(e -> toggleSignInUserPalette());
        info.setLinkListener(this::revealSign);
        info.setNoticeScale(NOTICE_SCALE * displayScale);

        Preferences prefs = JSeshPreferencesRoot.getPreferences();
        noticeExpandedSideBySide = prefs.getBoolean(NOTICE_EXPANDED_SIDE_BY_SIDE_PREF, true);
        noticeExpandedStacked = prefs.getBoolean(NOTICE_EXPANDED_STACKED_PREF, false);
        simplePalette.setInfoSize(true, prefs.getInt(INFO_SIZE_SIDE_BY_SIDE_PREF, -1));
        simplePalette.setInfoSize(false, prefs.getInt(INFO_SIZE_STACKED_PREF, -1));

        // The user's choice is remembered for the current placement of the card.
        info.setNoticeToggleListener(expanded -> {
            if (simplePalette.isSideBySide()) {
                noticeExpandedSideBySide = expanded;
            } else {
                noticeExpandedStacked = expanded;
            }
        });
        simplePalette.addPropertyChangeListener(JHieroglyphicPalette.SIDE_BY_SIDE_PROPERTY,
                e -> info.setNoticeExpanded(
                        simplePalette.isSideBySide() ? noticeExpandedSideBySide : noticeExpandedStacked));
        info.setNoticeExpanded(simplePalette.isSideBySide() ? noticeExpandedSideBySide : noticeExpandedStacked);
    }

    /// Saves the layout of the palette (placement of the sign card, folding of
    /// the notice) in the preferences.
    public void savePreferences() {
        Preferences prefs = JSeshPreferencesRoot.getPreferences();
        prefs.putBoolean(NOTICE_EXPANDED_SIDE_BY_SIDE_PREF, noticeExpandedSideBySide);
        prefs.putBoolean(NOTICE_EXPANDED_STACKED_PREF, noticeExpandedStacked);
        prefs.putInt(INFO_SIZE_SIDE_BY_SIDE_PREF, simplePalette.getInfoSize(true));
        prefs.putInt(INFO_SIZE_STACKED_PREF, simplePalette.getInfoSize(false));
    }

    /// Selects a sign reached by a link of the sign card (variant, part).
    ///
    /// If the sign is not in the list, it is added at its start.
    ///
    /// @param code the code of the sign.
    private void revealSign(String code) {
        JList<String> signTable = simplePalette.getSignTable();
        ListModel<String> model = signTable.getModel();
        List<String> displayed = new ArrayList<>();
        for (int i = 0; i < model.getSize(); i++) {
            displayed.add(model.getElementAt(i));
        }
        if (!displayed.contains(code)) {
            displayed.add(0, code);
            selectNoFamily();
            setDisplayedSigns(displayed);
        }
        // Selecting the sign in the list displays it (see selectedCellChanged).
        signTable.setSelectedValue(code, true);
    }

    /**
     * Returns the family currently selected, if any.
     *
     * @return
     */
    private Optional<HieroglyphFamily> getSelectedFamily() {
        // "Exercice de style" in functional programming.
        // Nice, but probably not readable for future JSesh maintainers.
        // I Comment it and replace it with its imperative version

        // return ComboboxUtils.getSelectedItem(simplePalette.getCategoryChooserCB()).flatMap(
        //         (ListItem<HieroglyphFamily> selected) -> switch (selected) {
        //             case LabelListItem<HieroglyphFamily> e -> Optional.<HieroglyphFamily>empty();
        //             case DataListItem<HieroglyphFamily> e1 -> {
        //                 HieroglyphFamily f = e1.getValue();
        //                 yield Optional.<HieroglyphFamily>of(f);
        //             }
        //         });
        Optional<ListItem<HieroglyphFamily>> optSelectedItem = ComboboxUtils.getSelectedItem(simplePalette.getCategoryChooserCB());
        if (optSelectedItem.isEmpty()) {
            return Optional.empty();
        } else if (optSelectedItem.get() instanceof DataListItem<HieroglyphFamily> dataListItem) {
            return Optional.of(dataListItem.getValue());
        } else {
            return Optional.empty();
        }
    }

    /**
     * Called when a specific tag is selected in the first level of tags.
     */
    protected void selectTag() {
        // Fast fix... should be improved...
        if (simplePalette.getCategoryChooserCB().getSelectedIndex() == 0) {
            return;
        }
        String currentTag = getMainTag();

        if (currentTag != null) {
            setDisplayedSigns(getCompatibleSignsForTag(currentTag));
            updateSecondaryTagCB();
        }
    }

    /**
     * Returns a collection of compatible sign codes for a given tag in the
     * current family.
     *
     * @return
     */
    private Collection<String> getCompatibleSignsForTag(String tag) {
        Collection<String> signs = new TreeSet<>(
                ManuelDeCodage.getCodeComparator());
        if (tag != null) {
            switch (tag) {
                case ALL:
                    // The signs order is given by getSignsCodeInPaletteFamily
                    signs = new ArrayList<>();
                    signs.addAll(getSignsCodeInPaletteFamily());
                    break;
                case OTHERS:
                    /* filter signs without tags. */
                    for (String code : getSignsCodeInPaletteFamily()) {
                        if (hieroglyphsDatabase.getTagsForSign(code).isEmpty()) {
                            signs.add(code);
                        }
                    }
                    break;
                default:
                    /* filter signs in general */
                    for (String code : getSignsCodeInPaletteFamily()) {
                        if (hieroglyphsDatabase.getTagsForSign(code).contains(tag)) {
                            signs.add(code);
                        }
                    }
                    break;

            }
        }
        return signs;
    }

    /**
     * Return all signs codes in a given family, for both actual families and
     * the pseudo-families managed by the palette. (this includes ALL,
     * LAST_USED)
     */
    private Collection<String> getSignsCodeInPaletteFamily() {
        return getSelectedFamily().map(
                family -> {
                    Collection<String> result;
                    switch (family.getCode()) {
                        case LAST_USED:
                            result = lastUsed;
                            break;
                        case USER_PALETTE:
                            result = userPalette;
                            break;
                        case ALL_FAMILIES:
                            result = hieroglyphsDatabase.getCodesForFamily("", true);
                            break;
                        case TALL_NARROW_SIGNS:
                            result = ManuelDeCodage.getInstance().getTallNarrowSigns();
                            break;
                        case LOW_BROAD_SIGNS:
                            result = ManuelDeCodage.getInstance().getLowBroadSigns();
                            break;
                        case LOW_NARROW_SIGNS:
                            result = ManuelDeCodage.getInstance().getLowNarrowSigns();
                            break;
                        default:
                            // Add a whole family...
                            boolean getAllSigns = simplePalette.getShowAllCheckBox()
                                    .isSelected();
                            // Get the list of codes for the given sign family.
                            result = hieroglyphsDatabase.getCodesForFamily(family
                                    .getCode(), getAllSigns);
                            break;
                    }
                    return result;
                }).orElse(Collections.emptyList());

    }

    /**
     * Called when a tag is selected in the secondary level of tags.
     */
    protected void selectSecondaryTag() {
        String secondaryTag = (String) simplePalette.getSecondaryTagCB()
                .getSelectedItem();
        String mainTag = getMainTag();
        Collection<String> signs = getCompatibleSignsForTag(mainTag);
        if (secondaryTag != null) {
            signs.retainAll(getCompatibleSignsForTag(secondaryTag));
        }
        setDisplayedSigns(signs);
    }

    protected void toggleSignInUserPalette() {
        String code = getSelectedCode();
        if (code != null) {
            if (simplePalette.getSignInfoPanel().getInUserPaletteCheckBox().isSelected()) {
                userPalette.add(code);
            } else {
                userPalette.remove(code);
            }
            // Save user palette (should be done on program exit).
            // TODO : move this to the program exit.
            savePalette();
        }
    }

    @SuppressWarnings("CallToPrintStackTrace")
    private void savePalette() {
        Preferences prefs = JSeshPreferencesRoot.getPreferences();
        StringBuilder buffer = new StringBuilder();
        String sep = "";
        for (String code : userPalette) {
            buffer.append(sep);
            buffer.append(code);
            sep = " ";
        }
        prefs.put(USER_PALETTE_PREF, buffer.toString());
        try {
            prefs.sync();
        } catch (BackingStoreException e) {
            e.printStackTrace();
        }
    }

    private void loadPalette() {
        Preferences prefs = JSeshPreferencesRoot.getPreferences();
        String codes[] = prefs.get(USER_PALETTE_PREF, "").split(" ");
        userPalette.clear();
        userPalette.addAll(Arrays.asList(codes));
    }

    /**
     * Get all signs which have a specific translitteration or code. Actually,
     * get all signs whose transliteration or code contain the text in the text
     * field.
     */
    protected void selectFromTransliterationOrCode() {
        String trl = simplePalette.getTransliterationFilterField().getText().trim();
        if ("".equals(trl))
            return;
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        // If it looks like a code...
        if (trl.matches("[a-zA-Z].*[0-9].*")) {
            codes.addAll(hieroglyphsDatabase.getSuitableSignsForCode(trl));
            codes.addAll(hieroglyphsDatabase.getCodesStartingWith(trl));
        } else {
            codes.addAll(hieroglyphsDatabase.getSignsForValue(trl,
                    SignDescriptionConstants.PALETTE));
        }
        // We only want Gardiner codes in our list (or similar stuff).
        ArrayList<String> content = new ArrayList<>();
        for (String code : codes) {
            if (GardinerCode.isWellFormedGardinerCode(code)) {
                content.add(code);
            }
        }
        selectNoFamily();
        setDisplayedSigns(content);
    }

    /**
     * list variants of the selected sign.
     */
    protected void selectVariants() {
        if (variantSet == null) {
            variantSet = new TreeSet<>(ManuelDeCodage.getCodeComparator());
            partSet = null;
            variantSet.add(getSelectedCode());
        }
        TreeSet<String> tmp = new TreeSet<>(
                ManuelDeCodage.getCodeComparator());
        tmp.addAll(variantSet);
        Iterator<String> it = tmp.iterator();
        while (it.hasNext()) {
            String code = it.next();
            variantSet.addAll(
                    hieroglyphsDatabase.getVariants(code).stream()
                            .map(variant -> variant.getCode())
                            .collect(Collectors.toList()));
        }
        selectNoFamily();
        setDisplayedSigns(variantSet);
    }

    /**
     * Select the signs which contain the selected sign (first click) and then
     * signs which contain signs which contain the selected sign, etc.
     */
    protected void selectContaining() {
        if (partSet == null) {
            variantSet = null;
            partSet = new TreeSet<>(ManuelDeCodage.getCodeComparator());
            partSet.add(getSelectedCode());
        }
        TreeSet<String> tmp = new TreeSet<>(
                ManuelDeCodage.getCodeComparator());
        tmp.addAll(partSet);
        Iterator<String> it = tmp.iterator();
        while (it.hasNext()) {
            String code = it.next();
            partSet.addAll(hieroglyphsDatabase.getSignsContaining(code));
        }
        selectNoFamily();
        setDisplayedSigns(partSet);
    }

    /**
     * Filter displayed signs to find those which contain the selected sign.
     * 
     * @param code
     */
    protected void selectFilteredContaining(String code) {
        if (!"".equals(code) && null != code) {
            // Compute the closure of the part of relation.
            TreeSet<String> containingSign = new TreeSet<>();
            Stack<String> toDo = new Stack<>();
            toDo.add(code);
            while (!toDo.isEmpty()) {
                String sign = toDo.pop();
                if (!containingSign.contains(sign)) {
                    toDo.addAll(hieroglyphsDatabase.getSignsContaining(sign));
                    containingSign.add(sign);
                }
            }
            // Closure computed. Now the list of displayed signs:
            TreeSet<String> display = new TreeSet<>(
                    ManuelDeCodage.getCodeComparator());
            display.addAll(getDisplayedSigns());
            display.retainAll(containingSign);
            selectNoFamily();
            setDisplayedSigns(display);
        }
    }

    /**
     * Method called when a new cell is focused.
     */
    protected void selectedCellChanged() {
        JList<String> signTable = simplePalette.getSignTable();

        String code = signTable.getSelectedValue();
        if (code != null) {
            setSelectedCode(code);
        }
    }

    /**
     * Allows to use Drag and drop with the slab. Currently will copy the
     * selected sign <em>code</em>. We will write something that also propose a
     * MdC Fragment later.
     *
     * @param dragEnabled
     */
    public void setDragEnabled(boolean dragEnabled) {
        // Add drag and drop facilities (to move later)
        simplePalette.getSignTable().setDragEnabled(dragEnabled);
    }

    private String getSelectedCode() {
        return selectedSignCodes[selectedSignCodeIndex];
    }

    private void updateAccordingToSelectedCategory() {
        // Skip index 0 (no-op)
        if (simplePalette.getCategoryChooserCB().getSelectedIndex() > 0) {
            selectCategory(getSelectedFamily());
        }
    }

    /**
     * Select a sign category to display in the palette.
     *
     * @param optFamily
     */
    private void selectCategory(Optional<HieroglyphFamily> optFamily) {
        optFamily.ifPresent(family -> {
            simplePalette.getTagChooserCB().setModel(new DefaultComboBoxModel<String>());
            // Allow two special families :
            // last signs : the signs chosen from the palette by the user
            // user palette: a user-specific palette.
            Collection<String> signs = getCompatibleSignsForTag(ALL);
            setDisplayedSigns(signs);
            // Prepare the content of the tag selectors...
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            model.addElement(ALL);

            /* Compute the tags associated with all displayed signs */
            Set<String> tagList = new TreeSet<>();
            for (String code : getDisplayedSigns()) {
                tagList.addAll(hieroglyphsDatabase.getTagsForSign(code));
            }
            /* Insert them in the combobox */
            Iterator<String> tagListIterator = tagList.iterator();
            while (tagListIterator.hasNext()) {
                model.addElement(tagListIterator.next());
            }
            model.addElement(OTHERS);
            simplePalette.getTagChooserCB().setModel(model);
            simplePalette.getSecondaryTagCB().setModel(new DefaultComboBoxModel<>());
        });
    }

    /**
     * display those signs in the large sign list, and add their parts to the
     * sub sign combo box.
     *
     * @param signsCodes
     */
    private void setDisplayedSigns(Collection<String> signsCodes) {
        String[] l = new String[signsCodes.size()];
        signsCodes.toArray(l);

        DefaultListModel<String> model = new DefaultListModel<>();
        // add the signs to the list model for general display.
        for (String code : signsCodes) {
            model.addElement(code);
        }

        simplePalette.getSignTable().setModel(model);
        simplePalette.getSignTable().scrollRectToVisible(new Rectangle(0, 0));
        updateSubSignCombobox();
    }

    private void updateSubSignCombobox() {

        TreeSet<String> containedSigns = new TreeSet<>(
                ManuelDeCodage.getCodeComparator());
        // add the signs to the list model for general display.
        // add the signs parts to the list model for the sub-sign selector.
        for (String code : getDisplayedSigns()) {
            for (String subSignCode : hieroglyphsDatabase.getSignsIn(code)) {
                containedSigns.add(subSignCode);
            }
        }

        DefaultComboBoxModel<ListItem<String>> subSignListModel = new DefaultComboBoxModel<>();
        // add the title as a string buffer. This way, it won't be rendered :-)
        subSignListModel
                .addElement(
                        new LabelListItem<>(
                                JSeshMessages.getString("palette.filterContaining")));

        for (String oldSign : selectedSignCodes) {
            if (!oldSign.equals("")) {
                subSignListModel.addElement(
                        new DataListItem<String>(
                                oldSign));
            }
        }
        subSignListModel.addElement(
                new LabelListItem<>(
                        " "));

        for (String signIcon : containedSigns) {
            subSignListModel.addElement(
                    new DataListItem<String>(
                            signIcon));
        }
        simplePalette.getContainsCB().setModel(subSignListModel);
    }

    /**
     * returns the collection of the sign codes currectly displayed
     *
     * @return a collection of String.
     */
    private Collection<String> getDisplayedSigns() {
        TreeSet<String> result = new TreeSet<>(
                ManuelDeCodage.getCodeComparator());
        // run through the possible signs...
        ListModel<String> listModel = simplePalette.getSignTable().getModel();
        for (int i = 0; i < listModel.getSize(); i++) {
            String code = listModel.getElementAt(i);
            result.add(code);
        }
        return result;
    }

    public JHieroglyphicPalette getSimplePalette() {
        return simplePalette;
    }

    /**
     * Returns a dialog suitable for displaying this palette.
     * <p>
     * Creates the dialog if needed.
     *
     * @return
     */
    public HieroglyphicPaletteDialog getDialog() {
        if (dialog == null) {
            dialog = new HieroglyphicPaletteDialog(this);
        }
        return dialog;
    }

    private final class PaletteRowSelectionListener implements
            ListSelectionListener {

        @Override
        public void valueChanged(ListSelectionEvent e) {
            if (!e.getValueIsAdjusting()) {
                selectedCellChanged();
            }
        }
    }

    /**
     * Mouse listener used to send data to the main window.
     *
     * @author rosmord
     *
     */
    private class SimplePaletteMouseListener extends MouseAdapter {

        @Override
        public void mouseClicked(MouseEvent e) {
            // Retrieve the code corresponding to the clicked cell.
            JList<String> table = simplePalette.getSignTable();
            String code = table.getSelectedValue();

            if (code == null || "".equals(code)) {
                return;
            }
            // If there is a code, fill the data
            // fillData(code);
            // In the case of double click, send the data
            if (e.getClickCount() >= 2) {
                sendCode(code);
            }
        }
    }

    /**
     * Sets the listener which will be warned when the palette is clicked.
     *
     * @param hieroglyphPaletteListener
     */
    public void setHieroglyphPaletteListener(
            HieroglyphPaletteListener hieroglyphPaletteListener) {
        this.hieroglyphPaletteListener = hieroglyphPaletteListener;
    }

    private void sendCode(String code) {
        if (hieroglyphPaletteListener != null) {
            hieroglyphPaletteListener.signSelected(code);
        }

        lastUsed.add(code);
    }

    /**
     * Update the various fields displaying the current sign using the available
     * data.
     *
     * @param code
     */
    private void setSelectedCode(String code) {
        selectedSignCodeIndex = (selectedSignCodeIndex + 1)
                % selectedSignCodes.length;
        selectedSignCodes[selectedSignCodeIndex] = code;
        displaySelectedSignInfo();
        updateSubSignCombobox();
    }

    /**
     * Displays info about the currently selected sign.
     *
     * @param signIndex
     */
    private void displaySelectedSignInfo() {
        String code = getSelectedCode();
        SignInfoPanel info = simplePalette.getSignInfoPanel();

        if ("".equals(code)) {
            info.clear();
        } else {
            HieroglyphIconBuilder iconBuilder = new HieroglyphIconBuilder(hieroglyphicFontManager,
                    simplePalette);
            CanonicalCode canonicalCode = ManuelDeCodage.getInstance().getCanonicalCode(code);
            info.getPictureLabel().setIcon(signIcon(iconBuilder, code, scaled(CARD_SIGN_HEIGHT), 4));

            List<String> values = hieroglyphsDatabase.getValuesFor(code);
            if (values == null) {
                values = new ArrayList<>();
            }

            List<CodeLink> variants = new ArrayList<>();
            List<SignVariant> sortedVariants = new ArrayList<>(hieroglyphsDatabase.getVariants(code));
            Collections.sort(sortedVariants);
            for (SignVariant variant : sortedVariants) {
                variants.add(new CodeLink(variant.getCode(), variantTypeLabel(variant),
                        signIcon(iconBuilder, variant.getCode(), scaled(LINK_SIGN_HEIGHT), 1)));
            }

            List<CodeLink> parts = new ArrayList<>();
            List<String> sortedParts = new ArrayList<>(hieroglyphsDatabase.getSignsIn(code));
            sortedParts.sort(ManuelDeCodage.getCodeComparator());
            String partLabel = JSeshMessages.getString("palette.info.part");
            for (String part : sortedParts) {
                parts.add(new CodeLink(part, partLabel,
                        signIcon(iconBuilder, part, scaled(LINK_SIGN_HEIGHT), 1)));
            }

            ShapeChar shape = hieroglyphicFontManager.get(canonicalCode);
            String glyphDocumentation = shape == null ? "" : shape.getDocumentation();

            info.display(code, values, hieroglyphsDatabase.getTagsForSign(code), variants, parts,
                    hieroglyphsDatabase.getDescriptionFor(code), glyphDocumentation);
            info.getInUserPaletteCheckBox().setSelected(userPalette.contains(code));
        }
        variantSet = null;
        partSet = null;
    }

    /// The picture of a sign, for the sign card.
    private Icon signIcon(HieroglyphIconBuilder iconBuilder, String code, int height, int padding) {
        IconRenderOptions options = IconRenderOptions.DEFAULT.copy()
                .transparent(true)
                .fit(true)
                .dimension(Math.ceilDiv(height * 13, 10), height)
                .padding(padding).build();
        return iconBuilder.createHieroglyphIcon(ManuelDeCodage.getInstance().getCanonicalCode(code), options);
    }

    /// The name of the relation between a sign and one of its variants.
    private static String variantTypeLabel(SignVariant variant) {
        return JSeshMessages.getString("palette.info.variantType." + variant.getType().toString());
    }

    /**
     * Circle through the list of selected signs.
     */
    private void selectPreviousSign() {
        // Previous code (modulo the size of the buffer)
        selectedSignCodeIndex = (selectedSignCodeIndex
                + selectedSignCodes.length - 1)
                % selectedSignCodes.length;
        displaySelectedSignInfo();
    }

    private void filterFromContainsCB() {
        Optional<ListItem<String>> optSelected = ComboboxUtils.getSelectedItem(simplePalette.getContainsCB());
        optSelected.ifPresent(selected -> {
            if (selected instanceof DataListItem<String> selectedFilter) {
                selectFilteredContaining(selectedFilter.getValue());
                selectNoFamily();
            }
        });        
    }

    /**
     * Sets the selected family to "none".
     * <p>
     * Called when a manipulation invalidate the currently selected family. (for
     * instance, filtering signs by transliteration).
     * <p>
     * If we don't do that, on the mac, the user can't directly reselect the
     * previously displayed sign family.
     */
    private void selectNoFamily() {
        simplePalette.getCategoryChooserCB().setSelectedIndex(0);
    }

    private void updateSecondaryTagCB() {
        TreeSet<String> tags = new TreeSet<>();// Strings...
        // run through the possible signs...
        Collection<String> displayedSigns = getDisplayedSigns();
        for (String code : displayedSigns) {
            tags.addAll(hieroglyphsDatabase.getTagsForSign(code));
        }
        DefaultComboBoxModel<String> secondaryCBModel = new DefaultComboBoxModel<>(
                tags.toArray(new String[tags.size()]));
        simplePalette.getSecondaryTagCB().setModel(secondaryCBModel);
    }

    private String getMainTag() {
        return (String) simplePalette.getTagChooserCB().getSelectedItem();
    }
}

/*
Copyright Serge Rosmorduc
contributor(s) : Serge J. P. Thomas for the fonts
serge.rosmorduc@qenherkhopeshef.org

This software is a computer program whose purpose is to edit ancient egyptian hieroglyphic texts.

This software is governed by the CeCILL license under French law and
abiding by the rules of distribution of free software.  You can  use, 
modify and/ or redistribute the software under the terms of the CeCILL
license as circulated by CEA, CNRS and INRIA at the following URL
"http://www.cecill.info". 

As a counterpart to the access to the source code and  rights to copy,
modify and redistribute granted by the license, users are provided only
with a limited warranty  and the software's author,  the holder of the
economic rights,  and the successive licensors  have only  limited
liability. 

In this respect, the user's attention is drawn to the risks associated
with loading,  using,  modifying and/or developing or reproducing the
software by the user in light of its specific status of free software,
that may mean  that it is complicated to manipulate,  and  that  also
therefore means  that it is reserved for developers  and  experienced
professionals having in-depth computer knowledge. Users are therefore
encouraged to load and test the software's suitability as regards their
requirements in conditions enabling the security of their systems and/or 
data to be ensured and,  more generally, to use and operate it in the 
same conditions as regards security. 

The fact that you are presently reading this means that you have had
knowledge of the CeCILL license and that you accept its terms.
 */
package jsesh.jhotdraw.preferences.application.ui;

import java.awt.Component;
import java.util.Locale;

import jsesh.model.constants.TextDirection;
import jsesh.ui.editor.arrows.ArrowKeyPolicies;
import jsesh.ui.editor.arrows.ArrowKeyPreferences;

import jsesh.jhotdraw.preferences.application.model.ApplicationUIPreferences;
import jsesh.jhotdraw.preferences.application.model.UiTheme;
import jsesh.jhotdraw.utils.PanelBuilder;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import jsesh.resources.JSeshMessages;

/**
 * Panel for various (ui linked) preferences.
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 */
public class JOtherPreferences {

    /**
     * Locales the user interface is available in.
     * <p>
     * {@code null} stands for "use the system default locale".
     */
    private static final Locale[] AVAILABLE_LOCALES = {
        null,
        Locale.ENGLISH,
        Locale.FRENCH,
        Locale.ITALIAN,
        Locale.GERMAN,
        Locale.forLanguageTag("ar"),
        Locale.forLanguageTag("es"),
        Locale.forLanguageTag("pt"),
        Locale.forLanguageTag("sv")
    };

    private JPanel panel;
    private JComboBox<LocaleItem> localeSelector;
    private JComboBox<Float> uiScaleSelector;
    private JComboBox<UiTheme> themeSelector;
    private JComboBox<ArrowKeyPolicies> arrowKeyPolicy;
    private JComboBox<String> arrowKeys;


    public JOtherPreferences() {
        init();
        layout();
    }


    private void init() {
        panel = new JPanel();
        uiScaleSelector = new JComboBox<>();
        for (float scale : ApplicationUIPreferences.AVAILABLE_UI_SCALES) {
            uiScaleSelector.addItem(scale);
        }
        uiScaleSelector.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                return super.getListCellRendererComponent(list, uiScaleLabel((Float) value),
                        index, isSelected, cellHasFocus);
            }
        });
        themeSelector = new JComboBox<>(UiTheme.values());
        themeSelector.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                String text = value == null ? ""
                        : JSeshMessages.getString("otherPrefs.theme." + ((UiTheme) value).name());
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        localeSelector = new JComboBox<>();
        for (Locale locale : AVAILABLE_LOCALES) {
            localeSelector.addItem(new LocaleItem(locale));
        }
        arrowKeyPolicy = new JComboBox<>(ArrowKeyPolicies.values());
        arrowKeyPolicy.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                String text = value == null ? ""
                        : JSeshMessages.getString("otherPrefs.arrowKeys.policy." + ((ArrowKeyPolicies) value).name());
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        // Index 0: right arrow is forward; index 1: right arrow is backward.
        arrowKeys = new JComboBox<>(new String[]{
            JSeshMessages.getString("otherPrefs.arrowKeys.rightIsForward"),
            JSeshMessages.getString("otherPrefs.arrowKeys.rightIsBackward")
        });
    }

    private void layout() {
        panel.setLayout(new MigLayout());
        PanelBuilder helper = new PanelBuilder(panel);
        helper.addLabel("otherPrefs.uiScale.label");
        panel.add(uiScaleSelector, "span, grow, wrap");
        panel.add(new JLabel(JSeshMessages.getString("otherPrefs.uiScale.comment")), "span, grow, wrap");
        helper.addLabel("otherPrefs.theme.label");
        panel.add(themeSelector, "span, grow, wrap");
        panel.add(new JLabel(JSeshMessages.getString("otherPrefs.theme.comment")), "span, grow, wrap");
        helper.addLabel("otherPrefs.locale.label");
        panel.add(localeSelector, "span, grow, wrap");
        JLabel localeComment= new JLabel(JSeshMessages.getString("otherPrefs.locale.comment"));
        panel.add(localeComment, "span, grow, wrap");
        helper.addLabel("otherPrefs.arrowKeys.policy.label");
        panel.add(arrowKeyPolicy, "span, grow, wrap");
        helper.addLabel("otherPrefs.arrowKeys.label");
        panel.add(arrowKeys, "span, grow, wrap");
        panel.add(new JLabel(JSeshMessages.getString("otherPrefs.arrowKeys.comment")), "span, grow, wrap");
    }

    public JPanel getPanel() {
        return panel;
    }


    public void loadPreferences() {
        ApplicationUIPreferences prefs = ApplicationUIPreferences.getFromPreferences();
        uiScaleSelector.setSelectedItem(closestAvailableScale(prefs.getUiScale()));
        themeSelector.setSelectedItem(prefs.getTheme());
        localeSelector.setSelectedItem(new LocaleItem(prefs.getLocale()));
        arrowKeyPolicy.setSelectedItem(ArrowKeyPreferences.getPolicy());
        arrowKeys.setSelectedIndex(ArrowKeyPreferences.getDefaultDirection().isLeftToRight() ? 0 : 1);
    }

    void savePreferences() {
        ApplicationUIPreferences prefs = new ApplicationUIPreferences();
        Float scale = (Float) uiScaleSelector.getSelectedItem();
        prefs.setUiScale(scale == null ? 0f : scale);
        prefs.setTheme((UiTheme) themeSelector.getSelectedItem());
        LocaleItem selected = (LocaleItem) localeSelector.getSelectedItem();
        prefs.setLocale(selected == null ? null : selected.getLocale());
        prefs.savetoPreferences();
        ArrowKeyPreferences.setPolicy((ArrowKeyPolicies) arrowKeyPolicy.getSelectedItem());
        ArrowKeyPreferences.setDefaultDirection(arrowKeys.getSelectedIndex() == 0
                ? TextDirection.LEFT_TO_RIGHT : TextDirection.RIGHT_TO_LEFT);
    }

    /// Label of a scale in the selector: "Automatic", or a percentage.
    private static String uiScaleLabel(Float scale) {
        if (scale == null) {
            return "";
        }
        if (scale <= 0) {
            return JSeshMessages.getString("otherPrefs.uiScale.automatic");
        }
        return Math.round(scale * 100) + " %";
    }

    /// The proposed scale nearest to `scale` (a value from the preferences may
    /// not be one of them).
    private static Float closestAvailableScale(float scale) {
        float best = 0f;
        for (float candidate : ApplicationUIPreferences.AVAILABLE_UI_SCALES) {
            if (Math.abs(candidate - scale) < Math.abs(best - scale)) {
                best = candidate;
            }
        }
        return best;
    }

    /**
     * Wraps a locale together with a human-readable label for the combo box.
     * <p>
     * A {@code null} locale represents the system default.
     */
    private static final class LocaleItem {
        private final Locale locale;

        LocaleItem(Locale locale) {
            this.locale = locale;
        }

        Locale getLocale() {
            return locale;
        }

        @Override
        public String toString() {
            if (locale == null) {
                return JSeshMessages.getString("otherPrefs.locale.systemDefault");
            }
            // Display the language name in its own language.
            String name = locale.getDisplayLanguage(locale);
            if (name.isEmpty()) {
                name = locale.toLanguageTag();
            }
            return name;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof LocaleItem)) {
                return false;
            }
            LocaleItem other = (LocaleItem) obj;
            if (locale == null) {
                return other.locale == null;
            }
            return locale.equals(other.locale);
        }

        @Override
        public int hashCode() {
            return locale == null ? 0 : locale.hashCode();
        }
    }
}

package jsesh.ui.export.svg;

import java.awt.Component;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;

import jsesh.render.draw.ConfigurableSignAnnotator;
import jsesh.render.draw.SvgSignAnnotationOptions;
import jsesh.resources.JSeshMessages;
import jsesh.ui.export.generic.ExportOptionPanel;
import net.miginfocom.swing.MigLayout;

/// The options of the SVG export: embedded MdC, and sign annotations.
@SuppressWarnings("serial")
class SVGOptionPanel extends ExportOptionPanel {

    private final SVGExporter exporter;

    private final JCheckBox includeMdCField;
    private final JCheckBox codeField;
    private final JCheckBox sidField;
    private final JCheckBox endingField;
    private final JCheckBox grammarField;
    private final JCheckBox zoneField;
    private final JTextField modifiersField;

    SVGOptionPanel(Component popupParent, SVGExporter exporter) {
        super(popupParent, JSeshMessages.getString("SVGExporter.options.title"));
        this.exporter = exporter;
        SvgSignAnnotationOptions options = exporter.getAnnotationOptions();
        includeMdCField = checkBox("SVGExporter.options.includeMdC", exporter.isIncludeMdC());
        codeField = checkBox("SVGExporter.options.code", options.code());
        sidField = checkBox("SVGExporter.options.sid", options.sid());
        endingField = checkBox("SVGExporter.options.ending", options.ending());
        grammarField = checkBox("SVGExporter.options.grammar", options.grammar());
        zoneField = checkBox("SVGExporter.options.zone", options.zone());
        modifiersField = new JTextField(options.exportedModifiers(), 20);
        modifiersField.setToolTipText(JSeshMessages.getString("SVGExporter.options.modifiers.toolTip"));

        setLayout(new MigLayout("insets dialog, wrap 2", "[right][grow]"));
        add(includeMdCField, "span 2, left, wrap");
        add(new JLabel(JSeshMessages.getString("SVGExporter.options.annotations")));
        add(new JSeparator(), "growx, wrap");
        add(codeField, "span 2, left, wrap");
        add(sidField, "span 2, left, wrap");
        add(endingField, "span 2, left, wrap");
        add(grammarField, "span 2, left, wrap");
        add(zoneField, "span 2, left, wrap");
        add(new JLabel(JSeshMessages.getString("SVGExporter.options.modifiers")));
        add(modifiersField, "growx");
    }

    private static JCheckBox checkBox(String key, boolean value) {
        JCheckBox box = new JCheckBox(JSeshMessages.getString(key), value);
        return box;
    }

    /// Shows the panel; when the list of modifiers is incorrect, explains
    /// why and shows it again.
    @Override
    public int askAndSet() {
        while (true) {
            int rc = JOptionPane.showConfirmDialog(getPopupParent(), this,
                    JSeshMessages.getString("SVGExporter.options.title"),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (rc != JOptionPane.OK_OPTION) {
                return JOptionPane.CANCEL_OPTION;
            }
            String error = ConfigurableSignAnnotator.checkModifierList(modifiersField.getText());
            if (error == null) {
                setOptions();
                return rc;
            }
            JOptionPane.showMessageDialog(getPopupParent(),
                    JSeshMessages.getString("SVGExporter.options.modifiers.error") + "\n" + error,
                    JSeshMessages.getString("SVGExporter.options.title"),
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    @Override
    public void setOptions() {
        exporter.setIncludeMdC(includeMdCField.isSelected());
        exporter.setAnnotationOptions(new SvgSignAnnotationOptions(
                codeField.isSelected(), sidField.isSelected(),
                endingField.isSelected(), grammarField.isSelected(), zoneField.isSelected(),
                modifiersField.getText().strip()));
    }
}

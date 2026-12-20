package jsesh.appli.dialogs;

import java.awt.Component;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import net.miginfocom.swing.MigLayout;

import jsesh.appli.actions.BundleHelper;
import jsesh.defaults.HieroglyphResources;
import jsesh.document.HieroglyphicTextModel;
import jsesh.model.Cadrat;
import jsesh.model.HieroglyphicText;
import jsesh.model.TopItem;
import jsesh.model.constants.SymbolCodes;
import jsesh.parser.MDCSyntaxError;
import jsesh.render.style.JSeshStyle;
import jsesh.ui.editor.JMDCField;

/// Asks for a sign and for its replacement, each one typed in a Manuel de Codage
/// field. The *Replace* button is only enabled when both fields hold exactly one
/// plain sign.
public class ReplaceSignDialog {

    /// The codes chosen by the user.
    public record Choice(String sign, String replacement) {
    }

    private final JDialog dialog;
    private final JMDCField signField;
    private final JMDCField replacementField;
    private final JButton replaceButton = new JButton(label("edit.replaceSign.replace"));
    private Choice choice;

    private ReplaceSignDialog(Component parent, HieroglyphResources resources) {
        dialog = new JDialog(parent == null ? null : SwingUtilities.getWindowAncestor(parent),
                label("edit.replaceSign.title"), JDialog.DEFAULT_MODALITY_TYPE);
        signField = new JMDCField(150, 60, JSeshStyle.DEFAULT, resources);
        replacementField = new JMDCField(150, 60, JSeshStyle.DEFAULT, resources);

        JButton cancelButton = new JButton(label("edit.replaceSign.cancel"));
        cancelButton.addActionListener(e -> dialog.dispose());
        replaceButton.addActionListener(e -> accept());
        for (JMDCField field : new JMDCField[] {signField, replacementField}) {
            field.setBorder(BorderFactory.createLoweredBevelBorder());
            field.getHieroglyphicTextModel().addListener(event -> updateButton());
            field.addActionListener(e -> accept()); // Enter
        }

        JPanel panel = new JPanel(new MigLayout("insets dialog", "[right][grow,fill]", "[][]unrelated[]unrelated[]"));
        panel.add(new JLabel(label("edit.replaceSign.sign")));
        panel.add(signField, "wrap");
        panel.add(new JLabel(label("edit.replaceSign.replacement")));
        panel.add(replacementField, "wrap");
        panel.add(new JLabel(label("edit.replaceSign.help")), "span, left, wrap");
        panel.add(cancelButton, "span, split 2, right, tag cancel");
        panel.add(replaceButton, "tag ok");

        dialog.setContentPane(panel);
        dialog.getRootPane().setDefaultButton(replaceButton);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        updateButton();
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
    }

    /// Shows the dialog, and waits until it is closed.
    ///
    /// @param parent the component the dialog belongs to.
    /// @param resources the signs, including those of the document.
    /// @return the user's choice, empty if the dialog was cancelled.
    public static Optional<Choice> ask(Component parent, HieroglyphResources resources) {
        ReplaceSignDialog d = new ReplaceSignDialog(parent, resources);
        SwingUtilities.invokeLater(d.signField::requestFocusInWindow);
        d.dialog.setVisible(true);
        return Optional.ofNullable(d.choice);
    }

    private void updateButton() {
        replaceButton.setEnabled(currentChoice().isPresent());
    }

    private void accept() {
        currentChoice().ifPresent(c -> {
            choice = c;
            dialog.dispose();
        });
    }

    private Optional<Choice> currentChoice() {
        Optional<String> sign = loneSignCode(signField.getHieroglyphicTextModel().getHieroglyphicText());
        Optional<String> replacement = loneSignCode(
                replacementField.getHieroglyphicTextModel().getHieroglyphicText());
        if (sign.isPresent() && replacement.isPresent()) {
            return Optional.of(new Choice(sign.get(), replacement.get()));
        }
        return Optional.empty();
    }

    /// The code of the sign, if `text` is made of one plain sign and nothing
    /// else: no size, rotation, shading, cartouche, etc.
    static Optional<String> loneSignCode(HieroglyphicText text) {
        if (text.getNumberOfChildren() != 1
                || !(text.getTopItemAt(0) instanceof Cadrat quadrat)
                || !quadrat.containsOnlyOneSign()
                || quadrat.getLoneSign().getType() != SymbolCodes.MDCCODE) {
            return Optional.empty();
        }
        String code = quadrat.getLoneSign().getCode();
        try {
            List<TopItem> plain = new HieroglyphicTextModel().buildItems(code);
            boolean isPlain = plain.size() == 1 && quadrat.equalsIgnoreId(plain.get(0));
            return isPlain ? Optional.of(code) : Optional.empty();
        } catch (MDCSyntaxError e) {
            return Optional.empty();
        }
    }

    private static String label(String key) {
        return BundleHelper.getInstance().getLabel(key);
    }
}

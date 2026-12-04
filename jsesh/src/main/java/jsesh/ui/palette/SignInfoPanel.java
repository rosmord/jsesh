/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.palette;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import jsesh.resources.JSeshMessages;
import jsesh.ui.editor.JMDCEditor;
import jsesh.utils.swing.ThemeColors;
import jsesh.utils.swing.WrapLayout;
import net.miginfocom.swing.MigLayout;

/// The "sign card" of the palette: everything JSesh knows about the selected sign.
///
/// Shows the picture and code of the sign, the commands which apply to it, its
/// values, tags, variants and parts, the notice written about it (MdC text,
/// displayed in a [JMDCEditor]) and the documentation of its glyph. Variants and
/// parts are links: a click is sent to the [#setLinkListener(Consumer)] listener.
///
/// The notice can be folded: it then shows its first words only, so that the
/// user knows it exists (see [#setNoticeExpanded(boolean)]).
///
/// The panel is meant to be placed in a scroll pane, whose width it follows (it
/// never scrolls horizontally). It is filled by [PalettePresenter].
@SuppressWarnings("serial")
public class SignInfoPanel extends JPanel implements Scrollable {

    /// A link to another sign (variant or part).
    ///
    /// @param code the code of the sign.
    /// @param description the relation with the displayed sign (e.g. "partial variant").
    /// @param icon the picture of the sign, or null.
    public record CodeLink(String code, String description, Icon icon) {
    }

    /// Number of characters of the notice shown when it is folded.
    private static final int PREVIEW_LENGTH = 120;

    /// Text segments (latin, italic, bold, transliteration) of a MdC text.
    private static final Pattern TEXT_SEGMENT = Pattern.compile("\\+[libt]([^+]*)");

    private final JLabel pictureLabel = new JLabel();
    private final JLabel codeLabel = new JLabel();

    private final JButton insertButton = new JButton();
    private final JButton showVariantsButton = new JButton();
    private final JButton showContainingButton = new JButton();
    private final JButton backButton = new JButton();
    private final JCheckBox inUserPaletteCheckBox = new JCheckBox();

    private final JLabel valuesLabel = sectionLabel("palette.info.values");
    private final JTextArea valuesText = wrappingText();
    private final JLabel tagsLabel = sectionLabel("palette.info.tags");
    private final JTextArea tagsText = wrappingText();
    private final JLabel variantsLabel = sectionLabel("palette.info.variants");
    private final JPanel variantsPanel = linkPanel();
    private final JLabel partsLabel = sectionLabel("palette.info.parts");
    private final JPanel partsPanel = linkPanel();

    private final JButton noticeHeader = new JButton();
    private final JLabel noticePreview = new JLabel();
    private final JMDCEditor noticeEditor = new JMDCEditor();

    private final JLabel glyphInfoLabel = sectionLabel("palette.info.glyphInfo");
    private final JTextArea glyphInfoText = wrappingText();

    private boolean noticeExpanded = true;
    private boolean hasNotice = false;

    private Consumer<String> linkListener = code -> {
    };
    private Consumer<Boolean> noticeToggleListener = expanded -> {
    };

    /// Width of the panel at the last layout, to reflow the wrapped texts.
    private int lastWidth = -1;

    public SignInfoPanel() {
        initComponents();
    }

    private void initComponents() {
        setLayout(new MigLayout("insets dialog, hidemode 3, fillx", "[][grow, fill]", "[]"));

        // Header: picture and code.
        pictureLabel.setHorizontalAlignment(SwingConstants.CENTER);
        Font labelFont = UIManager.getFont("Label.font");
        if (labelFont != null) {
            codeLabel.setFont(labelFont.deriveFont(Font.BOLD, labelFont.getSize2D() * 1.4f));
        }
        add(pictureLabel, "span 2, split 2, aligny center");
        add(codeLabel, "aligny center, wrap");

        // Commands which apply to the sign.
        insertButton.setText(JSeshMessages.getString("palette.info.insert"));
        insertButton.setToolTipText(JSeshMessages.getString("palette.info.insert.tooltip"));
        showVariantsButton.setIcon(loadBlackIcon("/jsesh/ui/palette/var.png")); // NOI18N
        showVariantsButton.setToolTipText(JSeshMessages.getString("palette.info.variantsButton.tooltip"));
        showContainingButton.setIcon(loadBlackIcon("/jsesh/ui/palette/partof.png")); // NOI18N
        showContainingButton.setToolTipText(JSeshMessages.getString("palette.info.containingButton.tooltip"));
        backButton.setIcon(new ImageIcon(getClass().getResource("/jsesh/ui/palette/stock_left-16.png"))); // NOI18N
        backButton.setToolTipText(JSeshMessages.getString("palette.info.back.tooltip"));
        inUserPaletteCheckBox.setText(JSeshMessages.getString("palette.info.userPalette"));
        inUserPaletteCheckBox.setToolTipText(JSeshMessages.getString("palette.info.userPalette.tooltip"));

        JPanel commands = new JPanel(new WrapLayout(4, 0));
        commands.setOpaque(false);
        commands.add(insertButton);
        commands.add(showVariantsButton);
        commands.add(showContainingButton);
        commands.add(backButton);
        commands.add(inUserPaletteCheckBox);
        add(commands, "span 2, growx, wmin 0, wrap");

        // Definition list.
        addDefinition(valuesLabel, valuesText);
        addDefinition(tagsLabel, tagsText);
        addDefinition(variantsLabel, variantsPanel);
        addDefinition(partsLabel, partsPanel);

        // The notice.
        noticeHeader.setBorderPainted(false);
        noticeHeader.setContentAreaFilled(false);
        noticeHeader.setFocusPainted(false);
        noticeHeader.setMargin(new Insets(0, 0, 0, 0));
        noticeHeader.setBorder(BorderFactory.createEmptyBorder());
        noticeHeader.setHorizontalAlignment(SwingConstants.LEADING);
        noticeHeader.setToolTipText(JSeshMessages.getString("palette.info.notice.tooltip"));
        noticeHeader.setFont(noticeHeader.getFont().deriveFont(Font.BOLD));
        noticeHeader.addActionListener(e -> {
            setNoticeExpanded(!noticeExpanded);
            noticeToggleListener.accept(noticeExpanded);
        });
        add(noticeHeader, "span 2, growx, gaptop unrel, wrap");

        noticePreview.setFont(noticePreview.getFont().deriveFont(Font.ITALIC));
        noticePreview.setForeground(UIManager.getColor("Label.disabledForeground"));
        add(noticePreview, "span 2, growx, wmin 0, wrap");

        noticeEditor.setEditable(false);
        noticeEditor.setScale(1.4);
        // The notice follows the width of the panel.
        noticeEditor.setWrapToComponentWidth(true);
        add(noticeEditor, "span 2, growx, wmin 0, wrap");

        // Documentation of the glyph (from the font).
        glyphInfoText.setFont(glyphInfoText.getFont().deriveFont(glyphInfoText.getFont().getSize2D() * 0.9f));
        add(glyphInfoLabel, "span 2, gaptop unrel, wrap");
        add(glyphInfoText, "span 2, growx, wmin 0, wrap");

        // The wrapped texts and link panels compute their height from their
        // width: lay them out again when the width changes.
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (getWidth() != lastWidth) {
                    lastWidth = getWidth();
                    SwingUtilities.invokeLater(() -> revalidate());
                }
            }
        });
        updateNoticeDisplay();
        clear();
    }

    private void addDefinition(JLabel label, JComponent value) {
        add(label, "aligny top");
        add(value, "growx, wmin 0, wrap");
    }

    private static JLabel sectionLabel(String key) {
        JLabel label = new JLabel(JSeshMessages.getString(key));
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        return label;
    }

    private static JTextArea wrappingText() {
        JTextArea text = new JTextArea();
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setOpaque(false);
        text.setBorder(BorderFactory.createEmptyBorder());
        Font labelFont = UIManager.getFont("Label.font");
        if (labelFont != null) {
            text.setFont(labelFont);
        }
        return text;
    }

    private static JPanel linkPanel() {
        JPanel panel = new JPanel(new WrapLayout(2, 0));
        panel.setOpaque(false);
        return panel;
    }

    /// Loads one of the black pictures of the palette, adapted to the theme.
    private ImageIcon loadBlackIcon(String resource) {
        try {
            BufferedImage picture = ImageIO.read(getClass().getResource(resource));
            return new ImageIcon(ThemeColors.adaptBlackPicture(picture));
        } catch (IOException e) {
            throw new UncheckedIOException("Can't read " + resource, e);
        }
    }

    /// Empties the card (no sign selected).
    public void clear() {
        pictureLabel.setIcon(null);
        codeLabel.setText(" ");
        valuesText.setText("");
        tagsText.setText("");
        variantsPanel.removeAll();
        partsPanel.removeAll();
        setNotice("");
        glyphInfoText.setText("");
        updateVisibility();
        setCommandsEnabled(false);
    }

    /// Displays a sign.
    ///
    /// The picture of the sign is drawn by the caller in [#getPictureLabel()].
    ///
    /// @param code the code of the sign.
    /// @param values its values (may be empty).
    /// @param tags its tags (may be empty).
    /// @param variants links to its variants.
    /// @param parts links to the signs it contains.
    /// @param notice the notice about the sign, in MdC (may be empty).
    /// @param glyphDocumentation the documentation of the glyph (may be empty).
    public void display(String code, List<String> values, Collection<String> tags,
            List<CodeLink> variants, List<CodeLink> parts, String notice, String glyphDocumentation) {
        codeLabel.setText(code);
        valuesText.setText(String.join(", ", values));
        tagsText.setText(String.join(", ", tags));
        fillLinks(variantsPanel, variants);
        fillLinks(partsPanel, parts);
        setNotice(notice == null ? "" : notice);
        glyphInfoText.setText(glyphDocumentation == null ? "" : glyphDocumentation.trim());
        updateVisibility();
        setCommandsEnabled(true);
        revalidate();
        repaint();
        // Show the top of the card for a new sign.
        scrollRectToVisible(new Rectangle(0, 0, 1, 1));
    }

    private void setCommandsEnabled(boolean enabled) {
        insertButton.setEnabled(enabled);
        showVariantsButton.setEnabled(enabled);
        showContainingButton.setEnabled(enabled);
        inUserPaletteCheckBox.setEnabled(enabled);
    }

    private void fillLinks(JPanel panel, List<CodeLink> links) {
        panel.removeAll();
        for (CodeLink link : links) {
            JButton button = new JButton(link.code(), link.icon());
            button.putClientProperty("JButton.buttonType", "toolBarButton"); // FlatLaf: flat button.
            button.setMargin(new Insets(1, 2, 1, 2));
            button.setFocusable(false);
            button.setToolTipText(link.code() + " (" + link.description() + ")");
            button.addActionListener(e -> linkListener.accept(link.code()));
            panel.add(button);
        }
    }

    private void setNotice(String mdc) {
        hasNotice = !mdc.isBlank();
        try {
            noticeEditor.setMDCText(mdc);
        } catch (RuntimeException e) {
            noticeEditor.setMDCText("+l" + JSeshMessages.getString("palette.info.erroneousNotice") + "+s");
        }
        noticePreview.setText(previewOf(mdc));
        updateNoticeDisplay();
    }

    /// The first words of the text segments of a MdC text.
    static String previewOf(String mdc) {
        StringBuilder text = new StringBuilder();
        Matcher matcher = TEXT_SEGMENT.matcher(mdc);
        while (matcher.find() && text.length() < PREVIEW_LENGTH) {
            String segment = matcher.group(1).replaceAll("\\s+", " ").trim();
            if (!segment.isEmpty()) {
                if (text.length() > 0) {
                    text.append(' ');
                }
                text.append(segment);
            }
        }
        if (text.length() > PREVIEW_LENGTH) {
            text.setLength(PREVIEW_LENGTH);
            text.append('…');
        }
        return text.toString();
    }

    private void updateVisibility() {
        valuesLabel.setVisible(!valuesText.getText().isEmpty());
        valuesText.setVisible(valuesLabel.isVisible());
        tagsLabel.setVisible(!tagsText.getText().isEmpty());
        tagsText.setVisible(tagsLabel.isVisible());
        variantsLabel.setVisible(variantsPanel.getComponentCount() > 0);
        variantsPanel.setVisible(variantsLabel.isVisible());
        partsLabel.setVisible(partsPanel.getComponentCount() > 0);
        partsPanel.setVisible(partsLabel.isVisible());
        glyphInfoLabel.setVisible(!glyphInfoText.getText().isEmpty());
        glyphInfoText.setVisible(glyphInfoLabel.isVisible());
    }

    private void updateNoticeDisplay() {
        String title = JSeshMessages.getString("palette.info.notice");
        noticeHeader.setText((noticeExpanded ? "▾ " : "▸ ") + title);
        noticeHeader.setVisible(hasNotice);
        noticeEditor.setVisible(hasNotice && noticeExpanded);
        noticePreview.setVisible(hasNotice && !noticeExpanded);
        revalidate();
    }

    /// Unfolds or folds the notice.
    ///
    /// Folded, the notice shows its first words only.
    ///
    /// @param expanded true to show the whole notice.
    public void setNoticeExpanded(boolean expanded) {
        if (expanded != noticeExpanded) {
            noticeExpanded = expanded;
            updateNoticeDisplay();
        }
    }

    public boolean isNoticeExpanded() {
        return noticeExpanded;
    }

    /// Sets the scale of the notice text.
    ///
    /// @param scale the scale of the [JMDCEditor] which displays it.
    public void setNoticeScale(double scale) {
        noticeEditor.setScale(scale);
    }

    /// Sets what to do when a link to a sign (variant, part) is clicked.
    ///
    /// @param linkListener receives the code of the sign.
    public void setLinkListener(Consumer<String> linkListener) {
        this.linkListener = linkListener;
    }

    /// Sets what to do when the user folds or unfolds the notice.
    ///
    /// Not called by [#setNoticeExpanded(boolean)].
    ///
    /// @param noticeToggleListener receives true if the notice is now unfolded.
    public void setNoticeToggleListener(Consumer<Boolean> noticeToggleListener) {
        this.noticeToggleListener = noticeToggleListener;
    }

    public JLabel getPictureLabel() {
        return pictureLabel;
    }

    public JButton getInsertButton() {
        return insertButton;
    }

    public JButton getShowVariantsButton() {
        return showVariantsButton;
    }

    public JButton getShowContainingButton() {
        return showContainingButton;
    }

    public JButton getBackButton() {
        return backButton;
    }

    public JCheckBox getInUserPaletteCheckBox() {
        return inUserPaletteCheckBox;
    }

    // Scrollable: the panel follows the width of its viewport.

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        int visible = orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
        return Math.max(16, visible - 16);
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() instanceof javax.swing.JViewport viewport
                && viewport.getHeight() > getPreferredSize().height;
    }
}

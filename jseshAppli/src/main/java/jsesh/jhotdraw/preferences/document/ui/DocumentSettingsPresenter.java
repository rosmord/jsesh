/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.preferences.document.ui;

import java.awt.Component;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTabbedPane;

import jsesh.jhotdraw.utils.JSimpleDialog;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.render.style.JSeshStyle;
import jsesh.resources.JSeshMessages;
import net.miginfocom.swing.MigLayout;

/// Presenter for the *Document Settings* dialog: all the settings of a
/// document in one dialog, with three tabs.
///
/// - *Layout*: lines or columns, the direction of the text, the centring of
///   small signs, and the drawing settings of [DrawingSpecificationsPresenter];
/// - *Pages*: the page and its margins, from [PageSpecificationPresenter];
/// - *Model*: the settings used for new documents ("Set as Model" and "Use
///   Model preferences" in the older menus).
///
/// Nothing changes in the document before OK or Apply. "Reset to the Model"
/// only fills the dialog with the model's settings.
public class DocumentSettingsPresenter {

	private final DrawingSpecificationsPresenter drawing = new DrawingSpecificationsPresenter();
	private final PageSpecificationPresenter page = new PageSpecificationPresenter();

	private final JRadioButton linesButton = new JRadioButton(
			JSeshMessages.getString("format.setOrientation_HORIZONTAL.text"));
	private final JRadioButton columnsButton = new JRadioButton(
			JSeshMessages.getString("format.setOrientation_VERTICAL.text"));
	private final JRadioButton leftToRightButton = new JRadioButton(
			JSeshMessages.getString("format.setDirection_LEFT_TO_RIGHT.text"));
	private final JRadioButton rightToLeftButton = new JRadioButton(
			JSeshMessages.getString("format.setDirection_RIGHT_TO_LEFT.text"));
	private final JCheckBox centerSmallSignsBox = new JCheckBox(
			JSeshMessages.getString("format.centerSmallSigns.text"));
	private final JLabel modelMessage = new JLabel(" ");

	private final JTabbedPane tabs = new JTabbedPane();

	private final Supplier<JSeshStyle> model;
	private final Consumer<JSeshStyle> modelSaver;

	/// The style the values of the dialog are applied to: the style of the
	/// document, or the model after "Reset to the Model". It keeps what the
	/// dialog doesn't show (the fonts, for instance).
	private JSeshStyle base;

	/// @param model      gives the style used for new documents.
	/// @param modelSaver saves a style as the one used for new documents.
	public DocumentSettingsPresenter(Supplier<JSeshStyle> model, Consumer<JSeshStyle> modelSaver) {
		this.model = model;
		this.modelSaver = modelSaver;
		ButtonGroup orientation = new ButtonGroup();
		orientation.add(linesButton);
		orientation.add(columnsButton);
		ButtonGroup direction = new ButtonGroup();
		direction.add(leftToRightButton);
		direction.add(rightToLeftButton);
		tabs.addTab(JSeshMessages.getString("documentSettings.tab.layout"), buildLayoutTab());
		tabs.addTab(JSeshMessages.getString("documentSettings.tab.pages"), page.getPanel());
		tabs.addTab(JSeshMessages.getString("documentSettings.tab.model"), buildModelTab());
	}

	private JComponent buildLayoutTab() {
		JPanel text = new JPanel(new MigLayout("insets 0", "[][]", ""));
		text.add(linesButton);
		text.add(columnsButton, "wrap");
		text.add(leftToRightButton);
		text.add(rightToLeftButton, "wrap");
		text.add(centerSmallSignsBox, "span 2");
		text.setBorder(BorderFactory.createTitledBorder(
				JSeshMessages.getString("documentSettings.text.title")));
		JPanel panel = new JPanel(new MigLayout("", "[grow, fill]", ""));
		panel.add(text, "wrap");
		panel.add(drawing.getPanel());
		return panel;
	}

	private JComponent buildModelTab() {
		JButton saveButton = new JButton(JSeshMessages.getString("documentSettings.model.save"));
		saveButton.addActionListener(e -> saveAsModel());
		JButton resetButton = new JButton(JSeshMessages.getString("documentSettings.model.reset"));
		resetButton.addActionListener(e -> resetToModel());
		JPanel panel = new JPanel(new MigLayout("", "[]", ""));
		panel.add(new JLabel(JSeshMessages.getString("documentSettings.model.explanation")), "wrap 16");
		panel.add(saveButton, "wrap");
		panel.add(new JLabel(JSeshMessages.getString("documentSettings.model.save.explanation")), "wrap 16");
		panel.add(resetButton, "wrap");
		panel.add(new JLabel(JSeshMessages.getString("documentSettings.model.reset.explanation")), "wrap 16");
		panel.add(modelMessage);
		return panel;
	}

	/// The values of the dialog become the model for new documents. The
	/// document itself only changes on OK or Apply.
	private void saveAsModel() {
		String error = validationError();
		if (error != null) {
			showError(error);
			return;
		}
		modelSaver.accept(updatePreferences());
		modelMessage.setText(JSeshMessages.getString("documentSettings.model.saved"));
	}

	/// Fills the dialog with the model. The document changes on OK or Apply.
	private void resetToModel() {
		loadPreferences(model.get());
		modelMessage.setText(JSeshMessages.getString("documentSettings.model.loaded"));
	}

	/// Copies a style in the dialog.
	///
	/// @param style the style of the document.
	public void loadPreferences(JSeshStyle style) {
		base = style;
		drawing.loadPreferences(style);
		page.loadPreferences(style);
		boolean vertical = style.options().textOrientation() == TextOrientation.VERTICAL;
		columnsButton.setSelected(vertical);
		linesButton.setSelected(!vertical);
		boolean rtl = style.options().textDirection() == TextDirection.RIGHT_TO_LEFT;
		rightToLeftButton.setSelected(rtl);
		leftToRightButton.setSelected(!rtl);
		centerSmallSignsBox.setSelected(style.options().smallSignCentered());
	}

	/// Applies the values of the dialog to the last loaded style.
	///
	/// @return the new style.
	public JSeshStyle updatePreferences() {
		JSeshStyle result = drawing.updatePreferences(base);
		result = page.updatePreferences(result);
		TextOrientation orientation = columnsButton.isSelected() ? TextOrientation.VERTICAL
				: TextOrientation.HORIZONTAL;
		TextDirection direction = rightToLeftButton.isSelected() ? TextDirection.RIGHT_TO_LEFT
				: TextDirection.LEFT_TO_RIGHT;
		boolean centered = centerSmallSignsBox.isSelected();
		return result.copy().options(o -> o.textOrientation(orientation)
				.textDirection(direction)
				.smallSignCentered(centered)).build();
	}

	/// Checks the values of the dialog.
	///
	/// @return null if they can be used, else the code of the message to show.
	public String validationError() {
		return page.validationError();
	}

	private void showError(String error) {
		JOptionPane.showMessageDialog(tabs, JSeshMessages.getString(error),
				JSeshMessages.getString("documentSettings.title"), JOptionPane.ERROR_MESSAGE);
	}

	/// Shows the dialog, until the values are valid or the user cancels.
	///
	/// @param parent the parent component.
	/// @param apply  applies a style to the document, for the "Apply" button.
	///     The caller must undo it if the result is not OK.
	/// @return [JOptionPane#OK_OPTION] or [JOptionPane#CANCEL_OPTION].
	public int showDialog(Component parent, Consumer<JSeshStyle> apply) {
		modelMessage.setText(" ");
		while (true) {
			JSimpleDialog dialog = new JSimpleDialog(parent, tabs,
					JSeshMessages.getString("documentSettings.title"));
			dialog.setApplyAction(() -> {
				String error = validationError();
				if (error == null) {
					apply.accept(updatePreferences());
				} else {
					showError(error);
				}
			});
			int result = dialog.show();
			dialog.dispose();
			String error = result == JOptionPane.OK_OPTION ? validationError() : null;
			if (error == null) {
				return result;
			}
			showError(error);
		}
	}
}

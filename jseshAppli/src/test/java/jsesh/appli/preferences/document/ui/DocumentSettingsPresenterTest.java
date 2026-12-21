/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.preferences.document.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.JCheckBox;

import org.junit.jupiter.api.Test;

import jsesh.render.style.JSeshStyle;
import jsesh.resources.JSeshMessages;

class DocumentSettingsPresenterTest {

	private static DocumentSettingsPresenter presenter() {
		return new DocumentSettingsPresenter(() -> JSeshStyle.DEFAULT, s -> {
		});
	}

	private static JSeshStyle centred(boolean centred) {
		return JSeshStyle.DEFAULT.copy().options(o -> o.smallSignCentered(centred)).build();
	}

	private static List<JCheckBox> checkBoxes(Component c) {
		List<JCheckBox> result = new ArrayList<>();
		if (c instanceof JCheckBox box) {
			result.add(box);
		}
		if (c instanceof Container container) {
			for (Component child : container.getComponents()) {
				result.addAll(checkBoxes(child));
			}
		}
		return result;
	}

	private static List<JCheckBox> centreSmallSignsBoxes(DocumentSettingsPresenter p) {
		String label = JSeshMessages.getString("layoutSetting.centresmallsigns");
		return checkBoxes(p.tabs).stream().filter(b -> label.equals(b.getText())).toList();
	}

	@Test
	void theCentringOfSmallSignsGoesThroughAnUntouchedDialog() {
		for (boolean value : new boolean[] { false, true }) {
			DocumentSettingsPresenter p = presenter();
			p.loadPreferences(centred(value));
			assertEquals(value, p.updatePreferences().options().smallSignCentered());
		}
	}

	@Test
	void noTwoCheckBoxesHaveTheSameLabel() {
		Set<String> labels = new HashSet<>();
		for (JCheckBox box : checkBoxes(presenter().tabs)) {
			assertTrue(labels.add(box.getText()), "duplicate check box: " + box.getText());
		}
	}

	@Test
	void tickingTheCentringOfSmallSignsCentresThem() {
		DocumentSettingsPresenter p = presenter();
		p.loadPreferences(centred(false));
		List<JCheckBox> boxes = centreSmallSignsBoxes(p);
		assertEquals(1, boxes.size());
		assertFalse(boxes.get(0).isSelected());
		boxes.get(0).setSelected(true);
		assertTrue(p.updatePreferences().options().smallSignCentered());
	}
}

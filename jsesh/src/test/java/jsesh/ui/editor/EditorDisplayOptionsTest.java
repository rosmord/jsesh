/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/// The display options of the editor: defaults, and change events.
class EditorDisplayOptionsTest {

    @Test
    void defaults() {
        EditorDisplayOptions options = new EditorDisplayOptions();
        assertFalse(options.isShowKerningMarks());
        assertFalse(options.isShowLineBreakMarks());
        assertFalse(options.isShowZoneLimits());
        assertFalse(options.isShowTabs());
        assertTrue(options.isShowPageLimits());
    }

    @Test
    void eachChangeFiresItsProperty() {
        EditorDisplayOptions options = new EditorDisplayOptions();
        List<PropertyChangeEvent> events = new ArrayList<>();
        options.addPropertyChangeListener(events::add);
        options.setShowKerningMarks(true);
        options.setShowLineBreakMarks(true);
        options.setShowZoneLimits(true);
        options.setShowTabs(true);
        options.setShowPageLimits(false);
        assertEquals(List.of(EditorDisplayOptions.SHOW_KERNING_MARKS_PROPERTY,
                EditorDisplayOptions.SHOW_LINE_BREAK_MARKS_PROPERTY,
                EditorDisplayOptions.SHOW_ZONE_LIMITS_PROPERTY,
                EditorDisplayOptions.SHOW_TABS_PROPERTY,
                EditorDisplayOptions.SHOW_PAGE_LIMITS_PROPERTY),
                events.stream().map(PropertyChangeEvent::getPropertyName).toList());
    }

    @Test
    void noEventWhenTheValueDoesNotChange() {
        EditorDisplayOptions options = new EditorDisplayOptions();
        List<PropertyChangeEvent> events = new ArrayList<>();
        options.addPropertyChangeListener(events::add);
        options.setShowTabs(false);
        options.setShowPageLimits(true);
        assertTrue(events.isEmpty());
    }

    @Test
    void theEditorHasItsOwnOptions() {
        JMDCEditor first = new JMDCEditor();
        JMDCEditor second = new JMDCEditor();
        first.getDisplayOptions().setShowTabs(true);
        assertFalse(second.getDisplayOptions().isShowTabs());
    }
}

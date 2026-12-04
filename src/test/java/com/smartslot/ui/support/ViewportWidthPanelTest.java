package com.smartslot.ui.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ViewportWidthPanelTest {

    @Test
    void tracksViewportWidth_butNotHeight() {
        ViewportWidthPanel panel = new ViewportWidthPanel();
        assertTrue(panel.getScrollableTracksViewportWidth());
        assertFalse(panel.getScrollableTracksViewportHeight());
    }
}

package com.smartslot.ui.theme;

import com.formdev.flatlaf.FlatLightLaf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.swing.UIManager;
import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class UiThemeDialogButtonDefaultsTest {

    @BeforeAll
    static void setupLaf() {
        FlatLightLaf.setup();
        UiTheme.applyFlatLafDefaults();
    }

    @Test
    void defaultButton_keepsDarkBlueBackgroundWhenFocused() {
        assertEquals(UiTheme.PRIMARY_BLUE, UIManager.getColor("Button.default.background"));
        assertEquals(Color.WHITE, UIManager.getColor("Button.default.foreground"));
        assertEquals(UiTheme.PRIMARY_BLUE, UIManager.getColor("Button.default.focusedBackground"));
        assertEquals(UiTheme.HOVER_BLUE, UIManager.getColor("Button.default.hoverBackground"));
        assertEquals(UiTheme.PRESSED_BLUE, UIManager.getColor("Button.default.pressedBackground"));
        // Regression: focused wash must not stay near-white while foreground is white.
        assertNotEquals(Color.WHITE, UIManager.getColor("Button.default.focusedBackground"));
    }

    @Test
    void secondaryButtons_useNavyOnWhite() {
        assertEquals(UiTheme.CARD_BG, UIManager.getColor("Button.background"));
        assertEquals(UiTheme.PRIMARY_NAVY, UIManager.getColor("Button.foreground"));
        assertEquals(UiTheme.CARD_BG, UIManager.getColor("Button.focusedBackground"));
        assertEquals(UiTheme.TEXT_SECONDARY, UIManager.getColor("Button.disabledText"));
    }
}

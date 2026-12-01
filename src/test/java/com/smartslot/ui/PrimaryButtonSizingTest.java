package com.smartslot.ui;

import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import org.junit.jupiter.api.Test;

import java.awt.FontMetrics;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PrimaryButtonSizingTest {

    @Test
    void primaryButton_preferredWidthFitsFullLabel() {
        PrimaryButton button = new PrimaryButton("Conflict Analysis");
        FontMetrics fm = button.getFontMetrics(button.getFont());
        int textWidth = fm.stringWidth("Conflict Analysis");
        assertTrue(button.getPreferredSize().width >= textWidth,
                "preferred width must fit full label without ellipsis");
        assertTrue(button.getMinimumSize().width >= textWidth);
    }

    @Test
    void secondaryButton_preferredWidthFitsLogout() {
        SecondaryButton button = new SecondaryButton("Logout");
        FontMetrics fm = button.getFontMetrics(button.getFont());
        int textWidth = fm.stringWidth("Logout");
        assertTrue(button.getPreferredSize().width >= textWidth);
    }
}

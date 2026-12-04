package com.smartslot.ui.support;

import javax.swing.JComboBox;
import java.awt.Dimension;
import java.util.Objects;

/** Keeps combo preferred width from expanding parents when display values are long. */
public final class ComboBoxLayoutSupport {

    private ComboBoxLayoutSupport() {
    }

    public static void constrainWidth(JComboBox<?> combo, int preferredWidth) {
        Objects.requireNonNull(combo, "combo");
        int height = combo.getPreferredSize().height;
        Dimension constrained = new Dimension(Math.max(80, preferredWidth), height);
        combo.setPreferredSize(constrained);
        combo.setMinimumSize(new Dimension(80, height));
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }
}

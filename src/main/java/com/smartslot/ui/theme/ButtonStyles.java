package com.smartslot.ui.theme;

import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.AbstractButton;
import java.util.Objects;

/**
 * Central FlatLaf per-component button styles (FlatLaf 3.8 / FlatButtonUI styleable fields).
 * <p>
 * Custom {@code setBackground}/{@code setForeground} alone is insufficient under FlatLaf Light:
 * the UI delegate paints hover/focus fills from {@code Button.hoverBackground} /
 * {@code Button.focusedBackground} (near-white), while application code may keep a white
 * foreground — producing unreadable contrast. These styles bind interactive fill/foreground states.
 * <p>
 * Intentionally omitted style keys (unsupported when SmartSlot replaces {@code FlatButtonBorder}
 * with EmptyBorder / LineBorder / borderless type):
 * {@code borderColor}, {@code focusedBorderColor}, {@code hoverBorderColor},
 * {@code pressedBorderColor}, {@code disabledBorderColor}, {@code focusWidth},
 * {@code innerFocusWidth}. Those keys live on FlatLaf's button border implementation and trigger
 * {@code UnknownStyleException} against the project borders. Visible outlines remain via Swing
 * borders; keyboard focus uses {@code setFocusPainted(true)}.
 */
public final class ButtonStyles {

    private ButtonStyles() {
    }

    public static void applyPrimary(AbstractButton button) {
        Objects.requireNonNull(button, "button");
        button.putClientProperty(FlatClientProperties.STYLE, primaryStyle());
        button.setFocusPainted(true);
        button.setOpaque(true);
    }

    public static void applySecondary(AbstractButton button) {
        Objects.requireNonNull(button, "button");
        button.putClientProperty(FlatClientProperties.STYLE, secondaryStyle());
        button.setFocusPainted(true);
        button.setOpaque(true);
    }

    public static void applySidebar(AbstractButton button, boolean selected) {
        Objects.requireNonNull(button, "button");
        button.putClientProperty(FlatClientProperties.STYLE, selected ? sidebarSelectedStyle() : sidebarIdleStyle());
        button.putClientProperty(FlatClientProperties.BUTTON_TYPE, FlatClientProperties.BUTTON_TYPE_BORDERLESS);
        button.setFocusPainted(true);
        button.setOpaque(true);
    }

    public static String primaryStyle() {
        return ""
                + "background: #2563EB;"
                + "foreground: #FFFFFF;"
                + "focusedBackground: #2563EB;"
                + "focusedForeground: #FFFFFF;"
                + "hoverBackground: #1D4ED8;"
                + "hoverForeground: #FFFFFF;"
                + "pressedBackground: #1E40AF;"
                + "pressedForeground: #FFFFFF;"
                + "selectedBackground: #1D4ED8;"
                + "selectedForeground: #FFFFFF;"
                + "disabledBackground: #E2E8F0;"
                + "disabledText: #64748B;";
    }

    public static String secondaryStyle() {
        return ""
                + "background: #FFFFFF;"
                + "foreground: #14243D;"
                + "focusedBackground: #FFFFFF;"
                + "focusedForeground: #14243D;"
                + "hoverBackground: #F1F5F9;"
                + "hoverForeground: #14243D;"
                + "pressedBackground: #E2E8F0;"
                + "pressedForeground: #14243D;"
                + "selectedBackground: #F1F5F9;"
                + "selectedForeground: #14243D;"
                + "disabledBackground: #E2E8F0;"
                + "disabledText: #64748B;";
    }

    public static String sidebarIdleStyle() {
        return ""
                + "background: #14243D;"
                + "foreground: #CBD5E1;"
                + "focusedBackground: #14243D;"
                + "focusedForeground: #CBD5E1;"
                + "hoverBackground: #243B55;"
                + "hoverForeground: #FFFFFF;"
                + "pressedBackground: #243B55;"
                + "pressedForeground: #FFFFFF;"
                + "selectedBackground: #1E3A5F;"
                + "selectedForeground: #FFFFFF;"
                + "disabledBackground: #14243D;"
                + "disabledText: #64748B;";
    }

    public static String sidebarSelectedStyle() {
        return ""
                + "background: #1E3A5F;"
                + "foreground: #FFFFFF;"
                + "focusedBackground: #1E3A5F;"
                + "focusedForeground: #FFFFFF;"
                + "hoverBackground: #294B73;"
                + "hoverForeground: #FFFFFF;"
                + "pressedBackground: #294B73;"
                + "pressedForeground: #FFFFFF;"
                + "selectedBackground: #1E3A5F;"
                + "selectedForeground: #FFFFFF;"
                + "disabledBackground: #1E3A5F;"
                + "disabledText: #94A3B8;";
    }

    /**
     * True when a STYLE string includes keys that FlatLaf 3.8 rejects for SmartSlot's
     * EmptyBorder / LineBorder / borderless buttons.
     */
    public static boolean containsUnsupportedBorderOrFocusStyles(String style) {
        if (style == null || style.isBlank()) {
            return false;
        }
        String normalized = style.replace(" ", "").toLowerCase();
        return normalized.contains("bordercolor:")
                || normalized.contains("focusedbordercolor:")
                || normalized.contains("hoverbordercolor:")
                || normalized.contains("pressedbordercolor:")
                || normalized.contains("disabledbordercolor:")
                || normalized.contains("focuswidth:")
                || normalized.contains("innerfocuswidth:");
    }
}

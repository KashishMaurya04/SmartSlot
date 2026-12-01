package com.smartslot.ui.theme;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;
import java.util.Objects;

/**
 * Centralized SmartSlot UI colors and FlatLaf tuning.
 * <p>
 * All Swing components using these values should be created and updated on the EDT.
 */
public final class UiTheme {

  public static final Color PRIMARY_NAVY = color(0x14, 0x24, 0x3D);
  public static final Color PRIMARY_BLUE = color(0x25, 0x63, 0xEB);
  public static final Color HOVER_BLUE = color(0x1D, 0x4E, 0xD8);
  public static final Color WORKSPACE_BG = color(0xF1, 0xF5, 0xF9);
  public static final Color CARD_BG = color(0xFF, 0xFF, 0xFF);
  public static final Color TEXT_PRIMARY = color(0x0F, 0x17, 0x2A);
  public static final Color TEXT_SECONDARY = color(0x64, 0x74, 0x8B);
  public static final Color BORDER = color(0xE2, 0xE8, 0xF0);
  public static final Color SUCCESS = color(0x16, 0xA3, 0x4A);
  public static final Color WARNING = color(0xD9, 0x77, 0x06);
  public static final Color ERROR = color(0xDC, 0x26, 0x26);

  private static final String FONT_FAMILY = preferredFontFamily();

  private UiTheme() {}

  /**
   * Applies project-wide FlatLaf defaults. Call before constructing UI, typically on the EDT at startup.
   */
  public static void applyFlatLafDefaults() {
    UIManager.put("Button.arc", 8);
    UIManager.put("Component.arc", 8);
    UIManager.put("TextComponent.arc", 8);
    UIManager.put("ScrollBar.thumbArc", 999);
    UIManager.put("ScrollBar.trackArc", 999);
    UIManager.put("Button.default.background", PRIMARY_BLUE);
    UIManager.put("Button.default.foreground", Color.WHITE);
    UIManager.put("Component.focusColor", PRIMARY_BLUE);
    UIManager.put("Component.borderColor", BORDER);
    UIManager.put("Component.focusedBorderColor", PRIMARY_BLUE);
    UIManager.put("Panel.background", WORKSPACE_BG);
    UIManager.put("Label.foreground", TEXT_PRIMARY);
    UIManager.put("defaultFont", font(13, Font.PLAIN));
  }

  /**
   * Returns a UI font with the preferred family (Segoe UI, then Dialog fallback).
   */
  public static Font font(int size, int style) {
    return new Font(FONT_FAMILY, style, size);
  }

  private static String preferredFontFamily() {
    String[] candidates = {"Segoe UI", "Dialog"};
    for (String name : candidates) {
      if (new Font(name, Font.PLAIN, 12).getFamily().equalsIgnoreCase(name)) {
        return name;
      }
    }
    return Font.DIALOG;
  }

  private static Color color(int r, int g, int b) {
    return new Color(r, g, b);
  }

  /**
   * Parses {@code #RRGGBB} hex into a {@link Color}.
   */
  public static Color hex(String hex) {
    Objects.requireNonNull(hex, "hex");
    String normalized = hex.startsWith("#") ? hex.substring(1) : hex;
    if (normalized.length() != 6) {
      throw new IllegalArgumentException("Expected #RRGGBB");
    }
    int rgb = Integer.parseInt(normalized, 16);
    return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
  }
}
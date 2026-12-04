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
  public static final Color PRESSED_BLUE = color(0x1E, 0x40, 0xAF);
  public static final Color SIDEBAR_HOVER = color(0x24, 0x3B, 0x55);
  public static final Color SIDEBAR_SELECTED = color(0x1E, 0x3A, 0x5F);
  public static final Color SIDEBAR_SELECTED_HOVER = color(0x29, 0x4B, 0x73);
  public static final Color SIDEBAR_IDLE_FG = color(0xCB, 0xD5, 0xE1);
  public static final Color WORKSPACE_BG = color(0xF1, 0xF5, 0xF9);
  public static final Color CARD_BG = color(0xFF, 0xFF, 0xFF);
  public static final Color TEXT_PRIMARY = color(0x0F, 0x17, 0x2A);
  public static final Color TEXT_SECONDARY = color(0x64, 0x74, 0x8B);
  public static final Color BORDER = color(0xE2, 0xE8, 0xF0);
  public static final Color SUCCESS = color(0x16, 0xA3, 0x4A);
  public static final Color WARNING = color(0xD9, 0x77, 0x06);
  public static final Color ERROR = color(0xDC, 0x26, 0x26);

  /** Soft theory cell fill for timetable grids. */
  public static final Color CELL_THEORY = color(0xDB, 0xEA, 0xFE);
  /** Soft laboratory cell fill for timetable grids. */
  public static final Color CELL_LAB = color(0xD1, 0xFA, 0xE5);
  /** Soft lunch-break row fill for timetable grids. */
  public static final Color CELL_LUNCH = color(0xFE, 0xF3, 0xC7);
  /** Neutral empty timetable cell. */
  public static final Color CELL_EMPTY = color(0xF8, 0xFA, 0xFC);
  /** Subtle secondary button hover. */
  public static final Color BUTTON_SECONDARY_HOVER = color(0xF1, 0xF5, 0xF9);
  /** Disabled button fill. */
  public static final Color BUTTON_DISABLED_BG = color(0xE2, 0xE8, 0xF0);

  private static final String FONT_FAMILY = preferredFontFamily();

  private UiTheme() {}

  /**
   * Applies project-wide FlatLaf defaults. Call before constructing UI, typically on the EDT at startup.
   * <p>
   * FlatLaf Light maps {@code Button.default.focusedBackground} to a near-white wash of
   * {@code Component.focusColor}. Setting only default background/foreground to navy/white leaves
   * focused Yes/OK buttons as white text on a pale blue wash — corrected here centrally.
   */
  public static void applyFlatLafDefaults() {
    UIManager.put("Button.arc", 8);
    UIManager.put("Component.arc", 8);
    UIManager.put("TextComponent.arc", 8);
    UIManager.put("ScrollBar.thumbArc", 999);
    UIManager.put("ScrollBar.trackArc", 999);

    // Primary / default buttons (JOptionPane Yes/OK and RootPane default button)
    UIManager.put("Button.default.background", PRIMARY_BLUE);
    UIManager.put("Button.default.foreground", Color.WHITE);
    UIManager.put("Button.default.focusedBackground", PRIMARY_BLUE);
    UIManager.put("Button.default.hoverBackground", HOVER_BLUE);
    UIManager.put("Button.default.pressedBackground", PRESSED_BLUE);
    UIManager.put("Button.default.borderColor", PRIMARY_BLUE);
    UIManager.put("Button.default.focusedBorderColor", PRIMARY_BLUE);
    UIManager.put("Button.default.hoverBorderColor", HOVER_BLUE);
    UIManager.put("Button.default.focusColor", PRIMARY_BLUE);

    // Secondary / Cancel / No
    UIManager.put("Button.background", CARD_BG);
    UIManager.put("Button.foreground", PRIMARY_NAVY);
    UIManager.put("Button.focusedBackground", CARD_BG);
    UIManager.put("Button.hoverBackground", BUTTON_SECONDARY_HOVER);
    UIManager.put("Button.pressedBackground", BORDER);
    UIManager.put("Button.borderColor", BORDER);
    UIManager.put("Button.focusedBorderColor", PRIMARY_BLUE);
    UIManager.put("Button.hoverBorderColor", PRIMARY_BLUE);
    UIManager.put("Button.disabledText", TEXT_SECONDARY);
    UIManager.put("Button.disabledBackground", BUTTON_DISABLED_BG);
    UIManager.put("Button.disabledBorderColor", BORDER);

    UIManager.put("Component.focusColor", PRIMARY_BLUE);
    UIManager.put("Component.borderColor", BORDER);
    UIManager.put("Component.focusedBorderColor", PRIMARY_BLUE);
    UIManager.put("Panel.background", WORKSPACE_BG);
    UIManager.put("Label.foreground", TEXT_PRIMARY);
    UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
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
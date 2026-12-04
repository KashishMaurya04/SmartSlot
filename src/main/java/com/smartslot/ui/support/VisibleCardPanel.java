package com.smartslot.ui.support;

import javax.swing.JPanel;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.Objects;

/**
 * {@link CardLayout} host that reports preferred/minimum size from the
 * <em>currently visible</em> card only.
 * <p>
 * Standard {@link CardLayout} preferred size is the maximum of every card. In a
 * scrollable shell that inflates short modules (Rooms, Conflict Analysis) to the
 * height of the tallest module (Timetables), producing empty space and false scrollbars.
 */
public final class VisibleCardPanel extends JPanel {

    private final CardLayout cardLayout = new CardLayout();
    private String visibleName;

    public VisibleCardPanel() {
        super();
        setLayout(cardLayout);
        setOpaque(false);
    }

    public void addCard(Component card, String name) {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(name, "name");
        add(card, name);
        if (visibleName == null) {
            visibleName = name;
        }
    }

    public void showCard(String name) {
        Objects.requireNonNull(name, "name");
        visibleName = name;
        cardLayout.show(this, name);
        revalidate();
        repaint();
    }

    public String getVisibleCardName() {
        return visibleName;
    }

    @Override
    public Dimension getPreferredSize() {
        return sizeOfVisible(true);
    }

    @Override
    public Dimension getMinimumSize() {
        return sizeOfVisible(false);
    }

    private Dimension sizeOfVisible(boolean preferred) {
        Component visible = findVisible();
        Insets insets = getInsets();
        int padW = insets.left + insets.right;
        int padH = insets.top + insets.bottom;
        if (visible == null) {
            return new Dimension(padW, padH);
        }
        Dimension inner = preferred ? visible.getPreferredSize() : visible.getMinimumSize();
        if (inner == null) {
            return new Dimension(padW, padH);
        }
        return new Dimension(inner.width + padW, inner.height + padH);
    }

    private Component findVisible() {
        if (visibleName != null) {
            for (Component child : getComponents()) {
                if (visibleName.equals(child.getName()) || matchesConstraint(child, visibleName)) {
                    if (child.isVisible()) {
                        return child;
                    }
                }
            }
        }
        for (Component child : getComponents()) {
            if (child.isVisible()) {
                return child;
            }
        }
        return getComponentCount() > 0 ? getComponent(0) : null;
    }

    private boolean matchesConstraint(Component child, String name) {
        // CardLayout stores constraints separately; name property is set by addCard helpers when used.
        return name.equals(child.getName());
    }

    @Override
    protected void addImpl(Component comp, Object constraints, int index) {
        if (constraints instanceof String name) {
            comp.setName(name);
        }
        super.addImpl(comp, constraints, index);
    }
}

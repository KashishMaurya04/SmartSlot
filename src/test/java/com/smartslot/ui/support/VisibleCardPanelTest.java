package com.smartslot.ui.support;

import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisibleCardPanelTest {

    @Test
    void preferredSize_followsVisibleCardOnly() {
        VisibleCardPanel cards = new VisibleCardPanel();
        JPanel shortCard = new JPanel();
        shortCard.setPreferredSize(new Dimension(200, 80));
        JPanel tallCard = new JPanel();
        tallCard.setPreferredSize(new Dimension(200, 500));
        cards.addCard(shortCard, "short");
        cards.addCard(tallCard, "tall");

        cards.showCard("short");
        assertEquals(80, cards.getPreferredSize().height);

        cards.showCard("tall");
        assertEquals(500, cards.getPreferredSize().height);

        cards.showCard("short");
        assertTrue(cards.getPreferredSize().height < 120);
        assertEquals("short", cards.getVisibleCardName());
    }

    @Test
    void minimumSize_tracksVisibleCard() {
        VisibleCardPanel cards = new VisibleCardPanel();
        JLabel a = new JLabel("a");
        a.setPreferredSize(new Dimension(40, 20));
        a.setMinimumSize(new Dimension(40, 20));
        JLabel b = new JLabel("b");
        b.setPreferredSize(new Dimension(40, 60));
        b.setMinimumSize(new Dimension(40, 60));
        cards.addCard(a, "a");
        cards.addCard(b, "b");
        cards.showCard("a");
        assertEquals(20, cards.getMinimumSize().height);
        cards.showCard("b");
        assertEquals(60, cards.getMinimumSize().height);
    }
}

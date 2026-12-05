package com.tapro.ui;

import java.awt.*;
import javax.swing.*;

/**
 * Pembungkus halaman agar dapat digulir secara vertikal. Lebar halaman selalu mengikuti jendela
 * (tidak ada gulir mendatar); bila jendela lebih tinggi dari isi, isi diregangkan memenuhi jendela.
 */
public class HalamanGulir extends JScrollPane {

    public HalamanGulir(JComponent isi) {
        super(new Isi(isi), VERTICAL_SCROLLBAR_AS_NEEDED, HORIZONTAL_SCROLLBAR_NEVER);
        setBorder(BorderFactory.createEmptyBorder());
        getViewport().setBackground(Tema.LATAR);
        setBackground(Tema.LATAR);
        getVerticalScrollBar().setUnitIncrement(28);
    }

    private static final class Isi extends JPanel implements Scrollable {
        Isi(JComponent isi) {
            super(new BorderLayout());
            setBackground(Tema.LATAR);
            add(isi, BorderLayout.CENTER);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle area, int orientation, int arah) {
            return 28;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle area, int orientation, int arah) {
            return Math.max(80, area.height - 60);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport vp && vp.getHeight() > getPreferredSize().height;
        }
    }
}

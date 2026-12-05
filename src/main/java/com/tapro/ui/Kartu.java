package com.tapro.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Panel putih bersudut membulat dengan garis tipis, dasar semua "kartu" pada tampilan. */
public class Kartu extends JPanel {

    private Color latar = Color.WHITE;
    private Color garis = Tema.GARIS;
    private int radius = 16;

    public Kartu() {
        this(new BorderLayout());
    }

    public Kartu(LayoutManager layout) {
        super(layout);
        setOpaque(false);
    }

    public Kartu warna(Color c) {
        latar = c;
        repaint();
        return this;
    }

    public Kartu garis(Color c) {
        garis = c;
        repaint();
        return this;
    }

    public Kartu radius(int r) {
        radius = r;
        repaint();
        return this;
    }

    public Kartu isi(int atas, int kiri, int bawah, int kanan) {
        setBorder(BorderFactory.createEmptyBorder(atas, kiri, bawah, kanan));
        return this;
    }

    public Kartu isi(int semua) {
        return isi(semua, semua, semua, semua);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(latar);
        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius * 2, radius * 2));
        if (garis != null) {
            g2.setColor(garis);
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, radius * 2, radius * 2));
        }
        g2.dispose();
        super.paintComponent(g);
    }
}

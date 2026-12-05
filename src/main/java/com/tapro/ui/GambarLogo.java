package com.tapro.ui;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;

/** Menampilkan gambar (logo) dengan lebar tetap dan kualitas skala tinggi, tajam di layar HiDPI. */
public class GambarLogo extends JComponent {

    private final BufferedImage gambar;
    private final int lebar;
    private final int tinggi;

    public GambarLogo(String jalur, int lebar) {
        this.gambar = Tema.gambar(jalur);
        this.lebar = lebar;
        this.tinggi = gambar == null ? 0 : (int) Math.round(lebar * (double) gambar.getHeight() / gambar.getWidth());
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(lebar, tinggi);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (gambar == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(gambar, 0, 0, lebar, tinggi, null);
        g2.dispose();
    }
}

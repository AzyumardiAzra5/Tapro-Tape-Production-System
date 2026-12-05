package com.tapro.ui;

import com.formdev.flatlaf.util.UIScale;
import java.awt.*;
import java.awt.geom.*;
import javax.swing.Icon;

/**
 * Ikon vektor yang digambar dengan Java2D (garis tipis berujung bulat, kotak 24x24),
 * sehingga tajam di semua ukuran layar dan tidak memerlukan pustaka tambahan.
 */
public enum Ikon {
    DASHBOARD, USER, USERS, LOCK, EYE, PRODUK, PEMASOK, BAHAN, PENJUALAN, PEMBELIAN, PRODUKSI,
    RUSAK, STOK_BAHAN, STOK_PRODUK, GRAFIK, LAPORAN, PANDUAN, INFO, LOGOUT, SEARCH, JAM, PERINGATAN;

    /** Membuat ikon berukuran {@code ukuran} px berwarna {@code warna}. */
    public Icon ikon(int ukuran, Color warna) {
        return new Icon() {
            @Override
            public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                double skala = getIconWidth() / 24.0;
                g2.scale(skala, skala);
                g2.setColor(warna);
                g2.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                gambar(g2);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return UIScale.scale(ukuran);
            }

            @Override
            public int getIconHeight() {
                return UIScale.scale(ukuran);
            }
        };
    }

    private static Path2D garis(double... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) {
            path.lineTo(p[i], p[i + 1]);
        }
        return path;
    }

    private static void kotak(Graphics2D g, double x, double y, double w, double h, double r) {
        g.draw(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
    }

    private static void lingkar(Graphics2D g, double cx, double cy, double r) {
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    private static void titik(Graphics2D g, double cx, double cy) {
        g.fill(new Ellipse2D.Double(cx - 1.2, cy - 1.2, 2.4, 2.4));
    }

    private void gambar(Graphics2D g) {
        switch (this) {
            case DASHBOARD -> {
                kotak(g, 3.5, 3.5, 7, 9, 1.5);
                kotak(g, 13.5, 3.5, 7, 5, 1.5);
                kotak(g, 13.5, 12.5, 7, 8, 1.5);
                kotak(g, 3.5, 16.5, 7, 4, 1.5);
            }
            case USER -> {
                lingkar(g, 12, 8, 4);
                Path2D p = new Path2D.Double();
                p.moveTo(4.5, 21);
                p.curveTo(4.5, 16.5, 8, 14.5, 12, 14.5);
                p.curveTo(16, 14.5, 19.5, 16.5, 19.5, 21);
                g.draw(p);
            }
            case USERS -> {
                lingkar(g, 9, 8, 3.6);
                Path2D p = new Path2D.Double();
                p.moveTo(2.5, 20.5);
                p.curveTo(2.5, 16.5, 5.5, 14.5, 9, 14.5);
                p.curveTo(12.5, 14.5, 15.5, 16.5, 15.5, 20.5);
                g.draw(p);
                Path2D q = new Path2D.Double();
                q.moveTo(15.5, 4.6);
                q.curveTo(18.5, 4.6, 19.5, 7.6, 17.6, 9.6);
                g.draw(q);
                Path2D r = new Path2D.Double();
                r.moveTo(17.5, 14.8);
                r.curveTo(20, 15.6, 21.5, 17.4, 21.5, 20.5);
                g.draw(r);
            }
            case LOCK -> {
                kotak(g, 4.5, 10.5, 15, 10.5, 2.5);
                Path2D p = new Path2D.Double();
                p.moveTo(7.8, 10.5);
                p.lineTo(7.8, 7.5);
                p.curveTo(7.8, 2.5, 16.2, 2.5, 16.2, 7.5);
                p.lineTo(16.2, 10.5);
                g.draw(p);
            }
            case EYE -> {
                Path2D p = new Path2D.Double();
                p.moveTo(2, 12);
                p.curveTo(5, 6.5, 8.5, 5, 12, 5);
                p.curveTo(15.5, 5, 19, 6.5, 22, 12);
                p.curveTo(19, 17.5, 15.5, 19, 12, 19);
                p.curveTo(8.5, 19, 5, 17.5, 2, 12);
                p.closePath();
                g.draw(p);
                lingkar(g, 12, 12, 3);
            }
            case PRODUK -> {
                g.draw(garis(12, 2.5, 20.5, 7, 20.5, 17, 12, 21.5, 3.5, 17, 3.5, 7, 12, 2.5));
                g.draw(garis(3.5, 7, 12, 11.5, 20.5, 7));
                g.draw(garis(12, 11.5, 12, 21.5));
            }
            case PEMASOK -> {
                kotak(g, 2, 5.5, 12.5, 11, 1.5);
                g.draw(garis(14.5, 9, 18.2, 9, 21.8, 12.6, 21.8, 16.5, 14.5, 16.5));
                lingkar(g, 7, 18, 2);
                lingkar(g, 17.5, 18, 2);
            }
            case BAHAN -> {
                g.draw(garis(12, 22, 12, 7));
                AffineTransform asli = g.getTransform();
                double[][] daun = {{12, 12.5, -42}, {12, 12.5, 42}, {12, 17.5, -42}, {12, 17.5, 42}, {12, 7.8, -42}, {12, 7.8, 42}};
                for (double[] d : daun) {
                    g.setTransform(asli);
                    g.translate(d[0], d[1]);
                    g.rotate(Math.toRadians(d[2]));
                    g.draw(new Ellipse2D.Double(-1.7 + (d[2] < 0 ? -2.2 : 2.2) * 0, -4.6, 3.4, 4.6));
                }
                g.setTransform(asli);
                g.draw(garis(12, 4.2, 12, 2.4));
            }
            case PENJUALAN -> {
                Path2D p = new Path2D.Double();
                p.moveTo(2.5, 3.5);
                p.lineTo(5, 3.5);
                p.lineTo(7.4, 15.2);
                p.quadTo(7.6, 16.2, 8.6, 16.2);
                p.lineTo(17.6, 16.2);
                p.quadTo(18.6, 16.2, 18.9, 15.2);
                p.lineTo(20.6, 8);
                p.lineTo(5.8, 8);
                g.draw(p);
                lingkar(g, 9.5, 20, 1.4);
                lingkar(g, 17, 20, 1.4);
            }
            case PEMBELIAN -> {
                g.draw(garis(5.2, 8, 18.8, 8, 20, 21, 4, 21, 5.2, 8));
                Path2D p = new Path2D.Double();
                p.moveTo(8.8, 8);
                p.lineTo(8.8, 6.5);
                p.curveTo(8.8, 1.8, 15.2, 1.8, 15.2, 6.5);
                p.lineTo(15.2, 8);
                g.draw(p);
            }
            case PRODUKSI -> {
                g.draw(garis(3, 21, 3, 11, 9, 7.5, 9, 11, 15, 7.5, 15, 11, 21, 11, 21, 21, 3, 21));
                g.draw(garis(16.5, 9.5, 16.5, 3.5, 19.5, 3.5, 19.5, 11));
                g.draw(garis(7.5, 16, 7.5, 16.01));
                g.draw(garis(12, 16, 12, 16.01));
                g.draw(garis(16.5, 16, 16.5, 16.01));
            }
            case RUSAK, PERINGATAN -> {
                g.draw(garis(12, 3.2, 21.8, 20, 2.2, 20, 12, 3.2));
                g.draw(garis(12, 9.5, 12, 14));
                titik(g, 12, 17);
            }
            case STOK_BAHAN -> {
                g.draw(garis(12, 3, 21, 8, 12, 13, 3, 8, 12, 3));
                g.draw(garis(3, 12.2, 12, 17.2, 21, 12.2));
                g.draw(garis(3, 16.4, 12, 21.4, 21, 16.4));
            }
            case STOK_PRODUK -> {
                kotak(g, 3, 3.5, 18, 5, 1.5);
                g.draw(garis(4.5, 8.5, 4.5, 19, 19.5, 19, 19.5, 8.5));
                g.draw(garis(10, 12.5, 14, 12.5));
            }
            case GRAFIK -> {
                g.draw(garis(5.5, 20, 5.5, 12));
                g.draw(garis(12, 20, 12, 4.5));
                g.draw(garis(18.5, 20, 18.5, 9));
            }
            case LAPORAN -> {
                Path2D p = new Path2D.Double();
                p.moveTo(6, 2.5);
                p.lineTo(14, 2.5);
                p.lineTo(19.5, 8);
                p.lineTo(19.5, 20);
                p.quadTo(19.5, 21.5, 18, 21.5);
                p.lineTo(6, 21.5);
                p.quadTo(4.5, 21.5, 4.5, 20);
                p.lineTo(4.5, 4);
                p.quadTo(4.5, 2.5, 6, 2.5);
                g.draw(p);
                g.draw(garis(14, 2.5, 14, 8, 19.5, 8));
                g.draw(garis(8, 13, 16, 13));
                g.draw(garis(8, 17, 13, 17));
            }
            case PANDUAN -> {
                kotak(g, 4.5, 2.8, 15, 18.4, 2.2);
                g.draw(garis(8.6, 2.8, 8.6, 21.2));
                g.draw(garis(12, 8, 16, 8));
                g.draw(garis(12, 11.5, 15, 11.5));
            }
            case INFO -> {
                lingkar(g, 12, 12, 9.5);
                g.draw(garis(12, 11, 12, 16.5));
                titik(g, 12, 7.8);
            }
            case LOGOUT -> {
                Path2D p = new Path2D.Double();
                p.moveTo(9, 21);
                p.lineTo(5.5, 21);
                p.quadTo(3.5, 21, 3.5, 19);
                p.lineTo(3.5, 5);
                p.quadTo(3.5, 3, 5.5, 3);
                p.lineTo(9, 3);
                g.draw(p);
                g.draw(garis(16, 7.5, 20.5, 12, 16, 16.5));
                g.draw(garis(20.5, 12, 9, 12));
            }
            case SEARCH -> {
                lingkar(g, 10.8, 10.8, 7);
                g.draw(garis(16, 16, 21, 21));
            }
            case JAM -> {
                lingkar(g, 12, 12, 9.5);
                g.draw(garis(12, 7, 12, 12, 15.5, 14));
            }
        }
    }
}

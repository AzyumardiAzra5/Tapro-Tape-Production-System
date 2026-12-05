package com.tapro.ui;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Renderer sel tabel yang menampilkan status sebagai lencana berwarna
 * (selesai, dipesan, batal, aktif, dan sebagainya). Latar baris (belang dan pilihan)
 * tetap digambar oleh renderer bawaan sehingga serasi dengan tabel.
 */
public class LencanaStatus extends DefaultTableCellRenderer {

    private String teks = "";
    private Color latarLencana = Tema.GARIS;
    private Color warnaTeks = Tema.TEKS_REDUP;

    public LencanaStatus() {
        setFont(Tema.semi(12f));
    }

    @Override
    public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean dipilih,
                                                   boolean fokus, int baris, int kolom) {
        super.getTableCellRendererComponent(tabel, "", dipilih, false, baris, kolom);
        teks = nilai == null ? "" : nilai.toString();
        switch (teks.toLowerCase()) {
            case "selesai", "aktif", "owner", "aman", "tersedia" -> warna(0xDCFCE7, 0x166534);
            case "dipesan", "petugas", "menipis", "admin" -> warna(0xFEF3C7, 0x92400E);
            case "batal", "nonaktif", "habis" -> warna(0xFEE2E2, 0x991B1B);
            default -> warna(0xEEF0F4, 0x4B5563);
        }
        setFont(Tema.semi(12f));
        return this;
    }

    private void warna(int bg, int fg) {
        latarLencana = new Color(bg);
        warnaTeks = new Color(fg);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);                 // latar baris
        if (teks.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(teks) + 22;
        int h = 24;
        int x = (getWidth() - w) / 2;
        int y = (getHeight() - h) / 2;
        g2.setColor(latarLencana);
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
        g2.setColor(warnaTeks);
        g2.drawString(teks, x + 11, y + (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}

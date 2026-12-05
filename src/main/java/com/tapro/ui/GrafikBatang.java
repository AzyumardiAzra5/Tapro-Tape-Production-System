package com.tapro.ui;

import com.tapro.util.Format;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;

/** Grafik batang omzet harian bergaya TAPRO (aksen emas). Arahkan kursor ke batang untuk melihat nilainya. */
public class GrafikBatang extends JPanel {

    private static final DateTimeFormatter HARI = DateTimeFormatter.ofPattern("dd/MM");
    private final List<LocalDate> tanggal = new ArrayList<>();
    private final List<BigDecimal> nilai = new ArrayList<>();
    private int sorot = -1;

    public GrafikBatang() {
        setOpaque(false);
        setPreferredSize(new Dimension(400, 190));
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int i = indeksDi(e.getX());
                if (i != sorot) {
                    sorot = i;
                    setToolTipText(i < 0 ? null : Format.tanggal(tanggal.get(i)) + " : " + Format.rupiah(nilai.get(i)));
                    repaint();
                }
            }
        });
    }

    public void setData(Map<LocalDate, BigDecimal> data) {
        tanggal.clear();
        nilai.clear();
        data.forEach((t, v) -> {
            tanggal.add(t);
            nilai.add(v);
        });
        repaint();
    }

    private Rectangle area() {
        return new Rectangle(82, 10, Math.max(10, getWidth() - 82 - 12), Math.max(10, getHeight() - 10 - 26));
    }

    private int indeksDi(int x) {
        Rectangle a = area();
        if (tanggal.isEmpty() || x < a.x || x > a.x + a.width) {
            return -1;
        }
        return Math.min(tanggal.size() - 1, (x - a.x) * tanggal.size() / a.width);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Rectangle a = area();
        BigDecimal maks = nilai.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        if (maks.signum() == 0) {
            maks = BigDecimal.valueOf(100000);
        }
        // pembulatan sumbu agar angka rapi: 1, 2, 5 x 10^n
        double m = maks.doubleValue();
        double pangkat = Math.pow(10, Math.floor(Math.log10(m)));
        double mantis = m / pangkat;
        double skala = (mantis <= 1 ? 1 : mantis <= 2 ? 2 : mantis <= 5 ? 5 : 10) * pangkat;
        g.setFont(Tema.reguler(11f));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            int y = a.y + a.height - (int) (a.height * i / 4.0);
            g.setColor(new Color(0xE3E4EA));
            g.drawLine(a.x, y, a.x + a.width, y);
            g.setColor(Tema.TEKS_REDUP);
            String label = i == 0 ? "0" : Format.rupiah(BigDecimal.valueOf(skala * i / 4.0).setScale(0, java.math.RoundingMode.HALF_UP));
            g.drawString(label, a.x - 8 - fm.stringWidth(label), y + fm.getAscent() / 2 - 1);
        }
        int n = Math.max(1, tanggal.size());
        double lebar = a.width / (double) n;
        for (int i = 0; i < tanggal.size(); i++) {
            int tinggi = (int) Math.round(a.height * nilai.get(i).doubleValue() / skala);
            int bw = (int) Math.max(3, lebar * 0.62);
            int x = a.x + (int) (i * lebar + (lebar - bw) / 2);
            g.setColor(i == sorot ? Tema.AKSEN.darker() : Tema.AKSEN);
            if (tinggi > 0) {
                g.fillRoundRect(x, a.y + a.height - tinggi, bw, tinggi, 4, 4);
            }
            if (i % Math.max(1, n / 6) == 0 || i == n - 1) {
                g.setColor(Tema.TEKS_REDUP);
                String t = tanggal.get(i).format(HARI);
                g.drawString(t, x + bw / 2 - fm.stringWidth(t) / 2, a.y + a.height + 16);
            }
        }
        g.dispose();
    }
}

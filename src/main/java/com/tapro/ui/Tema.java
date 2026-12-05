package com.tapro.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Pusat tampilan TAPRO: palet warna (gelap, putih, aksen coklat muda), font Inter,
 * pengaturan FlatLaf global, dan gaya tombol. Seluruh form memakai kelas ini
 * sehingga tampilan dapat diubah dari satu tempat.
 */
public final class Tema {

    // ---- palet ----
    public static final Color GELAP = new Color(0x16171D);
    public static final Color GELAP_2 = new Color(0x23252F);
    public static final Color GARIS_GELAP = new Color(0x2B2D38);
    public static final Color LATAR = new Color(0xF2F3F7);
    public static final Color KARTU = Color.WHITE;
    public static final Color TEKS = new Color(0x16171D);
    public static final Color TEKS_REDUP = new Color(0x6B7280);
    public static final Color TEKS_GELAP_REDUP = new Color(0x9CA3AF);
    public static final Color TEKS_SIDEBAR = new Color(0xD1D5DB);
    public static final Color GARIS = new Color(0xE3E5EB);
    public static final Color GARIS_INPUT = new Color(0xD5D8DF);
    public static final Color AKSEN = new Color(0xD8A25E);          // coklat muda
    public static final Color AKSEN_HOVER = new Color(0xE2B272);
    public static final Color AKSEN_TEKAN = new Color(0xC48D49);
    public static final Color AKSEN_TINT = new Color(0xF7EBD9);
    public static final Color TEKS_DI_AKSEN = new Color(0x1E1409);
    public static final Color BAHAYA = new Color(0xDC2626);
    public static final Color SUKSES = new Color(0x16A34A);
    public static final Color PERINGATAN = new Color(0xB7791F);

    private static Font fReguler;
    private static Font fMedium;
    private static Font fSemi;
    private static Font fTebal;

    private Tema() {
    }

    // ---- font ----
    private static Font muatFont(String berkas, int gaya) {
        try (InputStream in = Tema.class.getResourceAsStream("/fonts/" + berkas)) {
            if (in != null) {
                Font f = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);
                return f;
            }
        } catch (IOException | FontFormatException e) {
            // jatuh ke font bawaan bila berkas font tidak dapat dibaca
        }
        return new Font(Font.SANS_SERIF, gaya, 14);
    }

    private static synchronized void siapkanFont() {
        if (fReguler == null) {
            fReguler = muatFont("Inter-Regular.ttf", Font.PLAIN);
            fMedium = muatFont("Inter-Medium.ttf", Font.PLAIN);
            fSemi = muatFont("Inter-SemiBold.ttf", Font.BOLD);
            fTebal = muatFont("Inter-Bold.ttf", Font.BOLD);
        }
    }

    public static Font reguler(float ukuran) {
        siapkanFont();
        return fReguler.deriveFont(Font.PLAIN, ukuran);
    }

    public static Font medium(float ukuran) {
        siapkanFont();
        return fMedium.deriveFont(Font.PLAIN, ukuran);
    }

    public static Font semi(float ukuran) {
        siapkanFont();
        return fSemi.deriveFont(Font.PLAIN, ukuran);
    }

    public static Font tebal(float ukuran) {
        siapkanFont();
        return fTebal.deriveFont(Font.PLAIN, ukuran);
    }

    // ---- gambar ----
    public static BufferedImage gambar(String jalur) {
        try (InputStream in = Tema.class.getResourceAsStream(jalur)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    // ---- pengaturan global ----
    /** Dipanggil sekali di App.main sebelum jendela apa pun dibuat. */
    public static void terapkan() {
        siapkanFont();
        FlatLaf.setGlobalExtraDefaults(Map.of(
                "@accentColor", "#D8A25E",
                "@selectionBackground", "#F0DCBE",
                "@selectionForeground", "#16171D"));
        UIManager.put("defaultFont", new FontUIResource(reguler(14f)));
        FlatLightLaf.setup();

        // bentuk dan ukuran komponen
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("CheckBox.arc", 6);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.borderColor", GARIS_INPUT);
        UIManager.put("Component.focusedBorderColor", AKSEN);
        UIManager.put("Component.focusColor", AKSEN);
        UIManager.put("TextField.margin", new Insets(6, 8, 6, 8));
        UIManager.put("PasswordField.margin", new Insets(6, 8, 6, 8));
        UIManager.put("PasswordField.showRevealButton", true);
        UIManager.put("ComboBox.padding", new Insets(6, 8, 6, 8));
        UIManager.put("Button.margin", new Insets(7, 18, 7, 18));
        UIManager.put("Button.font", new FontUIResource(semi(13.5f)));
        UIManager.put("Label.foreground", TEKS);
        UIManager.put("TextField.disabledBackground", new Color(0xF1F2F6));

        // tombol bawaan (default button) memakai aksen coklat muda
        UIManager.put("Button.default.background", AKSEN);
        UIManager.put("Button.default.foreground", TEKS_DI_AKSEN);
        UIManager.put("Button.default.hoverBackground", AKSEN_HOVER);
        UIManager.put("Button.default.pressedBackground", AKSEN_TEKAN);
        UIManager.put("Button.default.borderColor", AKSEN);
        UIManager.put("Button.default.focusedBorderColor", AKSEN);
        UIManager.put("CheckBox.icon.checkmarkColor", TEKS_DI_AKSEN);

        // tabel
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 0));
        UIManager.put("Table.gridColor", new Color(0xECEEF3));
        UIManager.put("Table.selectionBackground", AKSEN_TINT);
        UIManager.put("Table.selectionForeground", TEKS);
        UIManager.put("Table.selectionInactiveBackground", AKSEN_TINT);
        UIManager.put("Table.selectionInactiveForeground", TEKS);
        UIManager.put("Table.alternateRowColor", new Color(0xFAFAFC));
        UIManager.put("Table.cellMargins", new Insets(2, 12, 2, 12));
        UIManager.put("TableHeader.background", new Color(0xF6F7FA));
        UIManager.put("TableHeader.foreground", new Color(0x4B5563));
        UIManager.put("TableHeader.font", new FontUIResource(semi(12.5f)));
        UIManager.put("TableHeader.height", 40);
        UIManager.put("TableHeader.bottomSeparatorColor", GARIS);
        UIManager.put("TableHeader.separatorColor", new Color(0xF6F7FA));
        UIManager.put("TableHeader.cellMargins", new Insets(2, 12, 2, 12));
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());

        // scrollbar tipis
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.thumb", new Color(0xC9CCD6));
        UIManager.put("ScrollBar.hoverThumbColor", new Color(0xADB1BE));
        UIManager.put("ScrollBar.pressedThumbColor", new Color(0x9499A8));
        UIManager.put("ScrollBar.track", new Color(0, 0, 0, 0));

        // tab
        UIManager.put("TabbedPane.tabType", "underlined");
        UIManager.put("TabbedPane.underlineColor", AKSEN);
        UIManager.put("TabbedPane.inactiveUnderlineColor", AKSEN);
        UIManager.put("TabbedPane.selectedForeground", TEKS);
        UIManager.put("TabbedPane.hoverColor", new Color(0xF1F2F6));
        UIManager.put("TabbedPane.tabHeight", 42);
        UIManager.put("TabbedPane.tabInsets", new Insets(4, 18, 4, 18));
        UIManager.put("TabbedPane.font", new FontUIResource(semi(13.5f)));
        UIManager.put("TabbedPane.tabAreaInsets", new Insets(0, 20, 0, 20));
        UIManager.put("TabbedPane.background", LATAR);
        UIManager.put("TabbedPane.contentAreaColor", LATAR);

        UIManager.put("SplitPane.dividerSize", 10);
        UIManager.put("SplitPaneDivider.gripColor", GARIS);
        UIManager.put("OptionPane.buttonMinimumWidth", 90);
    }

    // ---- gaya tombol ----
    private static void umum(JButton b, String gaya) {
        b.putClientProperty(FlatClientProperties.STYLE, gaya);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFocusable(true);
    }

    /** Tombol utama: latar coklat muda, teks gelap. */
    public static JButton utama(JButton b) {
        umum(b, "background:#D8A25E; foreground:#1E1409; hoverBackground:#E2B272; pressedBackground:#C48D49;"
                + "default.background:#D8A25E; default.foreground:#1E1409; default.hoverBackground:#E2B272;"
                + "default.pressedBackground:#C48D49; default.borderColor:#D8A25E; default.focusedBorderColor:#D8A25E;"
                + "borderWidth:0; focusWidth:0; arc:12; disabledBackground:#EDE3D4; disabledText:#A89B88;"
                + "margin:8,18,8,18");
        return b;
    }

    /** Tombol sekunder: latar putih, garis tipis. */
    public static JButton sekunder(JButton b) {
        umum(b, "background:#FFFFFF; foreground:#16171D; borderColor:#D5D8DF; hoverBorderColor:#D8A25E;"
                + "hoverBackground:#FBF7F0; pressedBackground:#F3E8D6; borderWidth:1; focusWidth:0; arc:12;"
                + "disabledBackground:#F6F7FA; disabledBorderColor:#E3E5EB; disabledText:#A5A9B4;"
                + "margin:8,18,8,18");
        return b;
    }

    /** Tombol bahaya (hapus, batalkan): teks merah, garis merah muda. */
    public static JButton bahaya(JButton b) {
        umum(b, "background:#FFFFFF; foreground:#DC2626; borderColor:#F3C4C4; hoverBorderColor:#DC2626;"
                + "hoverBackground:#FEF2F2; pressedBackground:#FDE2E2; borderWidth:1; focusWidth:0; arc:12;"
                + "disabledBackground:#F6F7FA; disabledBorderColor:#E3E5EB; disabledText:#A5A9B4;"
                + "margin:8,18,8,18");
        return b;
    }

    // ---- gaya label ----
    /** Label isian: abu-abu tua, ukuran sedang. */
    public static JLabel labelIsian(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(medium(13f));
        l.setForeground(new Color(0x374151));
        return l;
    }

    public static JLabel judulKartu(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(tebal(16f));
        l.setForeground(TEKS);
        return l;
    }

    public static JLabel keterangan(String teks) {
        JLabel l = new JLabel(teks);
        l.setFont(reguler(13f));
        l.setForeground(TEKS_REDUP);
        return l;
    }

    /** Mengatur tinggi tampilan tabel agar pas memuat {@code baris} baris (tanpa gulir di dalam tabel). */
    public static void tinggiTabel(JScrollPane sp, JTable tabel, int baris) {
        int tinggi = tabel.getRowHeight() * baris + tabel.getTableHeader().getPreferredSize().height + 4;
        sp.setPreferredSize(new Dimension(100, tinggi));
        sp.setMinimumSize(new Dimension(100, tinggi));
    }

    /** Memberi garis tipis dan sudut membulat pada JScrollPane berisi tabel. */
    public static void gayaTabel(JScrollPane sp) {
        sp.setBorder(BorderFactory.createLineBorder(GARIS, 1));
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        if (sp.getViewport().getView() instanceof JTable tabel) {      // seluruh teks sel rata tengah (keterbacaan)
            DefaultTableCellRenderer tengah = new DefaultTableCellRenderer();
            tengah.setHorizontalAlignment(SwingConstants.CENTER);
            tabel.setDefaultRenderer(Object.class, tengah);
            tabel.setDefaultRenderer(Number.class, tengah);
        }
    }
}

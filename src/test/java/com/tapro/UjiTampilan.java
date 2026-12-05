package com.tapro;

import com.tapro.model.Pengguna;
import com.tapro.dao.PenggunaDao;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import com.tapro.util.Session;
import com.tapro.view.*;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JScrollPane;

/**
 * Uji tampilan tanpa layar (headless): membuat setiap halaman untuk tiap peran, memuat datanya,
 * dan menyimpan tangkapan PNG ke folder yang diberikan (argumen 1). Gagal bila ada halaman yang melempar galat.
 */
public class UjiTampilan {

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        File folder = new File(args.length > 0 ? args[0] : "tangkapan");
        folder.mkdirs();
        Tema.terapkan();
        Map<String, Map<String, Supplier<JComponent>>> peran = new LinkedHashMap<>();
        Map<String, Supplier<JComponent>> owner = new LinkedHashMap<>();
        owner.put("Dashboard", PanelDashboard::new);
        owner.put("Penjualan", FrmPenjualan::new);
        owner.put("Pembelian", FrmPembelian::new);
        owner.put("Produksi", FrmProduksi::new);
        owner.put("Rusak", FrmProdukRusak::new);
        owner.put("Stok", FrmStok::new);
        owner.put("Laporan", PanelLaporan::new);
        Map<String, Supplier<JComponent>> admin = new LinkedHashMap<>();
        admin.put("Dashboard", PanelDashboard::new);
        admin.put("Pengguna", FrmPengguna::new);
        admin.put("Sistem", FrmSistem::new);
        admin.put("Pemasok", FrmPemasok::new);
        admin.put("Bahan", FrmBahanBaku::new);
        admin.put("Produk", FrmProduk::new);
        admin.put("Laporan", PanelLaporan::new);
        Map<String, Supplier<JComponent>> petugas = new LinkedHashMap<>();
        petugas.put("Dashboard", PanelDashboard::new);
        petugas.put("Penjualan", FrmPenjualan::new);
        petugas.put("Pembelian", FrmPembelian::new);
        petugas.put("Produksi", FrmProduksi::new);
        petugas.put("Rusak", FrmProdukRusak::new);
        petugas.put("Stok", FrmStok::new);
        petugas.put("Laporan", PanelLaporan::new);
        peran.put("owner", owner);
        peran.put("admin", admin);
        peran.put("petugas", petugas);

        int galat = 0;
        int ok = 0;
        for (var e : peran.entrySet()) {
            Pengguna p = new PenggunaDao().cariByUsername(e.getKey());
            Session.masuk(p);
            for (var h : e.getValue().entrySet()) {
                try {
                    JComponent c = h.getValue().get();
                    if (c instanceof Segarkan s) {
                        s.segarkan();
                    }
                    JScrollPane sp = new com.tapro.ui.HalamanGulir(c);
                    sp.setPreferredSize(new Dimension(1050, 900));
                    sp.setSize(1050, 900);
                    sp.doLayout();
                    layout(sp);
                    BufferedImage img = new BufferedImage(1050, 900, BufferedImage.TYPE_INT_RGB);
                    java.awt.Graphics2D g = img.createGraphics();
                    sp.paint(g);
                    g.dispose();
                    ImageIO.write(img, "png", new File(folder, e.getKey() + "-" + h.getKey() + ".png"));
                    ok++;
                } catch (Throwable t) {
                    galat++;
                    System.out.println("[GAGAL] " + e.getKey() + "/" + h.getKey() + " : " + t);
                    t.printStackTrace(System.out);
                }
            }
        }
        System.out.println("Halaman dimuat: " + ok + ", galat: " + galat);
        System.exit(galat == 0 ? 0 : 1);
    }

    private static void layout(java.awt.Container c) {
        c.doLayout();
        for (java.awt.Component k : c.getComponents()) {
            if (k instanceof java.awt.Container cc) {
                layout(cc);
            }
        }
    }
}

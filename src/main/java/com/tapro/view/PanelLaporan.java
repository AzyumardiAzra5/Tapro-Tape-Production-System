package com.tapro.view;

import com.tapro.ui.Segarkan;
import java.awt.BorderLayout;
import javax.swing.JPanel;

/**
 * Halaman menu "Laporan" untuk semua peran. Isinya {@link PanelCetakLaporan}: delapan laporan JasperReports yang
 * ditampilkan sesuai izin peran yang masuk.
 */
public class PanelLaporan extends JPanel implements Segarkan {

    private final PanelCetakLaporan isi = new PanelCetakLaporan();

    public PanelLaporan() {
        super(new BorderLayout());
        setName("halamanLaporanMenu");
        add(isi, BorderLayout.CENTER);
    }

    @Override
    public void segarkan() {
        isi.segarkan();
    }
}

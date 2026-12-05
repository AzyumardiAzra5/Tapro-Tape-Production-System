package com.tapro.report;

import com.tapro.dao.DaoException;
import com.tapro.model.DataLaporan;
import java.awt.Component;
import java.awt.Dimension;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import net.sf.jasperreports.swing.JRViewer;

/**
 * Lapisan laporan JasperReports. Templat (.jrxml) dimuat dari classpath (/laporan), dikompilasi saat pertama dipakai
 * (sehingga tidak ada berkas .jasper yang bisa tidak cocok dengan versi pustaka), diisi dengan data dari DAO,
 * lalu ditampilkan di jendela pratinjau (cetak / simpan PDF dari JRViewer) atau diekspor langsung ke PDF.
 * Kelas ini tidak menjalankan SQL.
 */
public final class LaporanJasper {

    private static final Map<String, JasperReport> CACHE = new ConcurrentHashMap<>();

    private LaporanJasper() {
    }

    private static JasperReport muat(String templat) throws JRException {
        JasperReport r = CACHE.get(templat);
        if (r == null) {
            try (InputStream in = LaporanJasper.class.getResourceAsStream("/laporan/" + templat + ".jrxml")) {
                if (in == null) {
                    throw new JRException("Templat laporan tidak ditemukan: " + templat);
                }
                r = JasperCompileManager.compileReport(in);
                CACHE.put(templat, r);
            } catch (java.io.IOException e) {
                throw new JRException(e);
            }
        }
        return r;
    }

    /** Mengisi templat dengan data. */
    public static JasperPrint isi(DataLaporan d) {
        try {
            Map<String, Object> param = new HashMap<>(d.parameter());
            param.put(JRParameter.REPORT_LOCALE, new Locale("id", "ID"));
            return JasperFillManager.fillReport(muat(d.templat()), param, new JRMapCollectionDataSource(d.baris()));
        } catch (JRException e) {
            throw new DaoException("Gagal membuat laporan: " + e.getMessage(), e);
        }
    }

    /** Mengekspor laporan ke berkas PDF. */
    public static void eksporPdf(DataLaporan d, File tujuan) {
        try {
            JasperExportManager.exportReportToPdfFile(isi(d), tujuan.getAbsolutePath());
        } catch (JRException e) {
            throw new DaoException("Gagal mengekspor PDF: " + e.getMessage(), e);
        }
    }

    /** Mengekspor laporan ke berkas Excel (.xlsx). */
    public static void eksporXlsx(DataLaporan d, File tujuan) {
        try {
            JRXlsxExporter exporter = new JRXlsxExporter();
            exporter.setExporterInput(new SimpleExporterInput(isi(d)));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(tujuan));
            SimpleXlsxReportConfiguration konfigurasi = new SimpleXlsxReportConfiguration();
            konfigurasi.setOnePagePerSheet(false);
            konfigurasi.setDetectCellType(true);
            konfigurasi.setRemoveEmptySpaceBetweenRows(true);
            konfigurasi.setWhitePageBackground(false);
            exporter.setConfiguration(konfigurasi);
            exporter.exportReport();
        } catch (JRException e) {
            throw new DaoException("Gagal mengekspor Excel: " + e.getMessage(), e);
        } catch (NoClassDefFoundError e) {
            throw new DaoException("Pustaka Excel belum lengkap pada aplikasi ini: " + e.getMessage(), e);
        }
    }

    /** Menampilkan pratinjau dengan tombol cetak dan simpan bawaan JRViewer. */
    public static void tampilkan(Component induk, DataLaporan d) {
        JasperPrint print = isi(d);
        JRViewer viewer = new JRViewer(print);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(induk), d.judul(), java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setContentPane(viewer);
        boolean struk = "struk".equals(d.templat());
        dialog.setSize(struk ? new Dimension(520, 720) : new Dimension(900, 720));
        dialog.setLocationRelativeTo(induk);
        viewer.setZoomRatio(struk ? 1.6f : 1.0f);
        dialog.setVisible(true);
    }
}

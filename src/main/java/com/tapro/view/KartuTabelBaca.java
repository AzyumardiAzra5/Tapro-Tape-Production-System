package com.tapro.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.tapro.dao.DaoException;
import com.tapro.ui.Ikon;
import com.tapro.ui.Kartu;
import com.tapro.ui.LencanaStatus;
import com.tapro.ui.Paginasi;
import com.tapro.ui.Segarkan;
import com.tapro.ui.Tema;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Kartu berisi pencarian, tabel baca-saja, dan kontrol halaman. Dipakai halaman Stok. */
public class KartuTabelBaca extends Kartu implements Segarkan {

    private final Function<String, List<Object[]>> sumber;
    private final DefaultTableModel model;
    private final JTable tabel;
    private final JScrollPane gulir;
    private final JTextField txtCari = new JTextField(20);
    private final Paginasi paginasi;
    private List<Object[]> semua = new ArrayList<>();

    public KartuTabelBaca(String judul, String petunjuk, String[] kolom, int kolomStatus, int[] kolomKanan,
                          Function<String, List<Object[]>> sumber) {
        super(new BorderLayout(0, 14));
        this.sumber = sumber;
        isi(18, 24, 18, 24);
        model = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int baris, int kol) {
                return false;
            }
        };
        tabel = new JTable(model);
        gulir = new JScrollPane(tabel);
        paginasi = new Paginasi(10, this::isiTabel);
        tabel.setName("tblStok");
        txtCari.setName("txtCariStok");

        if (kolomStatus >= 0) {
            tabel.getColumnModel().getColumn(kolomStatus).setCellRenderer(new LencanaStatus());
        }
        DefaultTableCellRenderer kanan = new DefaultTableCellRenderer();
        kanan.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i : kolomKanan) {
            tabel.getColumnModel().getColumn(i).setCellRenderer(kanan);
        }
        tabel.setRowSelectionAllowed(false);
        tabel.setFocusable(false);

        txtCari.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, petunjuk);
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Ikon.SEARCH.ikon(17, Tema.TEKS_REDUP));
        JButton btnCari = Tema.sekunder(new JButton("Cari"));
        btnCari.setName("btnCariStok");
        JPanel cari = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        cari.setOpaque(false);
        cari.add(txtCari);
        cari.add(btnCari);
        JPanel atas = new JPanel(new BorderLayout());
        atas.setOpaque(false);
        atas.add(Tema.judulKartu(judul), BorderLayout.WEST);
        atas.add(cari, BorderLayout.EAST);

        Tema.gayaTabel(gulir);
        Tema.tinggiTabel(gulir, tabel, 5);
        JPanel isiTabel = new JPanel(new BorderLayout(0, 12));
        isiTabel.setOpaque(false);
        isiTabel.add(gulir, BorderLayout.NORTH);
        isiTabel.add(paginasi, BorderLayout.SOUTH);
        JPanel rata = new JPanel(new BorderLayout());
        rata.setOpaque(false);
        rata.add(isiTabel, BorderLayout.NORTH);

        add(atas, BorderLayout.NORTH);
        add(rata, BorderLayout.CENTER);

        btnCari.addActionListener(e -> segarkan());
        txtCari.addActionListener(e -> segarkan());
        segarkan();
    }

    @Override
    public void segarkan() {
        try {
            semua = sumber.apply(txtCari.getText().trim());
            paginasi.keAwal();
            isiTabel();
        } catch (DaoException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Kesalahan Data", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void isiTabel() {
        List<Object[]> halaman = paginasi.potong(semua);
        model.setRowCount(0);
        for (Object[] b : halaman) {
            model.addRow(b);
        }
        Tema.tinggiTabel(gulir, tabel, Math.max(5, halaman.size()));
        gulir.revalidate();
    }
}

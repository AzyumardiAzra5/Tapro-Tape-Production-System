package com.tapro.view;

import com.tapro.ui.Ikon;
import com.tapro.ui.Kartu;
import com.tapro.ui.Tema;
import java.awt.*;
import javax.swing.*;

/** Halaman sementara untuk modul yang dijadwalkan pada tahap berikutnya. */
public class PanelSegera extends JPanel {

    public PanelSegera(String nama, Ikon ikon) {
        super(new GridBagLayout());
        setBackground(Tema.LATAR);

        Kartu kartu = new Kartu(new GridBagLayout()).isi(40, 56, 40, 56);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.insets = new Insets(4, 0, 4, 0);

        JLabel lblIkon = new JLabel(ikon.ikon(44, Tema.AKSEN));
        g.gridy = 0;
        g.insets = new Insets(0, 0, 14, 0);
        kartu.add(lblIkon, g);

        JLabel judul = new JLabel("Modul " + nama);
        judul.setFont(Tema.tebal(20f));
        g.gridy = 1;
        g.insets = new Insets(0, 0, 6, 0);
        kartu.add(judul, g);

        JLabel isi = Tema.keterangan("Modul \"" + nama + "\" akan dibuat pada tahap berikutnya.");
        g.gridy = 2;
        g.insets = new Insets(0, 0, 0, 0);
        kartu.add(isi, g);

        add(kartu);
    }
}

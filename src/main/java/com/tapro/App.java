package com.tapro;

import com.tapro.ui.Tema;
import com.tapro.view.FrmLogin;
import javax.swing.SwingUtilities;

/** Titik masuk aplikasi TAPRO. */
public class App {

    public static void main(String[] args) {
        Tema.terapkan();
        SwingUtilities.invokeLater(() -> new FrmLogin().setVisible(true));
    }
}

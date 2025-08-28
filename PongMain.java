package com.mycompany.pingp;

import javax.swing.SwingUtilities;

public class PongMain {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() {
                GameWindow w = new GameWindow();
                w.setVisible(true);
            }
        });
    }
}


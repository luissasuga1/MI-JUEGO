package com.mycompany.pingp;

import javax.swing.JFrame;

public class GameWindow extends JFrame {
    public GameWindow() {
        setTitle("Pong Arcade Multihilo");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        GamePanel panel = new GamePanel(960, 540);
        setContentPane(panel);
        pack();
        setLocationRelativeTo(null);

        panel.startThreads(); // Inicia GameLoop, AI y Timer
    }
}

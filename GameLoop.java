package com.mycompany.pingp;

import java.util.concurrent.atomic.AtomicBoolean;

public class GameLoop implements Runnable {
    private final GamePanel panel;
    private final AtomicBoolean running;
    private final AtomicBoolean paused;

    public GameLoop(GamePanel panel, AtomicBoolean running, AtomicBoolean paused) {
        this.panel = panel;
        this.running = running;
        this.paused = paused;
    }

    @Override
    public void run() {
        final double FT = 1000.0 / 60.0; // 60 FPS
        long last = System.currentTimeMillis();

        while (running.get()) {
            long now = System.currentTimeMillis();
            if (now - last >= FT) {
                last = now;
                if (!paused.get()) panel.tick();
                panel.repaint();
            } else {
                try { Thread.sleep(1); } catch (InterruptedException ignored) {}
            }
        }
    }
}

package com.mycompany.pingp;

import java.util.concurrent.atomic.AtomicBoolean;

public class RoundTimer implements Runnable {
    private final GamePanel panel;
    private final AtomicBoolean running;
    private final AtomicBoolean paused;

    public RoundTimer(GamePanel panel, AtomicBoolean running, AtomicBoolean paused) {
        this.panel = panel;
        this.running = running;
        this.paused  = paused;
    }

    @Override
    public void run() {
        while (running.get()) {
            int c = panel.getCountdown();
            if (c > 0) {
                paused.set(true);
                panel.stepCountdown();
                if (panel.getCountdown() == 0) paused.set(false);
            } else {
                try { Thread.sleep(40); } catch (InterruptedException ignored) {}
            }
        }
    }
}

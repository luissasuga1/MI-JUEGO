package com.mycompany.pingp;

import java.util.concurrent.atomic.AtomicBoolean;

public class AIController implements Runnable {
    private final GamePanel panel;
    private final AtomicBoolean running;
    private final AtomicBoolean paused;

    public AIController(GamePanel panel, AtomicBoolean running, AtomicBoolean paused) {
        this.panel = panel;
        this.running = running;
        this.paused = paused;
    }

    @Override
    public void run() {
        while (running.get()) {
            if (!paused.get()) panel.aiStep();
            try { Thread.sleep(12); } catch (InterruptedException ignored) {}
        }
    }
}

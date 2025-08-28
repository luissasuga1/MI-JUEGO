package com.mycompany.pingp;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicBoolean;

public class GamePanel extends JPanel implements KeyListener {
    // Dimensiones
    private final int W, H;

    // Entidades
    private final Paddle left;
    private final Paddle right;
    private final Ball ball;

    // Trail (estela)
    private final Deque<Point> trail = new ArrayDeque<Point>();
    private static final int TRAIL_LEN = 14;

    // Estado
    private volatile boolean wPressed = false, sPressed = false;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean paused  = new AtomicBoolean(false);
    private volatile int countdown = 0; // 3..2..1..0
    private volatile int aiLevel = 2;   // 1 fácil, 2 medio, 3 difícil

    private int scoreL = 0, scoreR = 0;

    // Constantes de juego
    private static final int PADDLE_W = 14;
    private static final int PADDLE_H = 92;
    private static final int BALL_SIZE = 14;
    private static final int WIN_SCORE = 7;
    private static final int LEFT_X = 24;
    private static final int RIGHT_X_OFFSET = 24;
    private static final int PADDLE_SPEED = 7;

    // Tipografías
    private final Font big = new Font("Consolas", Font.BOLD, 48);
    private final Font hud = new Font("Consolas", Font.BOLD, 20);
    private final Font mid = new Font("Consolas", Font.BOLD, 28);

    // Hilos
    private Thread loopThread, aiThread, timerThread;

    public GamePanel(int width, int height) {
        this.W = width; this.H = height;
        setPreferredSize(new Dimension(W, H));
        setBackground(new Color(12,12,16));
        setFocusable(true);
        addKeyListener(this);

        left  = new Paddle(LEFT_X, H/2 - PADDLE_H/2, PADDLE_W, PADDLE_H, PADDLE_SPEED);
        right = new Paddle(W - RIGHT_X_OFFSET - PADDLE_W, H/2 - PADDLE_H/2, PADDLE_W, PADDLE_H, PADDLE_SPEED);
        ball  = new Ball(W/2 - BALL_SIZE/2, H/2 - BALL_SIZE/2, BALL_SIZE);

        initRound(true);
    }

    /* ----------------- Ciclo de vida de hilos ----------------- */
    public void startThreads() {
        if (running.get()) return;
        running.set(true);

        loopThread  = new Thread(new GameLoop(this, running, paused), "GameLoop");
        aiThread    = new Thread(new AIController(this, running, paused), "AIThread");
        timerThread = new Thread(new RoundTimer(this, running, paused), "RoundTimer");

        loopThread.start();
        aiThread.start();
        timerThread.start();
    }

    public void stopThreads() {
        running.set(false);
        try {
            if (loopThread  != null) loopThread.join(500);
            if (aiThread    != null) aiThread.join(500);
            if (timerThread != null) timerThread.join(500);
        } catch (InterruptedException ignored) {}
    }

    /* ----------------- Lógica de juego ----------------- */
    public synchronized void initRound(boolean serveLeft) {
        left.centerVertically(H);
        right.centerVertically(H);
        ball.resetCenter(W, H, serveLeft ? -7 : 7, Ball.randomVy(3, 7));
        trail.clear();
        countdown = 3;
    }

    private void clampVy() {
        ball.clampVy(3, 10);
    }

    public synchronized void tick() {
        if (countdown > 0) return; // esperar contador
        updateInput();
        updatePhysics();
    }

    private void updateInput() {
        left.storePrevY();
        if (wPressed) left.moveUp();
        if (sPressed) left.moveDown();
        left.clampToHeight(H);
    }

    private void updatePhysics() {
        // Mover pelota
        ball.move();

        // Estela
        trail.addFirst(new Point(ball.x, ball.y));
        while (trail.size() > TRAIL_LEN) trail.removeLast();

        // Rebotar techo/suelo
        if (ball.y <= 0) { ball.y = 0; ball.vy = -ball.vy; }
        if (ball.y + ball.size >= H) { ball.y = H - ball.size; ball.vy = -ball.vy; }

        // Rectángulos
        Rectangle b = ball.getRect();
        Rectangle l = left.getRect();
        Rectangle r = right.getRect();

        // Colisión con paleta izquierda
        if (b.intersects(l) && ball.vx < 0) {
            ball.x = l.x + l.width;
            reflectFromPaddle(left);
        }
        // Colisión con paleta derecha
        if (b.intersects(r) && ball.vx > 0) {
            ball.x = r.x - ball.size;
            reflectFromPaddle(right);
        }

        // Goles
        if (ball.x + ball.size < 0) {
            scoreR++; roundOver(false);
        } else if (ball.x > W) {
            scoreL++; roundOver(true);
        }
    }

    private void reflectFromPaddle(Paddle p) {
        int padCenter = p.y + p.h/2;
        int ballCenter = ball.y + ball.size/2;
        int offset = ballCenter - padCenter;

        // "Spin" según movimiento de la paleta
        int padVel = p.y - p.prevY;
        ball.vy = offset/6 + padVel*2;
        clampVy();

        // Acelerar ligeramente y cambiar dirección
        int speed = Math.min(15, Math.abs(ball.vx) + 1);
        ball.vx = (ball.vx < 0 ? 1 : -1) * speed;
    }

    private void roundOver(boolean serveLeft) {
        if (scoreL >= WIN_SCORE || scoreR >= WIN_SCORE) {
            paused.set(true);
            new Thread(new Runnable() {
                @Override public void run() {
                    try { Thread.sleep(1200); } catch (InterruptedException ignored) {}
                    synchronized (GamePanel.this) {
                        scoreL = scoreR = 0;
                        initRound(true);
                    }
                }
            }, "ResetMatch").start();
        } else {
            initRound(serveLeft);
        }
    }

    /* ----------------- Métodos para AI y Timer ----------------- */
    public synchronized void aiStep() {
        // Sigue la pelota con "dificultad" variable
        int target = ball.y + ball.size/2;
        int center = right.y + right.h/2;

        int responsividad;
        switch (aiLevel) {
            case 1: responsividad = 4; break;  // fácil
            case 3: responsividad = 8; break;  // difícil
            default: responsividad = 6; break; // medio
        }
        int jitter;
        switch (aiLevel) {
            case 1: jitter = 8; break;
            case 3: jitter = 1; break;
            default: jitter = 4; break;
        }

        right.storePrevY();
        if (target < center - jitter) right.y -= responsividad;
        else if (target > center + jitter) right.y += responsividad;

        right.clampToHeight(H);
    }

    public synchronized int getCountdown() { return countdown; }

    public synchronized void stepCountdown() {
        try { Thread.sleep(820); } catch (InterruptedException ignored) {}
        if (countdown > 0) countdown--;
    }

    public AtomicBoolean getRunningFlag() { return running; }
    public AtomicBoolean getPausedFlag()  { return paused;  }

    /* ----------------- Render ----------------- */
    @Override
    protected synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fondo + "scanlines"
        g2.setColor(new Color(20, 20, 28));
        g2.fillRect(0,0,W,H);
        g2.setColor(new Color(18,18,22));
        for (int y=0; y<H; y+=4) g2.drawLine(0,y,W,y);

        // Centro punteado
        g2.setColor(new Color(70, 70, 90));
        for (int y=0; y<H; y+=24) g2.fillRect(W/2 - 2, y, 4, 12);

        // Estela
        int i = 0;
        for (Point p : trail) {
            float alpha = Math.max(0.1f, 1.0f - i * (1f/TRAIL_LEN));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(new Color(220,230,255));
            g2.fillOval(p.x, p.y, ball.size, ball.size);
            i++;
        }
        g2.setComposite(AlphaComposite.SrcOver);

        // Paletas y pelota
        g2.setColor(new Color(235,240,255));
        g2.fillRect(left.x, left.y, left.w, left.h);
        g2.fillRect(right.x, right.y, right.w, right.h);
        g2.fillOval(ball.x, ball.y, ball.size, ball.size);

        // Marcador
        g2.setFont(big);
        g2.drawString(String.valueOf(scoreL), W/2 - 120, 60);
        g2.drawString(String.valueOf(scoreR), W/2 + 90, 60);

        // HUD
        g2.setFont(hud);
        g2.setColor(new Color(180,185,210));
        g2.drawString("W/S = mover | P = Pausa | R = Reiniciar | Dificultad CPU: 1/2/3 ("+aiLevel+")", 20, H - 16);

        // Pausa / countdown
        if (paused.get() || countdown > 0) {
            g2.setFont(mid);
            g2.setColor(new Color(235,240,255));
            String msg = (countdown > 0) ? ("Comienza en " + countdown) : "Pausa";
            drawCentered(g2, msg, W/2, H/2 - 10);
        }

        g2.dispose();
    }

    private void drawCentered(Graphics2D g2, String text, int cx, int cy) {
        FontMetrics fm = g2.getFontMetrics();
        int x = cx - fm.stringWidth(text)/2;
        int y = cy - fm.getHeight()/2 + fm.getAscent();
        g2.drawString(text, x, y);
    }

    /* ----------------- KeyListener ----------------- */
    @Override public void keyTyped(KeyEvent e) {}
    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W:
                wPressed = true; break;
            case KeyEvent.VK_S:
                sPressed = true; break;
            case KeyEvent.VK_P:
                paused.set(!paused.get()); break;
            case KeyEvent.VK_R:
                synchronized (this) {
                    scoreL = scoreR = 0;
                    initRound(true);
                }
                paused.set(false);
                break;
            case KeyEvent.VK_1:
                aiLevel = 1; break;
            case KeyEvent.VK_2:
                aiLevel = 2; break;
            case KeyEvent.VK_3:
                aiLevel = 3; break;
        }
    }
    @Override
    public void keyReleased(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_W:
                wPressed = false; break;
            case KeyEvent.VK_S:
                sPressed = false; break;
        }
    }
}

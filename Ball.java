package com.mycompany.pingp;

import java.awt.Rectangle;
import java.util.concurrent.ThreadLocalRandom;

public class Ball {
    public int x, y, size;
    public int vx, vy;

    public Ball(int x, int y, int size) {
        this.x = x; this.y = y; this.size = size;
        this.vx = 7; this.vy = 5;
    }

    public void move() { x += vx; y += vy; }

    public Rectangle getRect() { return new Rectangle(x, y, size, size); }

    public void resetCenter(int W, int H, int vx, int vy) {
        this.x = W/2 - size/2;
        this.y = H/2 - size/2;
        this.vx = vx;
        this.vy = vy;
        clampVy(3, 10);
    }

    public void clampVy(int min, int max) {
        int a = Math.abs(vy);
        if (a < min) vy = (vy < 0 ? -min : min);
        if (a > max) vy = (vy < 0 ? -max : max);
    }

    public static int randomVy(int min, int maxInclusive) {
        int v = ThreadLocalRandom.current().nextInt(min, maxInclusive+1);
        return ThreadLocalRandom.current().nextBoolean() ? v : -v;
    }
}

package com.mycompany.pingp;

import java.awt.Rectangle;

public class Paddle {
    public int x, y, w, h;
    public int prevY;
    private final int speed;

    public Paddle(int x, int y, int w, int h, int speed) {
        this.x = x; this.y = y; this.w = w; this.h = h; this.speed = speed;
        this.prevY = y;
    }

    public void moveUp()   { y -= speed; }
    public void moveDown() { y += speed; }

    public void clampToHeight(int H) {
        if (y < 0) y = 0;
        if (y + h > H) y = H - h;
    }

    public void centerVertically(int H) {
        y = H/2 - h/2; prevY = y;
    }

    public void storePrevY() { prevY = y; }

    public Rectangle getRect() {
        return new Rectangle(x, y, w, h);
    }
}

package org.example;

import java.awt.Color;

final class Brick {
    private final double x;
    private final double y;
    private final double width;
    private final double height;
    private final Color color;

    Brick(double x, double y, double width, double height, Color color) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = color;
    }

    boolean intersectsBall(double ballX, double ballY, double ballSize) {
        return ballX + ballSize > x && ballX < x + width
                && ballY + ballSize > y && ballY < y + height;
    }

    double getY() {
        return y;
    }

    double getHeight() {
        return height;
    }

    double getX() {
        return x;
    }

    double getWidth() {
        return width;
    }

    Color getColor() {
        return color;
    }
}

package org.example;

final class Ball {
    private double x;
    private double y;
    private double velocityX;
    private double velocityY;

    Ball(double x, double y) {
        setPosition(x, y);
    }

    void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    void setVelocity(double velocityX, double velocityY) {
        this.velocityX = velocityX;
        this.velocityY = velocityY;
    }

    void advance() {
        x += velocityX;
        y += velocityY;
    }

    void bounceHorizontally() {
        velocityX = -velocityX;
    }

    void bounceVertically() {
        velocityY = -velocityY;
    }

    void bounceFromPaddle(double paddleX, double paddleWidth) {
        // Map the ball's center across the paddle to a value from 0 (left edge) to 1 (right edge).
        double hitPosition = (x + GameConfig.BALL_SIZE / 2.0 - paddleX) / paddleWidth;

        // Turn the hit position into an upward angle: left hits go left, right hits go right.
        double angle = Math.toRadians(-145 + hitPosition * 110);

        // Keep the ball's current speed, add a small amount after each hit, and cap it for control.
        double speed = Math.min(GameConfig.BALL_MAX_SPEED, Math.hypot(velocityX, velocityY) + 0.12);

        // Resolve the speed into horizontal and vertical velocity components.
        velocityX = Math.cos(angle) * speed;
        velocityY = Math.sin(angle) * speed;
    }

    double getX() {
        return x;
    }

    double getY() {
        return y;
    }

    double getVelocityX() {
        return velocityX;
    }

    double getVelocityY() {
        return velocityY;
    }
}

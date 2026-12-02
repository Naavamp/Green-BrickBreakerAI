package org.example;

final class Paddle {
    private static final double SPEED = 7;

    private double x;

    Paddle() {
        x = (GameConfig.WIDTH - GameConfig.PADDLE_WIDTH) / 2.0;
    }

    void move(boolean left, boolean right) {
        if (left) {
            x -= SPEED;
        }
        if (right) {
            x += SPEED;
        }
        x = Math.max(GameConfig.ARENA_LEFT,
                Math.min(x, GameConfig.ARENA_RIGHT - GameConfig.PADDLE_WIDTH));
    }

    void reset() {
        x = (GameConfig.WIDTH - GameConfig.PADDLE_WIDTH) / 2.0;
    }

    double getX() {
        return x;
    }

    double getY() {
        return GameConfig.ARENA_BOTTOM - GameConfig.PADDLE_HEIGHT;
    }

    int getWidth() {
        return GameConfig.PADDLE_WIDTH;
    }

    int getHeight() {
        return GameConfig.PADDLE_HEIGHT;
    }
}

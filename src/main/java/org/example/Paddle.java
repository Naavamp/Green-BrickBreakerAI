package org.example;

import java.util.concurrent.ThreadLocalRandom;

final class Paddle {
    private static final double SPEED = 7;

    private double x;

    Paddle() {
        reset();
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
        double maximumX = GameConfig.ARENA_RIGHT - GameConfig.PADDLE_WIDTH;
        x = ThreadLocalRandom.current().nextDouble(GameConfig.ARENA_LEFT, maximumX);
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

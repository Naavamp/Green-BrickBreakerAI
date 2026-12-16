package org.example;

import java.awt.Color;

final class GameConfig {
    static final int WIDTH = 900;
    static final int HEIGHT = 660;
    static final int ARENA_LEFT = 30;
    static final int ARENA_RIGHT = WIDTH - 30;
    static final int ARENA_TOP = 94;
    static final int ARENA_BOTTOM = HEIGHT - 44;
    static final int BRICK_ROWS = 5;
    static final int BRICK_COLUMNS = 10;
    static final int MIN_BRICKS_PER_GAME = 25;
    static final int MAX_BRICKS_PER_GAME = BRICK_ROWS * BRICK_COLUMNS;
    static final int BRICK_GAP = 7;
    static final int BRICK_HEIGHT = 24;
    static final int PADDLE_WIDTH = 112;
    static final int PADDLE_HEIGHT = 14;
    static final int BALL_SIZE = 14;
    static final double BALL_MAX_SPEED = 7.5;
    static final int STARTING_LIVES = 3;
    static final int SCORE_PER_BRICK = 100;
    static final int SCORE_PER_TARGET_BRICK_BONUS = 200;
    static final int SCORE_PER_PADDLE_HIT = 10;
    static final int MAX_SCORED_PADDLE_HITS = 5;

    static final Color[] BRICK_COLORS = {
            new Color(255, 104, 119),
            new Color(255, 166, 77),
            new Color(255, 211, 78),
            new Color(78, 205, 156),
            new Color(91, 156, 255)
    };

    private GameConfig() {
    }
}

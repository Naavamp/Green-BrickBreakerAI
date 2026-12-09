package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

final class GameModel {
    private static final double BALL_START_SPEED = Math.hypot(3.2, 5.0);
    private static final double MAX_LAUNCH_ANGLE = Math.toRadians(35);

    private final Random random;
    private final Ball ball = new Ball(0, 0);
    private final Paddle paddle;
    private final List<Brick> bricks = new ArrayList<>();

    private int score;
    private int consecutivePaddleHits;
    private int lives = GameConfig.STARTING_LIVES;
    private GameState state = GameState.RUNNING;

    GameModel() {
        this(new Random());
    }

    GameModel(Random random) {
        this.random = random;
        paddle = new Paddle(random);
        createBricks();
        startRound();
    }

    void update(boolean moveLeft, boolean moveRight) {
        paddle.move(moveLeft, moveRight);

        if (state == GameState.RUNNING) {
            updateBall();
        } else {
            resetBall();
        }
    }

    void restart() {
        score = 0;
        consecutivePaddleHits = 0;
        lives = GameConfig.STARTING_LIVES;
        createBricks();
        startRound();
    }

    private void updateBall() {
        double previousY = ball.getY();
        ball.advance();
        handleWallCollisions();
        handlePaddleCollision(previousY);
        handleBrickCollision(previousY);
        handleLostBall();
    }

    private void handleWallCollisions() {
        double ballX = ball.getX();
        double ballY = ball.getY();

        if (ballX <= GameConfig.ARENA_LEFT) {
            ball.setPosition(GameConfig.ARENA_LEFT, ballY);
            ball.bounceHorizontally();
        } else if (ballX + GameConfig.BALL_SIZE >= GameConfig.ARENA_RIGHT) {
            ball.setPosition(GameConfig.ARENA_RIGHT - GameConfig.BALL_SIZE, ballY);
            ball.bounceHorizontally();
        }
        if (ballY <= GameConfig.ARENA_TOP - 8) {
            ball.setPosition(ball.getX(), GameConfig.ARENA_TOP - 8);
            ball.bounceVertically();
        }
    }

    private void handlePaddleCollision(double previousY) {
        double paddleY = paddle.getY();
        double ballX = ball.getX();
        double ballY = ball.getY();

        boolean movingDown = ball.getVelocityY() > 0;
        boolean crossedPaddle = previousY + GameConfig.BALL_SIZE <= paddleY
                && ballY + GameConfig.BALL_SIZE >= paddleY;
        boolean overlapsPaddle = ballX + GameConfig.BALL_SIZE >= paddle.getX()
                && ballX <= paddle.getX() + paddle.getWidth();

        if (movingDown && crossedPaddle && overlapsPaddle) {
            ball.bounceFromPaddle(paddle.getX(), paddle.getWidth());
            ball.setPosition(ballX, paddleY - GameConfig.BALL_SIZE);
            consecutivePaddleHits++;
            if (consecutivePaddleHits <= GameConfig.MAX_SCORED_PADDLE_HITS) {
                score += GameConfig.SCORE_PER_PADDLE_HIT;
            }
        }
    }

    private void handleBrickCollision(double previousY) {
        for (int index = 0; index < bricks.size(); index++) {
            Brick brick = bricks.get(index);
            if (!brick.intersectsBall(ball.getX(), ball.getY(), GameConfig.BALL_SIZE)) {
                continue;
            }

            boolean hitVerticalSide = previousY + GameConfig.BALL_SIZE <= brick.getY()
                    || previousY >= brick.getY() + brick.getHeight();
            if (hitVerticalSide) {
                ball.bounceVertically();
            } else {
                ball.bounceHorizontally();
            }

            bricks.remove(index);
            score += GameConfig.SCORE_PER_BRICK;
            consecutivePaddleHits = 0;
            if (bricks.isEmpty()) {
                state = GameState.WON;
            }
            return;
        }
    }

    private void handleLostBall() {
        if (ball.getY() <= GameConfig.ARENA_BOTTOM) {
            return;
        }

        lives--;
        consecutivePaddleHits = 0;
        if (lives <= 0) {
            state = GameState.LOST;
        } else {
            startRound();
        }
    }

    private void startRound() {
        paddle.reset();
        resetBall();

        double launchAngle = random.nextDouble(-MAX_LAUNCH_ANGLE, MAX_LAUNCH_ANGLE);
        double velocityX = Math.sin(launchAngle) * BALL_START_SPEED;
        double velocityY = -Math.cos(launchAngle) * BALL_START_SPEED;
        ball.setVelocity(velocityX, velocityY);
        state = GameState.RUNNING;
    }

    private void createBricks() {
        bricks.clear();
        double brickWidth = (GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT
                - (GameConfig.BRICK_COLUMNS - 1) * GameConfig.BRICK_GAP)
                / (double) GameConfig.BRICK_COLUMNS;

        for (int row = 0; row < GameConfig.BRICK_ROWS; row++) {
            for (int column = 0; column < GameConfig.BRICK_COLUMNS; column++) {
                double x = GameConfig.ARENA_LEFT
                        + column * (brickWidth + GameConfig.BRICK_GAP);
                double y = GameConfig.ARENA_TOP
                        + row * (GameConfig.BRICK_HEIGHT + GameConfig.BRICK_GAP);
                bricks.add(new Brick(x, y, brickWidth, GameConfig.BRICK_HEIGHT,
                        GameConfig.BRICK_COLORS[row]));
            }
        }
    }

    private void resetBall() {
        double x = paddle.getX() + (paddle.getWidth() - GameConfig.BALL_SIZE) / 2.0;
        double y = paddle.getY() - GameConfig.BALL_SIZE - 2;
        ball.setPosition(x, y);
        ball.setVelocity(0, 0);
    }

    Ball getBall() {
        return ball;
    }

    Paddle getPaddle() {
        return paddle;
    }

    List<Brick> getBricks() {
        return Collections.unmodifiableList(bricks);
    }

    int getScore() {
        return score;
    }

    int getLives() {
        return lives;
    }

    int getConsecutivePaddleHits() {
        return consecutivePaddleHits;
    }

    int getBricksDestroyed() {
        return GameConfig.BRICK_ROWS * GameConfig.BRICK_COLUMNS - bricks.size();
    }

    GameState getState() {
        return state;
    }
}

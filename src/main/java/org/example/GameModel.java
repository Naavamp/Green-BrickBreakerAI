package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

final class GameModel {
    static final int BALL_POSITION_HISTORY_LENGTH = 4;
    private static final double BALL_START_SPEED = Math.hypot(3.2, 5.0);
    private static final double MAX_LAUNCH_ANGLE = Math.toRadians(35);

    private final Random random;
    private final Ball ball = new Ball(0, 0);
    private final Paddle paddle;
    private final List<Brick> bricks = new ArrayList<>();

    private int score;
    private int consecutivePaddleHits;
    private int initialBrickCount;
    private int targetBricksHit;
    private int targetSelections;
    private int totalPaddleHits;
    private final double[] previousBallPositions =
            new double[(BALL_POSITION_HISTORY_LENGTH - 1) * 2];
    private Brick targetBrick;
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
        targetBricksHit = 0;
        targetSelections = 0;
        totalPaddleHits = 0;
        lives = GameConfig.STARTING_LIVES;
        createBricks();
        startRound();
    }

    private void updateBall() {
        rememberBallPosition();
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
            totalPaddleHits++;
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

            boolean hitTarget = brick == targetBrick;
            bricks.remove(index);
            score += GameConfig.SCORE_PER_BRICK;
            if (hitTarget) {
                targetBricksHit++;
                score += GameConfig.SCORE_PER_TARGET_BRICK_BONUS;
            }
            consecutivePaddleHits = 0;
            if (bricks.isEmpty()) {
                targetBrick = null;
                state = GameState.WON;
            } else if (hitTarget) {
                selectTargetBrick();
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
        selectTargetBrick();
        state = GameState.RUNNING;
    }

    private void createBricks() {
        bricks.clear();
        targetBrick = null;
        double brickWidth = (GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT
                - (GameConfig.BRICK_COLUMNS - 1) * GameConfig.BRICK_GAP)
                / (double) GameConfig.BRICK_COLUMNS;

        List<Brick> availableBricks = new ArrayList<>(
                GameConfig.BRICK_ROWS * GameConfig.BRICK_COLUMNS);
        for (int row = 0; row < GameConfig.BRICK_ROWS; row++) {
            for (int column = 0; column < GameConfig.BRICK_COLUMNS; column++) {
                double x = GameConfig.ARENA_LEFT
                        + column * (brickWidth + GameConfig.BRICK_GAP);
                double y = GameConfig.ARENA_TOP
                        + row * (GameConfig.BRICK_HEIGHT + GameConfig.BRICK_GAP);
                availableBricks.add(new Brick(row, column, x, y,
                        brickWidth, GameConfig.BRICK_HEIGHT, GameConfig.BRICK_COLORS[row]));
            }
        }

        Collections.shuffle(availableBricks, random);
        initialBrickCount = random.nextInt(GameConfig.MIN_BRICKS_PER_GAME,
                GameConfig.MAX_BRICKS_PER_GAME + 1);
        bricks.addAll(availableBricks.subList(0, initialBrickCount));
    }

    private void selectTargetBrick() {
        targetBrick = null;
        double landingX = predictLandingX() + GameConfig.BALL_SIZE / 2.0;
        double landingY = paddle.getY() - GameConfig.BALL_SIZE / 2.0;
        Brick nearestReachable = null;
        Brick nearestOverall = null;
        double nearestReachableDistance = Double.POSITIVE_INFINITY;
        double nearestOverallDistance = Double.POSITIVE_INFINITY;
        for (Brick brick : bricks) {
            double targetX = brick.getX() + brick.getWidth() / 2.0;
            double targetY = brick.getY() + brick.getHeight() / 2.0;
            double dx = targetX - landingX;
            double dy = targetY - landingY;
            double distanceSquared = dx * dx + dy * dy;
            if (distanceSquared < nearestOverallDistance) {
                nearestOverallDistance = distanceSquared;
                nearestOverall = brick;
            }
            double angle = Math.toDegrees(Math.atan2(dy, dx));
            if (angle >= -145 && angle <= -35
                    && distanceSquared < nearestReachableDistance) {
                nearestReachableDistance = distanceSquared;
                nearestReachable = brick;
            }
        }
        targetBrick = nearestReachable == null ? nearestOverall : nearestReachable;
        if (targetBrick != null) {
            targetSelections++;
        }
    }

    private double predictLandingX() {
        double targetY = paddle.getY() - GameConfig.BALL_SIZE;
        double velocityY = ball.getVelocityY();
        if (velocityY == 0) {
            return ball.getX();
        }

        double timeToPaddle;
        if (velocityY > 0) {
            timeToPaddle = (targetY - ball.getY()) / velocityY;
        } else {
            double topWall = GameConfig.ARENA_TOP - 8;
            timeToPaddle = (ball.getY() - topWall + targetY - topWall) / -velocityY;
        }
        return predictReflectedX(ball.getX(), ball.getVelocityX(), timeToPaddle);
    }

    private static double predictReflectedX(double x, double velocityX, double time) {
        double minimumX = GameConfig.ARENA_LEFT;
        double maximumX = GameConfig.ARENA_RIGHT - GameConfig.BALL_SIZE;
        double range = maximumX - minimumX;
        double reflectedPosition = (x + velocityX * time - minimumX) % (2 * range);
        if (reflectedPosition < 0) {
            reflectedPosition += 2 * range;
        }
        if (reflectedPosition > range) {
            reflectedPosition = 2 * range - reflectedPosition;
        }
        return minimumX + reflectedPosition;
    }

    private void resetBall() {
        double x = paddle.getX() + (paddle.getWidth() - GameConfig.BALL_SIZE) / 2.0;
        double y = paddle.getY() - GameConfig.BALL_SIZE - 2;
        ball.setPosition(x, y);
        for (int index = 0; index < previousBallPositions.length; index += 2) {
            previousBallPositions[index] = x;
            previousBallPositions[index + 1] = y;
        }
        ball.setVelocity(0, 0);
    }

    private void rememberBallPosition() {
        for (int index = previousBallPositions.length - 2; index >= 2; index -= 2) {
            previousBallPositions[index] = previousBallPositions[index - 2];
            previousBallPositions[index + 1] = previousBallPositions[index - 1];
        }
        previousBallPositions[0] = ball.getX();
        previousBallPositions[1] = ball.getY();
    }

    double[] getBallPositionHistory() {
        double[] positions = new double[BALL_POSITION_HISTORY_LENGTH * 2];
        positions[0] = ball.getX();
        positions[1] = ball.getY();
        System.arraycopy(previousBallPositions, 0, positions, 2,
                previousBallPositions.length);
        return positions;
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

    Brick getTargetBrick() {
        return targetBrick;
    }

    boolean[] getBrickOccupancy() {
        boolean[] occupancy = new boolean[GameConfig.BRICK_ROWS * GameConfig.BRICK_COLUMNS];
        for (Brick brick : bricks) {
            occupancy[brick.getGridIndex()] = true;
        }
        return occupancy;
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
        return initialBrickCount - bricks.size();
    }

    int getTargetBricksHit() {
        return targetBricksHit;
    }

    int getTargetSelections() {
        return targetSelections;
    }

    int getTotalPaddleHits() {
        return totalPaddleHits;
    }

    int getInitialBrickCount() {
        return initialBrickCount;
    }

    GameState getState() {
        return state;
    }
}

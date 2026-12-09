package org.example;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GameModelTest {
    @Test
    void brickHitResetsConsecutivePaddleHits() {
        GameModel model = new GameModel(new Random(1));
        Paddle paddle = model.getPaddle();
        Ball ball = model.getBall();

        ball.setPosition(paddle.getX() + paddle.getWidth() / 2.0,
                paddle.getY() - GameConfig.BALL_SIZE - 1);
        ball.setVelocity(0, 3);
        model.update(false, false);

        assertEquals(1, model.getConsecutivePaddleHits());

        Brick brick = model.getBricks().get(0);
        ball.setPosition(brick.getX() + 1, brick.getY() + 1);
        ball.setVelocity(0, 0);
        model.update(false, false);

        assertEquals(0, model.getConsecutivePaddleHits());
    }
}

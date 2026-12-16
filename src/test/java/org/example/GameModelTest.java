package org.example;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameModelTest {
    @Test
    void createsRandomBrickCountWithinConfiguredRange() {
        GameModel model = new GameModel(new Random(1));

        assertTrue(model.getBricks().size() >= GameConfig.MIN_BRICKS_PER_GAME);
        assertTrue(model.getBricks().size() <= GameConfig.MAX_BRICKS_PER_GAME);
        assertEquals(0, model.getBricksDestroyed());
        assertEquals(1, model.getTargetSelections());
    }

    @Test
    void hittingHighlightedTargetAwardsBonusAndSelectsAnotherTarget() {
        GameModel model = new GameModel(new Random(1));
        Brick target = model.getTargetBrick();
        Ball ball = model.getBall();
        ball.setPosition(target.getX() + 1, target.getY() + 1);
        ball.setVelocity(0, 0);

        model.update(false, false);

        assertEquals(1, model.getTargetBricksHit());
        assertEquals(2, model.getTargetSelections());
        assertEquals(GameConfig.SCORE_PER_BRICK + GameConfig.SCORE_PER_TARGET_BRICK_BONUS,
                model.getScore());
        assertNotSame(target, model.getTargetBrick());
    }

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

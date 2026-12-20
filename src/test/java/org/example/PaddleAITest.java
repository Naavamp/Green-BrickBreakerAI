package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaddleAITest {
    @Test
    void savesAndLoadsNetworkThatSelectsAnAction(@TempDir Path tempDir) {
        PaddleAI original = PaddleAI.createNetwork();
        assertEquals(91, original.getWeights().length);
        GameModel model = new GameModel(new Random(1));
        original.setTieBreakSeed(42);
        PaddleAI.Action expectedAction = original.chooseAction(model);
        double[] expectedOutputs = original.getLastOutputs();
        assertEquals(expectedAction, original.getLastAction());
        assertEquals(3, expectedOutputs.length);

        Path modelPath = tempDir.resolve("paddle-agent.nnet");
        original.save(modelPath);

        PaddleAI loaded = PaddleAI.load(modelPath);
        loaded.setTieBreakSeed(42);
        assertEquals(expectedAction, loaded.chooseAction(model));
        assertArrayEquals(expectedOutputs, loaded.getLastOutputs(), 0.000001);
    }

    @Test
    void equalNetworkOutputsDoNotAlwaysChooseStay() {
        PaddleAI paddleAI = PaddleAI.createNetwork();
        paddleAI.setWeights(new double[paddleAI.getWeights().length]);
        paddleAI.setTieBreakSeed(7);
        GameModel model = new GameModel(new Random(1));
        boolean choseNonStay = false;

        for (int attempt = 0; attempt < 20; attempt++) {
            if (paddleAI.chooseAction(model) != PaddleAI.Action.STAY) {
                choseNonStay = true;
                break;
            }
        }

        assertTrue(choseNonStay);
    }

    @Test
    void observationContainsVisiblePositionsAndTargetCoordinates() {
        GameModel model = new GameModel(new Random(1));
        double[] ballPositions = model.getBallPositionHistory();
        Brick target = model.getTargetBrick();
        double[] observation = PaddleAI.observe(model);

        assertEquals(7, observation.length);
        assertEquals(normalize(ballPositions[0] + GameConfig.BALL_SIZE / 2.0,
                        GameConfig.ARENA_LEFT + GameConfig.BALL_SIZE / 2.0,
                        GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT - GameConfig.BALL_SIZE),
                observation[PaddleAI.BALL_CURRENT_X_INPUT], 0.000001);
        assertEquals(normalize(ballPositions[1] + GameConfig.BALL_SIZE / 2.0,
                        GameConfig.ARENA_TOP, GameConfig.ARENA_BOTTOM - GameConfig.ARENA_TOP),
                observation[PaddleAI.BALL_CURRENT_Y_INPUT], 0.000001);
        assertTrue(observation[PaddleAI.PADDLE_X_INPUT] >= 0
                && observation[PaddleAI.PADDLE_X_INPUT] <= 1);
        assertEquals(normalize(target.getX() + target.getWidth() / 2.0,
                        GameConfig.ARENA_LEFT, GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT),
                observation[PaddleAI.TARGET_X_INPUT], 0.000001);
        assertEquals(normalize(target.getY() + target.getHeight() / 2.0,
                        GameConfig.ARENA_TOP, GameConfig.ARENA_BOTTOM - GameConfig.ARENA_TOP),
                observation[PaddleAI.TARGET_Y_INPUT], 0.000001);
    }

    @Test
    void observationIncludesPreviousBallPosition() {
        GameModel model = new GameModel(new Random(1));
        double[] initialPositions = model.getBallPositionHistory();

        model.update(false, false);
        double[] observation = PaddleAI.observe(model);

        assertEquals(normalize(initialPositions[0] + GameConfig.BALL_SIZE / 2.0,
                        GameConfig.ARENA_LEFT + GameConfig.BALL_SIZE / 2.0,
                        GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT - GameConfig.BALL_SIZE),
                observation[PaddleAI.BALL_PREVIOUS_X_INPUT], 0.000001);
        assertEquals(normalize(initialPositions[1] + GameConfig.BALL_SIZE / 2.0,
                        GameConfig.ARENA_TOP, GameConfig.ARENA_BOTTOM - GameConfig.ARENA_TOP),
                observation[PaddleAI.BALL_PREVIOUS_Y_INPUT], 0.000001);
    }

    private static double normalize(double value, double minimum, double range) {
        return Math.max(0, Math.min(1, (value - minimum) / range));
    }
}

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
        assertEquals(59, original.getWeights().length);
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
    void observationContainsBallAndPaddlePositionsAndTargetAngle() {
        GameModel model = new GameModel(new Random(1));
        double[] observation = PaddleAI.observe(model);

        assertEquals(3, observation.length);
        assertTrue(observation[PaddleAI.BALL_X_INPUT] >= 0
                && observation[PaddleAI.BALL_X_INPUT] <= 1);
        assertTrue(observation[PaddleAI.PADDLE_X_INPUT] >= 0
                && observation[PaddleAI.PADDLE_X_INPUT] <= 1);
        assertTrue(observation[PaddleAI.TARGET_ANGLE_INPUT] >= 0
                && observation[PaddleAI.TARGET_ANGLE_INPUT] <= 1);
    }
}

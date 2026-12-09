package org.example;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class PaddleAITest {
    @Test
    void savesAndLoadsNetworkThatSelectsAnAction(@TempDir Path tempDir) {
        PaddleAI original = PaddleAI.createNetwork();
        assertEquals(91, original.getWeights().length);
        GameModel model = new GameModel(new Random(1));
        PaddleAI.Action expectedAction = original.chooseAction(model);
        double[] expectedOutputs = original.getLastOutputs();
        assertEquals(expectedAction, original.getLastAction());
        assertEquals(3, expectedOutputs.length);

        Path modelPath = tempDir.resolve("paddle-agent.nnet");
        original.save(modelPath);

        PaddleAI loaded = PaddleAI.load(modelPath);
        assertEquals(expectedAction, loaded.chooseAction(model));
        assertArrayEquals(expectedOutputs, loaded.getLastOutputs(), 0.000001);
    }

    @Test
    void predictsHorizontalWallReflectionsWhenEstimatingBallLanding() {
        assertEquals(GameConfig.ARENA_RIGHT - GameConfig.BALL_SIZE - 5,
                PaddleAI.predictReflectedX(GameConfig.ARENA_RIGHT - GameConfig.BALL_SIZE - 5,
                        2, 5), 0.000001);
    }
}

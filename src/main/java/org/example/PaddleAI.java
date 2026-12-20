package org.example;

import org.neuroph.core.NeuralNetwork;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.util.TransferFunctionType;

import java.nio.file.Path;
import java.util.Random;

final class PaddleAI {
    static final int BALL_CURRENT_X_INPUT = 0;
    static final int BALL_CURRENT_Y_INPUT = 1;
    static final int BALL_PREVIOUS_X_INPUT = 2;
    static final int BALL_PREVIOUS_Y_INPUT = 3;
    static final int PADDLE_X_INPUT = 4;
    static final int TARGET_X_INPUT = 5;
    static final int TARGET_Y_INPUT = 6;
    static final int INPUT_COUNT = 7;
    static final int OUTPUT_COUNT = 3;
    static final int HIDDEN_NEURONS = 8;
    static final Path DEFAULT_MODEL_PATH = Path.of("build", "brick-breaker-best.nnet");

    enum Action {
        LEFT,
        RIGHT,
        STAY
    }

    private final NeuralNetwork<?> network;
    private Random tieBreakRandom = new Random();
    private Action lastAction;
    private double[] lastOutputs = new double[OUTPUT_COUNT];

    private PaddleAI(NeuralNetwork<?> network) {
        if (network.getInputsCount() != INPUT_COUNT || network.getOutputsCount() != OUTPUT_COUNT) {
            throw new IllegalArgumentException("The paddle model must have " + INPUT_COUNT
                    + " inputs and " + OUTPUT_COUNT + " outputs.");
        }
        this.network = network;
    }

    static PaddleAI createNetwork() {
        return new PaddleAI(new MultiLayerPerceptron(
                TransferFunctionType.SIGMOID, INPUT_COUNT, HIDDEN_NEURONS, OUTPUT_COUNT));
    }

    static PaddleAI load(Path modelPath) {
        return new PaddleAI(NeuralNetwork.createFromFile(modelPath.toFile()));
    }

    double[] getWeights() {
        Double[] boxedWeights = network.getWeights();
        double[] weights = new double[boxedWeights.length];
        for (int i = 0; i < boxedWeights.length; i++) {
            weights[i] = boxedWeights[i];
        }
        return weights;
    }

    void setWeights(double[] weights) {
        if (weights.length != network.getWeights().length) {
            throw new IllegalArgumentException("Weight count does not match the paddle model.");
        }
        network.setWeights(weights);
    }

    void save(Path modelPath) {
        network.save(modelPath.toString());
    }

    Action chooseAction(GameModel model) {
        network.setInput(observe(model));
        network.calculate();
        double[] outputs = network.getOutput();

        int bestIndex = 0;
        int tiedBestCount = 1;
        for (int i = 1; i < outputs.length; i++) {
            if (outputs[i] > outputs[bestIndex]) {
                bestIndex = i;
                tiedBestCount = 1;
            } else if (outputs[i] == outputs[bestIndex]) {
                tiedBestCount++;
                if (tieBreakRandom.nextInt(tiedBestCount) == 0) {
                    bestIndex = i;
                }
            }
        }
        lastOutputs = outputs.clone();
        lastAction = Action.values()[bestIndex];
        return lastAction;
    }

    void setTieBreakSeed(long seed) {
        tieBreakRandom = new Random(seed);
    }

    Action getLastAction() {
        return lastAction;
    }

    double[] getLastOutputs() {
        return lastOutputs.clone();
    }

    static double[] observe(GameModel model) {
        Paddle paddle = model.getPaddle();
        double[] observation = new double[INPUT_COUNT];
        double[] ballPositions = model.getBallPositionHistory();
        double ballRadius = GameConfig.BALL_SIZE / 2.0;
        double arenaWidth = GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT;
        double arenaHeight = GameConfig.ARENA_BOTTOM - GameConfig.ARENA_TOP;
        observation[BALL_CURRENT_X_INPUT] = normalize(ballPositions[0] + ballRadius,
                GameConfig.ARENA_LEFT + ballRadius, arenaWidth - GameConfig.BALL_SIZE);
        observation[BALL_CURRENT_Y_INPUT] = normalize(ballPositions[1] + ballRadius,
                GameConfig.ARENA_TOP, arenaHeight);
        observation[BALL_PREVIOUS_X_INPUT] = normalize(ballPositions[2] + ballRadius,
                GameConfig.ARENA_LEFT + ballRadius, arenaWidth - GameConfig.BALL_SIZE);
        observation[BALL_PREVIOUS_Y_INPUT] = normalize(ballPositions[3] + ballRadius,
                GameConfig.ARENA_TOP, arenaHeight);
        double paddleCenterX = paddle.getX() + paddle.getWidth() / 2.0;
        observation[PADDLE_X_INPUT] = normalize(paddleCenterX,
                GameConfig.ARENA_LEFT + paddle.getWidth() / 2.0,
                GameConfig.ARENA_RIGHT - paddle.getWidth() / 2.0
                        - (GameConfig.ARENA_LEFT + paddle.getWidth() / 2.0));
        Brick target = model.getTargetBrick();
        if (target != null) {
            double targetCenterX = target.getX() + target.getWidth() / 2.0;
            double targetCenterY = target.getY() + target.getHeight() / 2.0;
            observation[TARGET_X_INPUT] = normalize(targetCenterX,
                    GameConfig.ARENA_LEFT, arenaWidth);
            observation[TARGET_Y_INPUT] = normalize(targetCenterY,
                    GameConfig.ARENA_TOP, arenaHeight);
        } else {
            observation[TARGET_X_INPUT] = 0.5;
            observation[TARGET_Y_INPUT] = 0.5;
        }
        return observation;
    }

    private static double normalize(double value, double minimum, double range) {
        return Math.max(0, Math.min(1, (value - minimum) / range));
    }
}

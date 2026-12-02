package org.example;

import org.neuroph.core.NeuralNetwork;
import org.neuroph.nnet.MultiLayerPerceptron;
import org.neuroph.util.TransferFunctionType;

import java.nio.file.Path;

final class PaddleAI {
    static final int INPUT_COUNT = 6;
    static final int OUTPUT_COUNT = 3;
    static final int HIDDEN_NEURONS = 8;
    static final Path DEFAULT_MODEL_PATH = Path.of("build", "brick-breaker-best.nnet");

    enum Action {
        LEFT,
        RIGHT,
        STAY
    }

    private final NeuralNetwork<?> network;
    private Action lastAction;
    private double[] lastOutputs = new double[OUTPUT_COUNT];

    private PaddleAI(NeuralNetwork<?> network) {
        if (network.getInputsCount() != INPUT_COUNT || network.getOutputsCount() != OUTPUT_COUNT) {
            throw new IllegalArgumentException("The paddle model must have 6 inputs and 3 outputs.");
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
        Ball ball = model.getBall();
        Paddle paddle = model.getPaddle();
        double arenaWidth = GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT;
        double arenaHeight = GameConfig.ARENA_BOTTOM - GameConfig.ARENA_TOP;

        network.setInput(
                normalize(ball.getX(), GameConfig.ARENA_LEFT, arenaWidth),
                normalize(ball.getY(), GameConfig.ARENA_TOP, arenaHeight),
                normalize(paddle.getX(), GameConfig.ARENA_LEFT,
                        GameConfig.ARENA_RIGHT - GameConfig.PADDLE_WIDTH - GameConfig.ARENA_LEFT),
                normalize(paddle.getY(), GameConfig.ARENA_TOP, arenaHeight),
                clamp(ball.getVelocityX() / GameConfig.BALL_MAX_SPEED),
                clamp(ball.getVelocityY() / GameConfig.BALL_MAX_SPEED));
        network.calculate();
        double[] outputs = network.getOutput();

        int bestIndex = 2;
        for (int i = 0; i < outputs.length; i++) {
            if (outputs[i] > outputs[bestIndex]) {
                bestIndex = i;
            }
        }
        lastOutputs = outputs.clone();
        lastAction = Action.values()[bestIndex];
        return lastAction;
    }

    Action getLastAction() {
        return lastAction;
    }

    double[] getLastOutputs() {
        return lastOutputs.clone();
    }

    private static double normalize(double value, double minimum, double range) {
        return clamp((value - minimum) / range);
    }

    private static double clamp(double value) {
        return Math.max(-1, Math.min(1, value));
    }
}

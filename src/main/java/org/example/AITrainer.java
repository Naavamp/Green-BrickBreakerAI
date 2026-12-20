package org.example;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

final class AITrainer {
    private static final int POPULATION_SIZE = 500;
    private static final int GENERATIONS = 100;
    private static final int ELITE_COUNT = 10;
    private static final int TOURNAMENT_SIZE = 5;
    private static final int MAX_STEPS_PER_GAME = 25_000;
    private static final double BOARD_PROGRESS_WEIGHT = 100;
    private static final double TARGET_HIT_PROGRESS_WEIGHT = 700;
    private static final double TARGET_HIT_RATE_WEIGHT = 100;
    private static final int PADDLE_RETURN_REWARD = 10;
    private static final int MAX_PADDLE_RETURN_REWARD = 100;
    private static final int BOARD_WIN_BONUS = 1_500;
    private static final int LIFE_LOSS_PENALTY = 100;
    private static final long RANDOM_SEED = 0xB81C_BEA4L;
    private static final int TRAINING_SCENARIO_COUNT = 64;
    private static final int VALIDATION_SCENARIO_COUNT = 40;
    private static final long[] TRAINING_SEEDS =
            createSeeds(RANDOM_SEED, TRAINING_SCENARIO_COUNT);
    private static final long[] VALIDATION_SEEDS =
            createSeeds(RANDOM_SEED + 10_000, VALIDATION_SCENARIO_COUNT);
    private static final double MUTATION_RATE = 0.08;
    private static final double MUTATION_STRENGTH = 0.25;

    private final Random random;
    private final int populationSize;
    private final int generations;
    private final Path outputPath;
    private final PaddleAI paddleAI = PaddleAI.createNetwork();

    private AITrainer(int populationSize, int generations, Path outputPath, long seed) {
        if (populationSize < 2 || generations < 1) {
            throw new IllegalArgumentException("Population must be at least 2 and generations at least 1.");
        }
        this.populationSize = populationSize;
        this.generations = generations;
        this.outputPath = outputPath;
        this.random = new Random(seed);
    }

    public static void main(String[] args) throws Exception {
        int populationSize = POPULATION_SIZE;
        int generations = GENERATIONS;
        Path outputPath = PaddleAI.DEFAULT_MODEL_PATH;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--population":
                    populationSize = Integer.parseInt(args[++i]);
                    break;
                case "--generations":
                    generations = Integer.parseInt(args[++i]);
                    break;
                case "--output":
                    outputPath = Path.of(args[++i]);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown training option: " + args[i]);
            }
        }

        new AITrainer(populationSize, generations, outputPath, RANDOM_SEED).train();
    }

    private void train() throws Exception {
        System.out.printf("Training on %d fixed scenarios; held-out evaluation uses %d separate scenarios.%n",
                TRAINING_SCENARIO_COUNT, VALIDATION_SCENARIO_COUNT);
        List<Genome> population = createPopulation();
        Genome bestOverall = null;

        for (int generation = 0; generation < generations; generation++) {
            Genome generationBest = null;
            Evaluation generationBestEvaluation = null;
            for (Genome genome : population) {
                Evaluation evaluation = evaluate(genome, TRAINING_SEEDS);
                genome.fitness = evaluation.fitness;
                if (generationBest == null || genome.fitness > generationBest.fitness) {
                    generationBest = genome;
                    generationBestEvaluation = evaluation;
                }
            }
            population.sort(Comparator.comparingDouble((Genome genome) -> genome.fitness).reversed());

            if (bestOverall == null || generationBest.fitness > bestOverall.fitness) {
                bestOverall = generationBest.copy();
            }
            System.out.printf("Generation %d/%d: best %.1f (overall %.1f), "
                            + "avg bricks %.2f, avg targets %.2f, avg board progress %.1f%%, "
                            + "target hit rate %.1f%%, wins %.1f%%, lives lost %.2f, %s%n",
                    generation + 1, generations, generationBest.fitness, bestOverall.fitness,
                    generationBestEvaluation.averageBricksDestroyed,
                    generationBestEvaluation.averageTargetBricksHit,
                    generationBestEvaluation.averageBoardClearedPercent,
                    generationBestEvaluation.targetHitRate * 100,
                    generationBestEvaluation.boardClearRate * 100,
                    generationBestEvaluation.averageLivesLost,
                    generationBestEvaluation.actionDistribution());

            if (generation + 1 < generations) {
                population = breedNextGeneration(population);
            }
        }

        Path parent = outputPath.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        paddleAI.setWeights(bestOverall.weights);
        paddleAI.save(outputPath);
        System.out.println("Saved best agent to " + outputPath.toAbsolutePath());
        Evaluation validation = evaluate(bestOverall, VALIDATION_SEEDS);
        System.out.printf("Held-out evaluation: fitness %.1f, avg bricks %.2f, "
                        + "avg targets %.2f, avg board progress %.1f%%, target hit rate %.1f%%, "
                        + "wins %.1f%%, lives lost %.2f, %s%n",
                validation.fitness, validation.averageBricksDestroyed,
                validation.averageTargetBricksHit,
                validation.averageBoardClearedPercent, validation.targetHitRate * 100,
                validation.boardClearRate * 100,
                validation.averageLivesLost, validation.actionDistribution());
    }

    private List<Genome> createPopulation() {
        List<Genome> population = new ArrayList<>(populationSize);
        for (int i = 0; i < populationSize; i++) {
            double[] weights = paddleAI.getWeights();
            for (int weight = 0; weight < weights.length; weight++) {
                weights[weight] = random.nextDouble(-0.7, 0.7);
            }
            population.add(new Genome(weights));
        }
        return population;
    }

    private Evaluation evaluate(Genome genome, long[] seeds) {
        paddleAI.setWeights(genome.weights);
        double totalFitness = 0;
        int totalBricksDestroyed = 0;
        int totalTargetBricksHit = 0;
        int totalLivesLost = 0;
        int totalBoardClears = 0;
        double totalBoardClearedPercent = 0;
        double totalTargetHitRate = 0;
        long[] actionCounts = new long[PaddleAI.Action.values().length];
        long totalActions = 0;
        for (long seed : seeds) {
            paddleAI.setTieBreakSeed(seed);
            GameModel model = new GameModel(new Random(seed));
            for (int step = 0; step < MAX_STEPS_PER_GAME; step++) {
                if (model.getState() != GameState.RUNNING) {
                    break;
                }

                PaddleAI.Action action = paddleAI.chooseAction(model);
                actionCounts[action.ordinal()]++;
                totalActions++;
                model.update(action == PaddleAI.Action.LEFT, action == PaddleAI.Action.RIGHT);
            }
            int bricksDestroyed = model.getBricksDestroyed();
            int targetBricksHit = model.getTargetBricksHit();
            int targetSelections = model.getTargetSelections();
            int livesLost = GameConfig.STARTING_LIVES - model.getLives();
            double boardProgress = bricksDestroyed / (double) model.getInitialBrickCount();
            double targetHitProgress = targetBricksHit / (double) model.getInitialBrickCount();
            double targetHitRate = targetSelections == 0 ? 0
                    : targetBricksHit / (double) targetSelections;
            boolean won = model.getState() == GameState.WON;
            totalBricksDestroyed += bricksDestroyed;
            totalTargetBricksHit += targetBricksHit;
            totalLivesLost += livesLost;
            if (won) {
                totalBoardClears++;
            }
            totalBoardClearedPercent += 100.0 * bricksDestroyed
                    / model.getInitialBrickCount();
            totalTargetHitRate += targetHitRate;
            totalFitness += calculateFitness(boardProgress, targetHitProgress,
                    targetHitRate, model.getTotalPaddleHits(), won, livesLost);
        }
        return new Evaluation(totalFitness / (double) seeds.length,
                totalBricksDestroyed / (double) seeds.length,
                totalTargetBricksHit / (double) seeds.length,
                totalLivesLost / (double) seeds.length,
                totalBoardClearedPercent / seeds.length,
                totalTargetHitRate / seeds.length,
                totalBoardClears / (double) seeds.length, actionCounts, totalActions);
    }

    static double calculateFitness(double boardProgress, double targetHitProgress,
                                   double targetHitRate, int paddleReturns,
                                   boolean won, int livesLost) {
        return BOARD_PROGRESS_WEIGHT * boardProgress
                + TARGET_HIT_PROGRESS_WEIGHT * targetHitProgress
                + TARGET_HIT_RATE_WEIGHT * targetHitRate
                + Math.min(PADDLE_RETURN_REWARD * paddleReturns, MAX_PADDLE_RETURN_REWARD)
                + (won ? BOARD_WIN_BONUS : 0)
                - LIFE_LOSS_PENALTY * livesLost;
    }

    private static long[] createSeeds(long firstSeed, int count) {
        long[] seeds = new long[count];
        for (int i = 0; i < count; i++) {
            seeds[i] = firstSeed + i;
        }
        return seeds;
    }

    private static final class Evaluation {
        private final double fitness;
        private final double averageBricksDestroyed;
        private final double averageTargetBricksHit;
        private final double averageLivesLost;
        private final double averageBoardClearedPercent;
        private final double targetHitRate;
        private final double boardClearRate;
        private final long[] actionCounts;
        private final long totalActions;

        private Evaluation(double fitness, double averageBricksDestroyed,
                           double averageTargetBricksHit, double averageLivesLost,
                           double averageBoardClearedPercent, double targetHitRate,
                           double boardClearRate,
                           long[] actionCounts, long totalActions) {
            this.fitness = fitness;
            this.averageBricksDestroyed = averageBricksDestroyed;
            this.averageTargetBricksHit = averageTargetBricksHit;
            this.averageLivesLost = averageLivesLost;
            this.averageBoardClearedPercent = averageBoardClearedPercent;
            this.targetHitRate = targetHitRate;
            this.boardClearRate = boardClearRate;
            this.actionCounts = actionCounts;
            this.totalActions = totalActions;
        }

        private String actionDistribution() {
            return String.format("actions L/R/S %.1f%%/%.1f%%/%.1f%%",
                    percentage(PaddleAI.Action.LEFT), percentage(PaddleAI.Action.RIGHT),
                    percentage(PaddleAI.Action.STAY));
        }

        private double percentage(PaddleAI.Action action) {
            return totalActions == 0 ? 0
                    : 100.0 * actionCounts[action.ordinal()] / totalActions;
        }
    }

    private List<Genome> breedNextGeneration(List<Genome> rankedPopulation) {
        List<Genome> nextGeneration = new ArrayList<>(populationSize);
        int eliteCount = Math.min(ELITE_COUNT, populationSize);
        for (int i = 0; i < eliteCount; i++) {
            nextGeneration.add(rankedPopulation.get(i).copy());
        }
        while (nextGeneration.size() < populationSize) {
            Genome firstParent = tournamentSelect(rankedPopulation);
            Genome secondParent = tournamentSelect(rankedPopulation);
            nextGeneration.add(mutate(crossover(firstParent, secondParent)));
        }
        return nextGeneration;
    }

    private Genome tournamentSelect(List<Genome> population) {
        Genome best = null;
        for (int i = 0; i < TOURNAMENT_SIZE; i++) {
            Genome candidate = population.get(random.nextInt(population.size()));
            if (best == null || candidate.fitness > best.fitness) {
                best = candidate;
            }
        }
        return best;
    }

    private Genome crossover(Genome first, Genome second) {
        double[] childWeights = new double[first.weights.length];
        for (int i = 0; i < childWeights.length; i++) {
            childWeights[i] = random.nextBoolean() ? first.weights[i] : second.weights[i];
        }
        return new Genome(childWeights);
    }

    private Genome mutate(Genome genome) {
        for (int i = 0; i < genome.weights.length; i++) {
            if (random.nextDouble() < MUTATION_RATE) {
                genome.weights[i] += random.nextGaussian() * MUTATION_STRENGTH;
            }
        }
        return genome;
    }

    private static final class Genome {
        private final double[] weights;
        private double fitness;

        private Genome(double[] weights) {
            this.weights = weights;
        }

        private Genome copy() {
            Genome copy = new Genome(Arrays.copyOf(weights, weights.length));
            copy.fitness = fitness;
            return copy;
        }
    }
}

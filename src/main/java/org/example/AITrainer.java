package org.example;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

final class AITrainer {
    private static final int POPULATION_SIZE = 1_000;
    private static final int GENERATIONS = 60;
    private static final int ELITE_COUNT = 20;
    private static final int TOURNAMENT_SIZE = 5;
    private static final int MAX_STEPS_PER_GAME = 25_000;
    private static final double MUTATION_RATE = 0.08;
    private static final double MUTATION_STRENGTH = 0.25;
    private static final long RANDOM_SEED = 0xB81C_BEA4L;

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
        List<Genome> population = createPopulation();
        Genome bestOverall = null;

        for (int generation = 0; generation < generations; generation++) {
            long gameSeed = RANDOM_SEED + generation;
            for (Genome genome : population) {
                genome.fitness = evaluate(genome, gameSeed);
            }
            population.sort(Comparator.comparingInt((Genome genome) -> genome.fitness).reversed());

            Genome generationBest = population.get(0);
            if (bestOverall == null || generationBest.fitness > bestOverall.fitness) {
                bestOverall = generationBest.copy();
            }
            System.out.printf("Generation %d/%d: best fitness %d (overall %d)%n",
                    generation + 1, generations, generationBest.fitness, bestOverall.fitness);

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

    private int evaluate(Genome genome, long seed) {
        paddleAI.setWeights(genome.weights);
        GameModel model = new GameModel(new Random(seed));
        for (int step = 0; step < MAX_STEPS_PER_GAME; step++) {
            if (model.getState() != GameState.RUNNING
                    || model.getConsecutivePaddleHits() >= GameConfig.MAX_SCORED_PADDLE_HITS) {
                break;
            }

            PaddleAI.Action action = paddleAI.chooseAction(model);
            model.update(action == PaddleAI.Action.LEFT, action == PaddleAI.Action.RIGHT);
        }
        return model.getScore();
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
        private int fitness;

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

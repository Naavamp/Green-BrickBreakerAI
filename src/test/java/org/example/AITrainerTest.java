package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AITrainerTest {
    @Test
    void fitnessRewardsProgressTargetsSurvivalAndWins() {
        assertEquals(602.5, AITrainer.calculateFitness(0.5, 0.25, 0.25,
                4, true, 1), 0.000001);
        assertTrue(AITrainer.calculateFitness(0.5, 0.5, 0, 0, false, 0)
                > AITrainer.calculateFitness(0.5, 0.25, 0, 0, false, 0));
        assertTrue(AITrainer.calculateFitness(0.5, 0, 0.5, 0, false, 0)
                > AITrainer.calculateFitness(0.5, 0, 0.25, 0, false, 0));
        assertTrue(AITrainer.calculateFitness(0.75, 0, 0, 0, true, 0)
                > AITrainer.calculateFitness(0.75, 0, 0, 0, false, 0));
        assertTrue(AITrainer.calculateFitness(0, 0, 0, 1, false, 0)
                > AITrainer.calculateFitness(0, 0, 0, 0, false, 0));
        assertEquals(AITrainer.calculateFitness(0, 0, 0, 10, false, 0),
                AITrainer.calculateFitness(0, 0, 0, 20, false, 0));
        assertTrue(AITrainer.calculateFitness(0, 0, 0, 0, false, 1)
                < AITrainer.calculateFitness(0, 0, 0, 0, false, 0));
    }
}

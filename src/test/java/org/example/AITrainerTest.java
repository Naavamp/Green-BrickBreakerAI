package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AITrainerTest {
    @Test
    void fitnessRewardsProgressTargetsSurvivalAndWins() {
        assertEquals(1590, AITrainer.calculateFitness(0.5, 0.25, 0.25,
                4, true, 2), 0.000001);
        double oneTargetHit = AITrainer.calculateFitness(0, 1.0 / 25, 0.5,
                0, false, 0);
        double lifeLossCost = -AITrainer.calculateFitness(0, 0, 0, 0, false, 1);
        assertTrue(oneTargetHit < lifeLossCost);
        assertTrue(AITrainer.calculateFitness(0.5, 0.5, 0, 0, false, 0)
                > AITrainer.calculateFitness(0.5, 0.25, 0, 0, false, 0));
        assertTrue(AITrainer.calculateFitness(0.5, 0, 0.5, 0, false, 0)
                > AITrainer.calculateFitness(0.5, 0, 0.25, 0, false, 0));
        double conservativeWin = AITrainer.calculateFitness(1, 0, 0, 0, true, 2);
        double maximumNonWin = AITrainer.calculateFitness(1, 1, 1, 10, false, 0);
        assertTrue(conservativeWin > maximumNonWin);
        assertTrue(AITrainer.calculateFitness(0, 0, 0, 1, false, 0)
                > AITrainer.calculateFitness(0, 0, 0, 0, false, 0));
        assertEquals(AITrainer.calculateFitness(0, 0, 0, 10, false, 0),
                AITrainer.calculateFitness(0, 0, 0, 20, false, 0));
        assertTrue(AITrainer.calculateFitness(0, 0, 0, 0, false, 1)
                < AITrainer.calculateFitness(0, 0, 0, 0, false, 0));
    }
}

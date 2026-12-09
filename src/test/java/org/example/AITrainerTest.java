package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AITrainerTest {
    @Test
    void fitnessRewardsBricksAndPenalizesLostLives() {
        assertEquals(650, AITrainer.calculateFitness(8, 3));
        assertTrue(AITrainer.calculateFitness(3, 1) > AITrainer.calculateFitness(2, 1));
        assertTrue(AITrainer.calculateFitness(2, 2) < AITrainer.calculateFitness(2, 1));
    }
}

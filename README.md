# Brick Breaker

A Java Swing Brick Breaker game with a Neuroph neural-network paddle AI.

## Play

```powershell
.\gradlew.bat run
```

Games use a random 25–50 bricks. The highlighted **AIM** brick is the current
target. Use **Left/Right** to move manually, **A** to toggle the AI, and **R**
to restart. A compatible trained model starts enabled.

## Train

```powershell
.\gradlew.bat trainAI
```

By default, training evolves 500 candidates for 100 generations and saves the
best model to `build/brick-breaker-best.nnet`. Each run starts from scratch.
Candidates are compared on the same 64 training layouts; the final model is
also measured on 40 separate held-out layouts.

The network sees seven normalized, visible positions: current and previous ball
X/Y, paddle center X, and highlighted target center X/Y. It receives no
velocity, calculated angle, or predicted landing point. It chooses Left,
Right, or Stay.

Fitness is computed for each game, then averaged across the 64 training
layouts:

| Fitness component | Reward |
|---|---:|
| Bricks destroyed ÷ starting bricks | Up to +100 |
| Target bricks hit ÷ starting bricks | Up to +700 |
| Target hits ÷ target selections | Up to +100 |
| Successful paddle returns | +10 each, capped at +100 |
| Clear the board | +1,500 |
| Lose a life | −100 each |

Fitness ranks agents during training; it is not a network input. Held-out
results are diagnostic and do not affect which model is saved.

To run a smaller experiment or save elsewhere:

```powershell
.\gradlew.bat trainAI --args="--population 250 --generations 20 --output build\test-agent.nnet"
```

## Video

**Aiming demo:**
<!-- Replace this note with a video embed using the uploaded GitHub attachment URL. -->

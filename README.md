# Brick Breaker

A small, keyboard-controlled Brick Breaker desktop game built with Java Swing.
It also includes a Neuroph neural-network agent trained with a genetic algorithm.

## Run

On Windows, run:

```powershell
.\gradlew.bat run
```

The paddle starts in a random position and the ball launches immediately at a
random angle. Use the left and right arrow keys to move the paddle and R to
restart. Clear all the bricks to win; you have three lives.

## Train the AI

Run the genetic algorithm with 1,000 neural networks per generation for 60
generations:

```powershell
.\gradlew.bat trainAI
```

The network uses the ball's x/y position, paddle's x/y position, and ball's
x/y velocity as inputs. Its three outputs select left, right, or stay. Fitness
is 100 points per brick and 10 points per paddle hit. Training episodes end
after five consecutive paddle hits without a brick hit; hitting a brick resets
that consecutive-hit count. The best network is saved to
`build/brick-breaker-best.nnet`.

Run the game and press **A** to toggle the trained agent; press **A** again to
return to manual control. For a shorter training run, the task accepts
`--population`, `--generations`, and `--output` arguments, for example:

```powershell
.\gradlew.bat trainAI --args="--population 25 --generations 2"
```

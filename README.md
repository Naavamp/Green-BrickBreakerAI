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

Run the genetic algorithm with 1,000 neural networks per generation for 100
generations:

```powershell
.\gradlew.bat trainAI
```
Run the game and press **A** to toggle the trained agent; press **A** again to
return to manual control. For a shorter training run, the task accepts
`--population`, `--generations`, and `--output` arguments, for example:

```powershell
.\gradlew.bat trainAI --args="--population 25 --generations 2"
```

The network uses the ball's x/y position, paddle's x/y position, ball's x/y
velocity, and the predicted ball landing offset from the paddle as inputs. Its
three outputs select left, right, or stay. Fitness
is 100 points per brick destroyed, minus 50 points per lost life. Paddle hits
and hit zones do not directly increase training fitness. Each episode runs
until the game is won, lost, or reaches 25,000 steps. Every network is evaluated
on the same eight fixed training setups, so candidates within a generation are
compared fairly. After training, the best network is also measured on 20
separate held-out setups; this score is diagnostic and does not affect which
network is saved to `build/brick-breaker-best.nnet`. Generation logs include
average bricks destroyed, lives lost, and the LEFT/RIGHT/STAY action
distribution to help spot collapsed policies.

## AI gameplay videos

Replace each placeholder with a link to an MP4 or WebM uploaded to GitHub.

### Trained agent

**Win**

 <video src="https://github.com/user-attachments/assets/8c323beb-6610-4bc9-996b-5330e3257d13" controls width="640"></video>

**Playing**

<video src="https://github.com/user-attachments/assets/0f65432a-ca3c-466d-b47a-2ae41acef70a" controls width="640"></video>
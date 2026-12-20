# Brick Breaker

A small, keyboard-controlled Brick Breaker desktop game built with Java Swing.
It also includes a Neuroph neural-network agent trained with a genetic algorithm.

## Run

On Windows, run:

```powershell
.\gradlew.bat run
```

Each game randomly selects 25–50 bricks from the standard 50 grid positions.
The nearest directly reachable remaining brick from the ball's next paddle
return is outlined and marked **AIM**; if none is reachable, it falls back to
the nearest brick. Hitting the target awards a bonus and selects a new target.
Use the left and right arrow keys to move manually, **A** to toggle the trained
AI, and **R** to restart. If a compatible trained model exists, the AI starts
enabled.

## Train the AI

Run the genetic algorithm with 500 randomly initialized networks per
generation for 60 generations by default:

```powershell
.\gradlew.bat trainAI
```

Training starts from scratch on each run; it does not load the previous saved
agent. The network receives seven normalized position inputs: current and
previous ball X/Y positions, paddle center X, and highlighted target center X/Y.
It receives no computed angle, velocity, or predicted landing point; it must
learn the aiming relationship from observed positions. It chooses left, right,
or stay. All training and gameplay rounds use a random 25–50 brick subset of
the standard grid.
Fitness is calculated per game from the fraction of bricks destroyed (up to
100 points), target bricks hit relative to the starting board (up to 700),
target-hit accuracy (up to 100), up to 100 points for successful paddle
returns, a 1,500-point board-clear bonus, and a 100-point penalty per lost life.
The win bonus makes clearing the board outrank a non-winning episode, while the
stronger target rewards favor hitting more highlighted bricks accurately.
The extra target-progress reward for a single hit remains below the life-loss
penalty. Paddle-return reward is capped so surviving without making progress
cannot dominate the objective. Fitness is used only to rank agents during
training, not as a network input. Episodes run until the game is won, lost, or
reaches 25,000 steps.

Every network is evaluated on the same 64 fixed training setups, giving the
genetic algorithm more board layouts and opening states to learn from. The
default population and generation counts reduce total evaluation work to one
quarter of the earlier 1,000-by-100 configuration while preserving all 64
scenarios. The
best network is also evaluated on 40 separate held-out setups; this score is
diagnostic and does not affect which network is saved to
`build/brick-breaker-best.nnet`. Logs show average bricks destroyed, average
board progress, target-hit rate, win rate, lives lost, and the LEFT/RIGHT/STAY
action distribution.

For a shorter run, set population and generation counts with `--population`
and `--generations`. You can also use `--output` to save to another path:

```powershell
.\gradlew.bat trainAI --args="--population 500 --generations 20"
```

### Train remotely with GitHub Actions

The **Train Brick Breaker AI** workflow runs on a GitHub-hosted Linux runner.
It can be started manually from the Actions tab after the workflow is on the
default branch; the dispatch form defaults to 500 candidates and 50 generations
and lets you adjust both. A push to `trainAItoPlay` starts training only when
the commit message includes `[run-trainer]`, using the same 500-by-50 defaults.
On success, download the `brick-breaker-trained-agent` artifact from the
workflow run; it contains `brick-breaker-best.nnet`.

## AI gameplay videos

The clips below show a win and a gameplay run.

### Trained agent

**Win**

 https://github.com/user-attachments/assets/8c323beb-6610-4bc9-996b-5330e3257d13

**Playing**

<video src="https://github.com/user-attachments/assets/0f65432a-ca3c-466d-b47a-2ae41acef70a" controls width="640"></video>
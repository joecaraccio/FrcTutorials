# Chapter 4: A State Machine

[← Chapter 3](03-Animations.md) · **Chapter 4** · [Chapter 5 →](05-Real-Robot-Logic.md)

> **Before you start:** finish the [Getting Started section](README.md#getting-started-read-this-first-every-tutorial-uses-it)
> and Chapters [2](02-First-Colors.md) and [3](03-Animations.md).
>
> **Finished code for this chapter:** [`checkpoints/chapter4/`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter4/)

So far each button directly picks a pattern. On a real robot, that gets messy fast: *"orange while
intaking, but green if we have a game piece, but flash first, but not while scoring..."*.
A **state machine** keeps this organized.

## Contents

- [4.1 What is a state machine?](#41-what-is-a-state-machine)
- [4.2 Our states and rules](#42-our-states-and-rules)
- [4.3 Step 1: an enum of states (with a pattern each)](#43-step-1-an-enum-of-states-with-a-pattern-each)
- [4.4 Step 2: the state machine class](#44-step-2-the-state-machine-class)
- [4.5 Step 3: run the state machine from the subsystem](#45-step-3-run-the-state-machine-from-the-subsystem)
- [4.6 Step 4: hook it up in RobotContainer](#46-step-4-hook-it-up-in-robotcontainer)
- [4.7 Try it in the simulator](#47-try-it-in-the-simulator)
- [Challenges](#challenges)

---

## 4.1 What is a state machine?

A state machine is something that:

1. Is always in exactly **one state** (like `IDLE` or `INTAKING`).
2. Has **rules** for moving to another state (*"if we're `INTAKING` and the sensor sees a game piece, go to `GOT_GAME_PIECE`"*).
3. Only checks the rules for the state it's **in right now**.

You already know one: a traffic light. It's `GREEN`, then after a while it goes to `YELLOW`, then
`RED`, then back to `GREEN`. It can never go straight from `RED` to `YELLOW`, because there's no rule for that.

Why it's great for LEDs:

- Every state has **one** LED pattern, so the LEDs always match what the robot is doing.
- Each rule is small and easy to read.
- States can **remember** things, like *when* they started (so we can flash for exactly 1 second).

## 4.2 Our states and rules

We'll pretend our robot has an intake and a game piece sensor:

![State machine diagram: IDLE, INTAKING, GOT_GAME_PIECE, HAS_GAME_PIECE, SCORING with arrows](images/diagram-state-machine.svg)

| State | LEDs | Leaves when... |
|---|---|---|
| `IDLE` | dim white | **A** held → `INTAKING`; got a piece → `GOT_GAME_PIECE` |
| `INTAKING` | orange blink | got a piece → `GOT_GAME_PIECE`; **A** released → `IDLE` |
| `GOT_GAME_PIECE` | fast green flash | **1 second** passed → `HAS_GAME_PIECE`; piece gone → `IDLE` |
| `HAS_GAME_PIECE` | solid green | **X** held → `SCORING`; piece gone → `IDLE` |
| `SCORING` | white comet | **X** released (piece is gone) → `IDLE` |

The `GOT_GAME_PIECE` flash is a real driver favorite: the flash catches their eye at the exact moment
the robot grabs something, then it settles to solid green.

## 4.3 Step 1: an enum of states (with a pattern each)

Create a new folder `led` next to `subsystems` (right-click `robot` → **New Folder**), and in it a file
`LEDState.java`:

```java
package frc.robot.led;

import static edu.wpi.first.units.Units.MetersPerSecond;
import static edu.wpi.first.units.Units.Percent;
import static edu.wpi.first.units.Units.Seconds;

import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.LEDPattern.GradientType;
import edu.wpi.first.wpilibj.util.Color;
import frc.robot.Constants.LEDConstants;

/** The states our LEDs can be in, and the pattern for each. */
public enum LEDState {
  /** Nothing happening. Dim white. */
  IDLE(LEDPattern.solid(Color.kWhite).atBrightness(Percent.of(30))),

  /** The intake is running. Orange blink. */
  INTAKING(LEDPattern.solid(Color.kOrange).blink(Seconds.of(0.15))),

  /** We JUST got a game piece. Fast green flash. */
  GOT_GAME_PIECE(LEDPattern.solid(Color.kLime).blink(Seconds.of(0.05))),

  /** We are holding a game piece. Solid green. */
  HAS_GAME_PIECE(LEDPattern.solid(Color.kLime)),

  /** Scoring! A white "comet" scrolling down the strip. */
  SCORING(
      LEDPattern.gradient(GradientType.kDiscontinuous, Color.kWhite, Color.kBlack)
          .scrollAtAbsoluteSpeed(MetersPerSecond.of(2), LEDConstants.kLedSpacing));

  /** The pattern to show while in this state. */
  public final LEDPattern pattern;

  // An enum's constructor runs once for each state listed above.
  LEDState(LEDPattern pattern) {
    this.pattern = pattern;
  }
}
```

This is a "fancy" enum: each value carries data (its pattern). Now `LEDState.INTAKING.pattern` is the
orange blink. Want to change a color? There's exactly **one** place to do it.

## 4.4 Step 2: the state machine class

Create `led/LEDStateMachine.java`. This class has **no** WPILib hardware in it. It only decides.
That makes it easy to understand and (in Chapter 5) easy to test.

```java
package frc.robot.led;

import edu.wpi.first.wpilibj.Timer;

/** A state machine: remembers the current state, and checks the rules for leaving it. */
public class LEDStateMachine {
  /** How long to flash after picking up a game piece. */
  public static final double kGotGamePieceFlashSeconds = 1.0;

  private LEDState m_state = LEDState.IDLE;   // where we are now
  private double m_stateStartTime = 0.0;      // when we got here (seconds)

  /**
   * Checks the rules and moves to a new state if needed. Call every 20ms.
   *
   * @param intaking is the intake button held?
   * @param hasGamePiece is there a game piece in the robot?
   * @param scoring is the score button held?
   * @return the (possibly new) current state
   */
  public LEDState update(boolean intaking, boolean hasGamePiece, boolean scoring) {
    double now = Timer.getFPGATimestamp();      // the robot clock, in seconds
    double timeInState = now - m_stateStartTime;

    // A switch picks which block runs based on the CURRENT state.
    // Each block answers one question: "from HERE, where should I go next?"
    // "yield" means "this is the answer".
    LEDState next =
        switch (m_state) {
          case IDLE -> {
            if (hasGamePiece) {
              yield LEDState.GOT_GAME_PIECE;
            } else if (intaking) {
              yield LEDState.INTAKING;
            }
            yield LEDState.IDLE;                // no rule matched: stay
          }
          case INTAKING -> {
            if (hasGamePiece) {
              yield LEDState.GOT_GAME_PIECE;
            } else if (!intaking) {
              yield LEDState.IDLE;
            }
            yield LEDState.INTAKING;
          }
          case GOT_GAME_PIECE -> {
            if (!hasGamePiece) {
              yield LEDState.IDLE;
            } else if (timeInState >= kGotGamePieceFlashSeconds) {
              yield LEDState.HAS_GAME_PIECE;    // a TIMED rule!
            }
            yield LEDState.GOT_GAME_PIECE;
          }
          case HAS_GAME_PIECE -> {
            if (!hasGamePiece) {
              yield LEDState.IDLE;
            } else if (scoring) {
              yield LEDState.SCORING;
            }
            yield LEDState.HAS_GAME_PIECE;
          }
          case SCORING -> {
            if (!scoring || !hasGamePiece) {
              yield LEDState.IDLE;
            }
            yield LEDState.SCORING;
          }
        };

    // If the state changed, remember when it happened (and print it, for debugging).
    if (next != m_state) {
      System.out.println("LED state: " + m_state + " -> " + next);
      m_state = next;
      m_stateStartTime = now;
    }
    return m_state;
  }

  /** @return the current state */
  public LEDState getState() {
    return m_state;
  }
}
```

Read through it once with the diagram open. Each `case` block matches the arrows leaving that bubble.

> **Why "`!`"?** `!intaking` means "NOT intaking", so `if (!intaking)` is true when the button is
> **not** held.

## 4.5 Step 3: run the state machine from the subsystem

The subsystem owns a state machine, and gets a command that, every loop, updates it and shows the
current state's pattern. Add to `LEDSubsystem`:

```java
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import frc.robot.led.LEDState;
import frc.robot.led.LEDStateMachine;
import java.util.function.BooleanSupplier;
```

```java
  // The "brain" that decides which state we're in. (A field, next to m_buffer.)
  private final LEDStateMachine m_stateMachine = new LEDStateMachine();

  /** Runs the state machine every loop and shows the current state's pattern. */
  public Command runStateMachine(
      BooleanSupplier intaking, BooleanSupplier hasGamePiece, BooleanSupplier scoring) {
    return run(() -> {
          LEDState state =
              m_stateMachine.update(
                  intaking.getAsBoolean(), hasGamePiece.getAsBoolean(), scoring.getAsBoolean());
          state.pattern.applyTo(m_buffer);
        })
        .ignoringDisable(true)
        .withName("LED State Machine");
  }
```

and show the state on the dashboard by adding one line to `periodic()`:

```java
  @Override
  public void periodic() {
    m_led.setData(m_buffer);
    SmartDashboard.putString("LED State", m_stateMachine.getState().name());   // NEW
  }
```

A `BooleanSupplier` is "something you can ask for true/false, again and again". We pass suppliers (not
plain `boolean`s) because the command needs **fresh** answers every 20ms, not the value from when the
robot started.

## 4.6 Step 4: hook it up in RobotContainer

We don't have a real sensor, so we'll fake one with a `boolean` field that the **B** button toggles.

```java
  // Pretend game piece sensor. On a real robot: a beam break, limit switch, distance sensor...
  private boolean m_hasGamePiece = false;
```

In `configureBindings()` (remove the old LED default command and chooser from Chapter 3 first):

```java
    // B: toggle the pretend game piece sensor.
    m_driverController.b().onTrue(Commands.runOnce(() -> m_hasGamePiece = !m_hasGamePiece));

    // Letting go of X after scoring means the game piece is gone.
    m_driverController.x().onFalse(Commands.runOnce(() -> m_hasGamePiece = false));

    m_leds.setDefaultCommand(
        m_leds.runStateMachine(
            m_driverController.a(),   // Trigger objects are also BooleanSuppliers!
            () -> m_hasGamePiece,
            m_driverController.x()));
```

(`Commands` is `edu.wpi.first.wpilibj2.command.Commands`. `Commands.runOnce(...)` makes a command that
runs its code once and ends.)

> **On a real robot** you'd replace `() -> m_hasGamePiece` with your sensor, for example
> `() -> !m_beamBreak.get()` (a `DigitalInput` beam break reads `false` when blocked), and `A`/`X`
> with whatever your intake and shooter commands use.

## 4.7 Try it in the simulator

Build and simulate, open **Hardware → Addressable LEDs**, plug in the keyboard, set the robot to
**Teleoperated**, and click the simulator window. Then:

| Do this | Xbox | State | LEDs (recorded in the simulator) |
|---|---|---|---|
| Nothing | | `IDLE` | ![dim white](images/ch4-idle-strip.png) |
| Hold `Z` | A | `INTAKING` | ![orange](images/ch4-intaking-strip.png) |
| Still holding `Z`, tap `X` | B (sensor sees piece) | `GOT_GAME_PIECE` | ![green flash](images/ch4-got-game-piece-strip.png) |
| Let go, wait 1 second | | `HAS_GAME_PIECE` | ![solid green](images/ch4-has-game-piece-strip.png) |
| Hold `C` | X | `SCORING` | ![white comet](images/ch4-scoring-strip.png) |
| Let go of `C` | | `IDLE` | ![dim white](images/ch4-back-to-idle-strip.png) |

The VS Code terminal prints every change, which is a great way to debug:

```text
LED state: IDLE -> INTAKING
LED state: INTAKING -> GOT_GAME_PIECE
LED state: GOT_GAME_PIECE -> HAS_GAME_PIECE
LED state: HAS_GAME_PIECE -> SCORING
LED state: SCORING -> IDLE
```

You can also watch **LED State** in the simulator's **NetworkTables** window → **SmartDashboard**.

✅ **Checkpoint:** compare with the files in [`checkpoints/chapter4/`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter4/).

---

## Challenges

1. Add a state `EJECTING` (purple blink) that you enter from `HAS_GAME_PIECE` while **Y** (`V` key) is held.
   Remember: add it to the enum, add a `case`, and add a rule to get *into* it.
2. Make `SCORING` last exactly 0.5 seconds after X is released, then go to `IDLE`. (Hint: you already
   have `timeInState`.)
3. Draw the state diagram for your team's actual robot on paper. What states would its LEDs need?

---

[← Chapter 3](03-Animations.md) · **Chapter 4** · [Chapter 5: Real robot logic →](05-Real-Robot-Logic.md)

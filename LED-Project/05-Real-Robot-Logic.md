# Chapter 5: Real Robot Logic (FMS, Alliance Color, Match Time)

[← Chapter 4](04-State-Machine.md) · **Chapter 5** · [Chapter 6 →](06-Cheat-Sheet-and-Next-Steps.md)

> **Before you start:** finish the [Getting Started section](README.md#getting-started-read-this-first-every-tutorial-uses-it)
> and [Chapter 4](04-State-Machine.md).
>
> **Finished code for this chapter = the finished project:** [`RobotContainer.java`](LedTutorial/src/main/java/frc/robot/RobotContainer.java),
> [`LEDSubsystem.java`](LedTutorial/src/main/java/frc/robot/subsystems/LEDSubsystem.java),
> [`led/`](LedTutorial/src/main/java/frc/robot/led/), and the tests in
> [`LEDStateMachineTest.java`](LedTutorial/src/test/java/frc/robot/led/LEDStateMachineTest.java).

Real competition robots use LEDs to tell drivers and the pit crew what's going on:
*"we're on the red alliance"*, *"the Driver Station isn't connected"*, *"20 seconds left, go climb!"*.
In this chapter the LEDs react to the **match itself**.

## Contents

- [5.1 What the robot knows about the match](#51-what-the-robot-knows-about-the-match)
- [5.2 The plan: two layers](#52-the-plan-two-layers)
- [5.3 Step 1: a snapshot of the robot](#53-step-1-a-snapshot-of-the-robot)
- [5.4 Step 2: more states](#54-step-2-more-states)
- [5.5 Step 3: add the override layer to the state machine](#55-step-3-add-the-override-layer-to-the-state-machine)
- [5.6 Step 4: update the subsystem and RobotContainer](#56-step-4-update-the-subsystem-and-robotcontainer)
- [5.7 Try every state in the simulator](#57-try-every-state-in-the-simulator)
- [5.8 Unit tests: check the logic without a robot](#58-unit-tests-check-the-logic-without-a-robot)
- [5.9 Putting it on a real robot](#59-putting-it-on-a-real-robot)
- [Challenges](#challenges)

---

## 5.1 What the robot knows about the match

The [`DriverStation`](https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/DriverStation.html)
class tells your code about the Driver Station and the **FMS** (Field Management System, the computer
that runs real matches). All of these are `static`, so you call them on the class itself:

| Method | Gives you | Notes |
|---|---|---|
| `DriverStation.isDSAttached()` | `true` if a Driver Station is connected | If false, nobody can control the robot |
| `DriverStation.isEStopped()` | `true` if emergency stopped | The robot is done for this match |
| `DriverStation.isEnabled()` / `isDisabled()` | Is the robot allowed to move? | |
| `DriverStation.isAutonomous()` / `isTeleop()` | Which part of the match | |
| `DriverStation.isFMSAttached()` | `true` on a real competition field | |
| `DriverStation.getAlliance()` | `Optional<Alliance>`: `Red`, `Blue`, or **empty** | Empty until the DS sends it. Always check! |
| `DriverStation.getMatchTime()` | Seconds left in **this period** (auto or teleop) | **`-1` when unknown!** See below |

**About `getMatchTime()`** (straight from the WPILib docs):

- On a real field it counts down in whole seconds.
- In the Driver Station's **Practice** mode it counts down (with decimals).
- In plain **Teleoperated**/**Autonomous** mode on the Driver Station it returns **`-1`**.
- It's approximate, so don't use it for anything that *must* happen before the buzzer.

So `if (matchTime <= 20)` alone is a **bug**: `-1` is less than 20, so the endgame warning would show
the whole time you practice! Always check `matchTime >= 0` too.

**About `Optional`:** an `Optional<Alliance>` is a box that might be empty. Check before opening it:

```java
Optional<Alliance> alliance = DriverStation.getAlliance();
if (alliance.isPresent() && alliance.get() == Alliance.Red) {
    // we're red
}
```

## 5.2 The plan: two layers

![Priority table: E-stop, no DS, disabled, autonomous, final countdown, endgame, then the game piece state machine](images/diagram-priority.svg)

- **Layer 1** is your Chapter 4 game piece state machine. We keep it exactly as it is.
- **Layer 2** is a list of **overrides**, checked from most to least important. The **first** one that
  matches wins and covers up layer 1. If none match, layer 1 shows.

Layer 1 keeps running even while it's covered up. So if you grab a game piece during the endgame
warning, the LEDs still know you have it once the warning is over.

## 5.3 Step 1: a snapshot of the robot

Instead of the state machine calling `DriverStation` itself, we'll collect everything into one
**snapshot** and hand it over. That way unit tests can hand it *fake* snapshots
(*"red alliance, teleop, 3 seconds left"*) without a real robot.

Create `led/RobotSnapshot.java`:

```java
package frc.robot.led;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.DriverStation.Alliance;
import java.util.Optional;

/**
 * A "photo" of everything the LEDs care about, taken at one instant.
 *
 * <p>A record is a short way to write a class that just holds data. Java writes the constructor and
 * the getters (snapshot.enabled(), snapshot.alliance(), ...) for us.
 */
public record RobotSnapshot(
    boolean dsAttached,
    boolean eStopped,
    boolean enabled,
    boolean autonomous,
    Optional<Alliance> alliance,
    double matchTime,
    boolean fmsAttached,
    boolean intaking,
    boolean hasGamePiece,
    boolean scoring) {

  /** Builds a snapshot from the real Driver Station plus our own robot information. */
  public static RobotSnapshot fromDriverStation(
      double matchTime, boolean intaking, boolean hasGamePiece, boolean scoring) {
    return new RobotSnapshot(
        DriverStation.isDSAttached(),
        DriverStation.isEStopped(),
        DriverStation.isEnabled(),
        DriverStation.isAutonomous(),
        DriverStation.getAlliance(),
        matchTime,
        DriverStation.isFMSAttached(),
        intaking,
        hasGamePiece,
        scoring);
  }
}
```

## 5.4 Step 2: more states

Add the new states to `LEDState.java`. Keep the five from Chapter 4. Here's the full enum
([full file with comments](LedTutorial/src/main/java/frc/robot/led/LEDState.java)):

```java
public enum LEDState {
  // ----- Safety / connection -----
  ESTOPPED(LEDPattern.solid(Color.kRed).blink(Seconds.of(0.1))),
  NO_DRIVER_STATION(LEDPattern.solid(Color.kOrange).blink(Seconds.of(0.5))),

  // ----- Disabled -----
  DISABLED_NO_ALLIANCE(
      LEDPattern.rainbow(255, 128)
          .scrollAtAbsoluteSpeed(MetersPerSecond.of(0.5), LEDConstants.kLedSpacing)),
  DISABLED_RED(LEDPattern.solid(Color.kRed).breathe(Seconds.of(2))),
  DISABLED_BLUE(LEDPattern.solid(Color.kBlue).breathe(Seconds.of(2))),

  // ----- Match timing -----
  AUTONOMOUS(
      LEDPattern.gradient(GradientType.kContinuous, Color.kPurple, Color.kGold)
          .scrollAtAbsoluteSpeed(MetersPerSecond.of(1), LEDConstants.kLedSpacing)),
  ENDGAME_WARNING(LEDPattern.solid(Color.kYellow).blink(Seconds.of(0.25))),
  FINAL_COUNTDOWN(LEDPattern.solid(Color.kWhite).blink(Seconds.of(0.05))),

  // ----- Game piece states (the Chapter 4 state machine, unchanged) -----
  INTAKING(...), GOT_GAME_PIECE(...), HAS_GAME_PIECE(...), SCORING(...),

  // ----- Plain teleop -----
  TELEOP_RED(LEDPattern.solid(Color.kRed).atBrightness(Percent.of(50))),
  TELEOP_BLUE(LEDPattern.solid(Color.kBlue).atBrightness(Percent.of(50))),
  IDLE(LEDPattern.solid(Color.kWhite).atBrightness(Percent.of(30)));  // teleop, no alliance known

  ...
}
```

Also add the two time limits to `LEDConstants` so they're easy to tune:

```java
    /** When this many seconds (or fewer) remain in teleop, start the endgame warning. */
    public static final double kEndgameWarningSeconds = 20.0;

    /** When this many seconds (or fewer) remain, flash the "hurry up!" countdown. */
    public static final double kFinalCountdownSeconds = 5.0;
```

## 5.5 Step 3: add the override layer to the state machine

Open `LEDStateMachine.java`. Three changes ([full file](LedTutorial/src/main/java/frc/robot/led/LEDStateMachine.java)):

**a) Rename** the Chapter 4 field `m_state` to `m_gamePieceState` (that's layer 1), turn the Chapter 4
`update(...)` into a private method `updateGamePieceState(RobotSnapshot robot, double nowSeconds)`
(use `robot.intaking()`, `robot.hasGamePiece()`, `robot.scoring()` instead of the old parameters),
and add a field for what's actually shown:

```java
  private LEDState m_gamePieceState = LEDState.IDLE;  // layer 1
  private double m_stateStartTime = 0.0;
  private LEDState m_currentState = LEDState.IDLE;    // what the LEDs show (after layer 2)
```

**b) The new `update`** runs layer 1, then layer 2. Notice there are two versions: one uses the real
clock, the other lets a test **pretend** what time it is:

```java
  public LEDState update(RobotSnapshot robot) {
    return update(robot, Timer.getFPGATimestamp());
  }

  public LEDState update(RobotSnapshot robot, double nowSeconds) {
    // Always keep layer 1 up to date, even when layer 2 is covering it up.
    updateGamePieceState(robot, nowSeconds);

    m_currentState = applyOverrides(robot);
    return m_currentState;
  }
```

**c) Layer 2**, the overrides, from most to least important. The first `return` that runs wins:

```java
  private LEDState applyOverrides(RobotSnapshot robot) {
    // 1. Safety first!
    if (robot.eStopped()) {
      return LEDState.ESTOPPED;
    }

    // 2. No Driver Station = no robot control at all. Tell the humans.
    if (!robot.dsAttached()) {
      return LEDState.NO_DRIVER_STATION;
    }

    // 3. Disabled: show our alliance color (or a rainbow if we don't know it).
    if (!robot.enabled()) {
      if (robot.alliance().isEmpty()) {
        return LEDState.DISABLED_NO_ALLIANCE;
      }
      return robot.alliance().get() == Alliance.Red
          ? LEDState.DISABLED_RED
          : LEDState.DISABLED_BLUE;
    }

    // 4. Autonomous: the drivers can't do anything, so just show we're in auto.
    if (robot.autonomous()) {
      return LEDState.AUTONOMOUS;
    }

    // 5 & 6. Match time. matchTime is -1 when unknown, so check it's >= 0 first!
    double timeLeft = robot.matchTime();
    if (timeLeft >= 0 && timeLeft <= LEDConstants.kFinalCountdownSeconds) {
      return LEDState.FINAL_COUNTDOWN;
    }
    if (timeLeft >= 0 && timeLeft <= LEDConstants.kEndgameWarningSeconds) {
      return LEDState.ENDGAME_WARNING;
    }

    // 7. Nothing more important is happening: show layer 1.
    //    If layer 1 is IDLE and we know our alliance, show the alliance color instead.
    if (m_gamePieceState == LEDState.IDLE && robot.alliance().isPresent()) {
      return robot.alliance().get() == Alliance.Red ? LEDState.TELEOP_RED : LEDState.TELEOP_BLUE;
    }
    return m_gamePieceState;
  }
```

> **`condition ? a : b`** is the *ternary* operator: "if condition, then a, otherwise b". It's a short `if/else`.

> **Why is the order important?** Swap rules 5 and 6 and see what happens: with 3 seconds left,
> `3 <= 20` matches first, so you'd never see the final countdown. **Most specific / most important first.**

Finally, since the `switch` in layer 1 now uses an enum with **more** values than it has `case`s, add a
`default -> LEDState.IDLE;` at the end of the switch. Java requires every possible value to be handled.

## 5.6 Step 4: update the subsystem and RobotContainer

**`LEDSubsystem`**: the command now takes a `Supplier<RobotSnapshot>` (a fresh snapshot every loop):

```java
  public Command runStateMachine(Supplier<RobotSnapshot> snapshotSupplier) {
    return run(() -> {
          LEDState state = m_stateMachine.update(snapshotSupplier.get());
          applyPattern(state.pattern);
        })
        .ignoringDisable(true)
        .withName("LED State Machine");
  }
```

(`applyPattern(pattern)` is just `pattern.applyTo(m_buffer)`. See the
[final LEDSubsystem](LedTutorial/src/main/java/frc/robot/subsystems/LEDSubsystem.java).)

**`RobotContainer`**: a method that takes the snapshot, and the new default command:

```java
  public RobotContainer() {
    configureBindings();

    // The state machine runs whenever no other command is using the LEDs.
    m_leds.setDefaultCommand(m_leds.runStateMachine(this::takeSnapshot));
  }

  /** Gathers everything the LEDs care about. Called every 20ms by the LED state machine. */
  private RobotSnapshot takeSnapshot() {
    RobotSnapshot snapshot =
        RobotSnapshot.fromDriverStation(
            DriverStation.getMatchTime(),
            m_driverController.a().getAsBoolean(),
            m_hasGamePiece,
            m_driverController.x().getAsBoolean());

    // Put some values on the dashboard so we can see what the state machine sees.
    SmartDashboard.putNumber("Match Time", snapshot.matchTime());
    SmartDashboard.putBoolean("Has Game Piece", snapshot.hasGamePiece());
    return snapshot;
  }
```

The B and X bindings from Chapter 4 stay the same. Build it. If it fails, compare with the
[finished RobotContainer](LedTutorial/src/main/java/frc/robot/RobotContainer.java).

## 5.7 Try every state in the simulator

Build and simulate. Open **Hardware → Addressable LEDs**. Everything below was recorded in the simulator.

### The simulator's FMS window

The **FMS** window is your pretend competition field. **You can only edit it while the robot is
Disconnected**, so click **Disconnected** in **Robot State** first, change things, then pick a mode again.

- **Alliance Station:** Red 1, Red 2... Blue 3, or **Invalid** (no alliance).
- **Match Time:** type a number, or press **Teleop** (sets 135 s, a full teleop period) or **Auto**. Once the robot is
  enabled, it counts down.

![The FMS window after pressing the Teleop button: Match Time 135.0](images/fms-after-teleop-button.png)

### Disconnected, disabled and autonomous

| Robot State / FMS | LED state | LEDs |
|---|---|---|
| **Disconnected** | `NO_DRIVER_STATION` | ![orange](images/ch5-no-ds-strip.png) |
| **Disabled**, Red 1 | `DISABLED_RED` (breathing) | ![red](images/ch5-disabled-red-strip.png) |
| **Disabled**, Blue 1 | `DISABLED_BLUE` (breathing) | ![blue](images/ch5-disabled-blue-strip.png) |
| **Disabled**, Invalid | `DISABLED_NO_ALLIANCE` (scrolling rainbow) | ![rainbow](images/ch5-disabled-no-alliance-strip.png) |
| **Autonomous**, Red 1 | `AUTONOMOUS` | ![purple and gold](images/ch5-autonomous-strip.png) |

> **"Why is it blinking orange when I start the simulator?"** The simulator starts **Disconnected**.
> That's the `NO_DRIVER_STATION` state doing its job! Click **Disabled**.

![Full simulator: disconnected, LEDs orange, LED State NO_DRIVER_STATION on the dashboard](images/ch5-no-ds-full.png)

### Teleop and the game piece (layer 1 shows through)

Click **Teleoperated** (Red 1). Use the same keys as Chapter 4:

| Do this | LED state | LEDs |
|---|---|---|
| Nothing | `TELEOP_RED` | ![dim red](images/ch5-teleop-red-strip.png) |
| Hold `Z` (A) | `INTAKING` | ![orange](images/ch5-intaking-strip.png) |
| Tap `X` (B) | `GOT_GAME_PIECE` → `HAS_GAME_PIECE` | ![green](images/ch5-has-game-piece-strip.png) |
| Hold `C` (X) | `SCORING` | ![comet](images/ch5-scoring-strip.png) |
| Let go of `C` | `TELEOP_RED` | ![dim red](images/ch5-after-scoring-strip.png) |

![Full simulator in teleop with a game piece: LEDs green, LED State HAS_GAME_PIECE](images/ch5-has-game-piece-full.png)

### Endgame

1. Click **Disconnected**.
2. In the FMS window, click the **Match Time** box and type `24`, then press **Enter**.

   ![FMS window with Match Time set to 24](images/fms-match-time-24.png)

3. Click **Teleoperated** and watch:

| Time left | LED state | LEDs |
|---|---|---|
| 24 → 21 s | `TELEOP_RED` | ![dim red](images/ch5-teleop-red-strip.png) |
| 20 → 6 s | `ENDGAME_WARNING` (yellow blink) | ![yellow](images/ch5-endgame-strip.png) |
| 5 → 0 s | `FINAL_COUNTDOWN` (white strobe) | ![white](images/ch5-final-countdown-strip.png) |
| Time's up | back to `TELEOP_RED` (match time becomes `-1`) | ![dim red](images/ch5-match-over-strip.png) |

Watch **Match Time** under **SmartDashboard** in the NetworkTables window count down.

## 5.8 Unit tests: check the logic without a robot

Clicking through every situation in the simulator is slow. **Unit tests** are small programs that
check your code automatically in a second. Because `LEDStateMachine` only reads a `RobotSnapshot`, we
can test *any* situation, even "E-stopped with 3 seconds left on the blue alliance".

Create `src/test/java/frc/robot/led/LEDStateMachineTest.java`. Here are a few of the tests
([all of them](LedTutorial/src/test/java/frc/robot/led/LEDStateMachineTest.java)):

```java
package frc.robot.led;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.DriverStation.Alliance;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LEDStateMachineTest {
  private LEDStateMachine m_stateMachine;

  @BeforeAll
  static void startHal() {
    HAL.initialize(500, 0); // LEDPattern talks to the HAL, so start it once before any test.
  }

  @BeforeEach
  void setup() {
    m_stateMachine = new LEDStateMachine(); // a fresh state machine for every test
  }

  /** A teleop-enabled, red-alliance snapshot. */
  private static RobotSnapshot teleop(
      double matchTime, boolean intaking, boolean hasGamePiece, boolean scoring) {
    return new RobotSnapshot(
        true, false, true, false, Optional.of(Alliance.Red), matchTime, true, intaking,
        hasGamePiece, scoring);
  }

  @Test
  void unknownMatchTimeIsNotEndgame() {
    // -1 means "unknown". It is less than 20, but it must NOT trigger the endgame warning!
    assertEquals(LEDState.TELEOP_RED, m_stateMachine.update(teleop(-1, false, false, false), 0));
  }

  @Test
  void endgameAndFinalCountdown() {
    assertEquals(LEDState.ENDGAME_WARNING, m_stateMachine.update(teleop(19.5, false, false, false), 0));
    assertEquals(LEDState.FINAL_COUNTDOWN, m_stateMachine.update(teleop(4.0, false, false, false), 0));
  }

  @Test
  void fullGamePieceCycle() {
    // We pass in pretend times (0.0, 0.1, 0.6...) so we don't have to really wait.
    assertEquals(LEDState.INTAKING, m_stateMachine.update(teleop(100, true, false, false), 0.0));
    assertEquals(LEDState.GOT_GAME_PIECE, m_stateMachine.update(teleop(100, true, true, false), 0.1));
    assertEquals(LEDState.GOT_GAME_PIECE, m_stateMachine.update(teleop(100, false, true, false), 0.6));
    assertEquals(LEDState.HAS_GAME_PIECE, m_stateMachine.update(teleop(100, false, true, false), 1.2));
    assertEquals(LEDState.SCORING, m_stateMachine.update(teleop(100, false, true, true), 2.0));
    assertEquals(LEDState.TELEOP_RED, m_stateMachine.update(teleop(100, false, false, false), 2.5));
  }
}
```

`assertEquals(expected, actual)` says *"these must be the same, or the test fails"*.

**Run the tests:** **Ctrl+Shift+P** → `WPILib: Test Robot Code` (or `./gradlew test` in the terminal).
(Tests need **Enable Desktop Support** from [GS-3](README.md#gs-3-create-a-new-java-robot-project). If you forgot,
change `def includeDesktopSupport = false` to `true` in `build.gradle`.) Success looks like:

```text
LEDStateMachineTest > unknownMatchTimeIsNotEndgame() PASSED
LEDStateMachineTest > endgameAndFinalCountdown() PASSED
LEDStateMachineTest > fullGamePieceCycle() PASSED
...
BUILD SUCCESSFUL
```

**Try breaking it on purpose:** in `applyOverrides`, delete `timeLeft >= 0 &&` from the endgame check
and run the tests again. `unknownMatchTimeIsNotEndgame` fails and tells you exactly what went wrong.
That's the bug from [5.1](#51-what-the-robot-knows-about-the-match), caught before it ever reached a robot.

More: [Unit Testing in WPILib](https://docs.wpilib.org/en/stable/docs/software/wpilib-tools/robot-simulation/unit-testing.html)

## 5.9 Putting it on a real robot

1. Check `LEDConstants`: `kPwmPort` must match where the data wire is plugged in, and `kLength` must
   match your strip. Fix `kLedSpacing` if your strip isn't 60 LEDs/meter.
2. Replace the pretend game piece (`m_hasGamePiece` and the B button) with a real sensor, and the A/X
   buttons with your real intake / score buttons or commands.
3. Connect to the robot and **deploy**: **Ctrl+Shift+P** → `WPILib: Deploy Robot Code`.
   [Deploying guide](https://docs.wpilib.org/en/stable/docs/software/vscode-overview/deploying-robot-code.html)
4. With the real Driver Station:
   - Set the **team alliance** on the DS's setup tab to test `DISABLED_RED` / `DISABLED_BLUE` at home.
   - Use **Practice** mode to see the match time count down and test the endgame warning.

---

## Challenges

1. **Low battery warning:** add a `LOW_BATTERY` state (purple blink) when
   `RobotController.getBatteryVoltage() < 11.5` while disabled. Add a `batteryVoltage` field to
   `RobotSnapshot` and write a unit test for it.
2. **Game-specific message:** some FRC games send information during the match
   (`DriverStation.getGameSpecificMessage()`). Show a color based on the first letter.
3. **Celebrate!** In the last second of auto, show a rainbow for the drive team.
4. **Human player signal:** hold **Y** to make the LEDs flash a color your human player can see from
   across the field. Should it be an override (layer 2) or a game piece state (layer 1)? Why?

---

[← Chapter 4](04-State-Machine.md) · **Chapter 5** · [Chapter 6: Cheat sheet & next steps →](06-Cheat-Sheet-and-Next-Steps.md)

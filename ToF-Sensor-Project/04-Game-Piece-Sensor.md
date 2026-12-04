# Chapter 4: A Real Game Piece Sensor

[← Chapter 3](03-Proximity-Light.md) · **Chapter 4** · [Chapter 5 →](05-Cheat-Sheet-and-Next-Steps.md)

In Tutorial 1 we **faked** the game piece sensor: pressing **B** flipped a `boolean`. Now we have a
real sensor, so the LED state machine will use it instead. Put a game piece in front of the sensor
and the LEDs flash green, then stay green. Take it away and they go back to the alliance color.
No button needed.

You'll also learn about **Triggers**, **debouncing** noisy sensors, build a **distance gauge**, and
write **unit tests**.

> **Finished code for this chapter:** the final project,
> [`RobotContainer.java`](ToFTutorial/src/main/java/frc/robot/RobotContainer.java) and
> [`DistanceSensorSubsystem.java`](ToFTutorial/src/main/java/frc/robot/subsystems/DistanceSensorSubsystem.java).

## Contents

- [4.1 A sensor as a Trigger](#41-a-sensor-as-a-trigger)
- [4.2 Noisy sensors and debouncing](#42-noisy-sensors-and-debouncing)
- [4.3 Replace the fake game piece](#43-replace-the-fake-game-piece)
- [4.4 Try it: the state machine uses the sensor](#44-try-it-the-state-machine-uses-the-sensor)
- [4.5 Bonus: a distance gauge on B](#45-bonus-a-distance-gauge-on-b)
- [4.6 Unit test the math](#46-unit-test-the-math)
- [Check your understanding](#check-your-understanding)

---

## 4.1 A sensor as a Trigger

You've used `m_driverController.y()` to run commands when a button is held. That method returns a
**`Trigger`**: anything that is true or false. A button is one kind of Trigger, but you can make a
Trigger out of **any** true/false question, including a sensor!

Add this to `DistanceSensorSubsystem` (with `import edu.wpi.first.wpilibj2.command.button.Trigger;`):

```java
/**
 * A Trigger that is true while something is closer than the given distance. Triggers can
 * start commands, just like buttons!
 */
public Trigger objectWithin(double thresholdMm) {
  return new Trigger(() -> isObjectWithin(thresholdMm));
}
```

Now you could write `m_distanceSensor.objectWithin(100).onTrue(...)` to run a command the moment a
game piece arrives, exactly like a button press. On a real robot that's how you'd **stop the intake
automatically** when a game piece is in.

## 4.2 Noisy sensors and debouncing

Real sensors are **noisy**. When a game piece is right at the edge of the threshold, or the light is
bad, the reading can jump around: 98, 103, 97, 105... Each jump across 100 flips "has game piece"
between true and false, and the LEDs (or worse, the intake) flicker.

The fix is **debouncing**: only believe a change once it has **stayed** changed for a short time.

```java
.debounce(0.1)   // must be true for 0.1 seconds in a row before the Trigger becomes true
```

```text
raw reading:    ‾‾|_|‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾|_|‾‾‾‾‾‾
after debounce: ______|‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾‾  <- short blips are ignored; real change shows up 0.1s later
```

The cost is a tiny delay (0.1 s). Pick the smallest time that stops the flicker.

## 4.3 Replace the fake game piece

Open `RobotContainer.java`.

**1. Replace the fake variable.** Delete:

```java
private boolean m_hasGamePiece = false;
```

and add a Trigger instead (put it **after** `m_distanceSensor`, because it uses it):

```java
// TUTORIAL 2: the game piece "sensor" is now the Time of Flight sensor instead of a button.
// debounce(0.1) means it must be true for 0.1 seconds in a row before we believe it. That stops
// a single noisy reading from making the LEDs flicker.
private final Trigger m_hasGamePiece =
    m_distanceSensor.objectWithin(DistanceSensorConstants.kGamePieceThresholdMm).debounce(0.1);
```

(Import `edu.wpi.first.wpilibj2.command.button.Trigger`.)

> **Why after?** Java creates fields from top to bottom. If `m_hasGamePiece` came before
> `m_distanceSensor`, the sensor would still be `null` and the robot would crash on startup.

**2. Delete the old bindings** in `configureBindings()` that changed the fake variable:

```java
// DELETE these two: the sensor decides now
m_driverController.b().onTrue(Commands.runOnce(() -> m_hasGamePiece = !m_hasGamePiece));
m_driverController.x().onFalse(Commands.runOnce(() -> m_hasGamePiece = false));
```

**3. Ask the Trigger** in `takeSnapshot()`. Change `m_hasGamePiece` to `m_hasGamePiece.getAsBoolean()`:

```java
RobotSnapshot snapshot =
    RobotSnapshot.fromDriverStation(
        DriverStation.getMatchTime(),
        m_driverController.a().getAsBoolean(),
        m_hasGamePiece.getAsBoolean(),   // <-- the real sensor now!
        m_driverController.x().getAsBoolean());
```

That's it. **The LED state machine didn't change at all.** It only ever asked "is there a game
piece?" and never cared whether the answer came from a button or a laser. This is why we put the
robot's inputs into a `RobotSnapshot` in Tutorial 1: you can swap where the answers come from
without touching the logic.

## 4.4 Try it: the state machine uses the sensor

1. Run the simulator and set the robot to **Teleoperated** (Driver Station: **Robot State → Teleoperated**).
   With **Range (mm)** = `500` you'll see the normal teleop color (dim red, or blue if you're on the blue alliance).
2. Type `60` into **Range (mm)**. After 0.1 s the LEDs **flash green** for a second (got it!),
   then stay **solid green** (holding it).
3. Type `500` again. The LEDs go back to the teleop color.
4. Type `60`, then set **Range Valid** to `false`. The sensor no longer believes the reading, so
   the game piece is gone.

| Range (mm) / Valid | LED state | LEDs |
|---|---|---|
| 500 / true | `TELEOP_RED` | ![dim red](images/tof-teleop-500-strip.png) |
| 60 / true (first second) | `GOT_GAME_PIECE` | ![flashing green](images/tof-got-piece-strip.png) |
| 60 / true (after that) | `HAS_GAME_PIECE` | ![solid green](images/tof-has-piece-strip.png) |
| 60 / **false** | `TELEOP_RED` | ![dim red](images/tof-invalid-strip.png) |

![The simulator: the sensor reads 60mm, Has Game Piece is true, the LEDs are green](images/tof-has-piece-full.png)

![The same reading marked invalid: Has Game Piece is false, the LEDs are back to the teleop color](images/tof-invalid-full.png)

**A** (Z key) still shows the intake animation and **X** (C key) the scoring animation, and the
proximity light from Chapter 3 is still on **Y** (V key).

## 4.5 Bonus: a distance gauge on B

**B** is free now, so let's make a **gauge**: a bar of LEDs that grows as something gets closer,
like a car's parking sensor.

**1.** Add a constant to `DistanceSensorConstants`:

```java
/** The distance gauge shows 0 to this many millimeters. Short mode can see about 1300mm. */
public static final double kGaugeMaxMm = 1000;
```

**2.** Add a "closeness" from 0.0 (far) to 1.0 (touching) to `DistanceSensorSubsystem`
(import `edu.wpi.first.math.MathUtil`):

```java
/** How close is the object, from 0.0 (at or beyond kGaugeMaxMm, or invalid) to 1.0 (touching). */
public double getCloseness() {
  return closeness(m_distanceMm, m_rangeValid, DistanceSensorConstants.kGaugeMaxMm);
}

public static double closeness(double distanceMm, boolean valid, double maxMm) {
  if (!valid) {
    return 0.0;
  }
  return MathUtil.clamp(1.0 - distanceMm / maxMm, 0.0, 1.0);
}
```

`MathUtil.clamp(value, low, high)` keeps a number inside a range: 2000 mm gives `1 - 2 = -1`, which
clamps to `0.0`.

**3.** Bind it in `configureBindings()`. This uses the gradient and the progress mask from
[Tutorial 1, Chapter 3](../LED-Project/03-Animations.md):

```java
// B: distance gauge. A green-to-red bar that grows as things get closer.
LEDPattern gauge =
    LEDPattern.gradient(GradientType.kDiscontinuous, Color.kLime, Color.kYellow, Color.kRed)
        .mask(LEDPattern.progressMaskLayer(m_distanceSensor::getCloseness));
m_driverController.b().whileTrue(m_leds.runPattern(gauge));
```

`progressMaskLayer` asks `getCloseness` every loop, so this pattern animates by itself and can use
the normal `runPattern(LEDPattern)`.

Hold **X** on the keyboard (= **B**) and try different distances:

| Range (mm) | Closeness | Gauge |
|---|---|---|
| 900 | 0.1 | ![a few green LEDs](images/tof-gauge-900-strip.png) |
| 600 | 0.4 | ![about 40% lit](images/tof-gauge-600-strip.png) |
| 300 | 0.7 | ![about 70% lit](images/tof-gauge-300-strip.png) |
| 50 | 0.95 | ![almost the whole bar lit](images/tof-gauge-50-strip.png) |

## 4.6 Unit test the math

We kept `isWithin` and `closeness` **static** and free of hardware, so we can test them in
milliseconds without a robot or simulator. Create
`src/test/java/frc/robot/subsystems/DistanceSensorMathTest.java`:

```java
package frc.robot.subsystems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests for the distance sensor's math. No hardware needed! */
class DistanceSensorMathTest {
  @Test
  void closeValidReadingIsWithin() {
    assertTrue(DistanceSensorSubsystem.isWithin(80, true, 100));
    assertTrue(DistanceSensorSubsystem.isWithin(100, true, 100)); // exactly at the line counts
  }

  @Test
  void farReadingIsNotWithin() {
    assertFalse(DistanceSensorSubsystem.isWithin(250, true, 100));
  }

  @Test
  void invalidReadingIsNeverWithin() {
    // An invalid reading often comes back as a small number. We must NOT believe it!
    assertFalse(DistanceSensorSubsystem.isWithin(0, false, 100));
  }

  @Test
  void closenessGoesFromOneToZero() {
    assertEquals(1.0, DistanceSensorSubsystem.closeness(0, true, 1000), 1e-9);
    assertEquals(0.5, DistanceSensorSubsystem.closeness(500, true, 1000), 1e-9);
    assertEquals(0.0, DistanceSensorSubsystem.closeness(1000, true, 1000), 1e-9);
    assertEquals(0.0, DistanceSensorSubsystem.closeness(4000, true, 1000), 1e-9); // clamped
    assertEquals(0.0, DistanceSensorSubsystem.closeness(50, false, 1000), 1e-9); // invalid
  }
}
```

Run **WPILib: Test Robot Code** (or `./gradlew test`). All tests (these 4 plus the 9 LED state
machine tests from Tutorial 1) should pass.

`1e-9` is the allowed **tolerance**: decimal numbers can be off by a tiny bit, so we accept anything
within 0.000000001.

---

## Check your understanding

1. Why did the LED state machine not need any changes? <details><summary>Answer</summary>It only reads `hasGamePiece` from the `RobotSnapshot`. We changed where that value comes from, not how it's used</details>
2. The reading goes 95, 104, 96 over three loops. Without debouncing, what happens? With `debounce(0.1)`? <details><summary>Answer</summary>Without: "has game piece" flips true/false/true and the LEDs flicker. With: a change has to last 0.1 s (5 loops) before the Trigger believes it</details>
3. Why must `m_hasGamePiece` be declared after `m_distanceSensor`? <details><summary>Answer</summary>Fields are created top to bottom; otherwise the sensor is still `null` when the Trigger is made</details>
4. What does `closeness(2000, true, 1000)` return? <details><summary>Answer</summary>0.0 (1 − 2 = −1, clamped to 0)</details>

---

[← Chapter 3](03-Proximity-Light.md) · **Chapter 4** · [Chapter 5: Troubleshooting, cheat sheet & next steps →](05-Cheat-Sheet-and-Next-Steps.md)

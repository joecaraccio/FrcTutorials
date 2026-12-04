# Chapter 3: Simple Control: a Proximity Light

[← Chapter 2](02-Reading-the-Sensor.md) · **Chapter 3** · [Chapter 4 →](04-Game-Piece-Sensor.md)

Reading a sensor is only half the job. Now the robot will **do something** with the reading: while
you hold **Y**, the LEDs turn **green** if something is very close, **yellow** if it's close, and
**red** if it's far away (or the sensor sees nothing).

This is the basic pattern of almost all robot code: **read a sensor → decide → act.**

> **Finished code for this chapter:** [`checkpoints/chapter3/`](ToFTutorial/src/main/java/frc/robot/checkpoints/chapter3/).

## Contents

- [3.1 Pick the distances](#31-pick-the-distances)
- [3.2 Ask a question: isObjectWithin](#32-ask-a-question-isobjectwithin)
- [3.3 Turn a distance into a color](#33-turn-a-distance-into-a-color)
- [3.4 A pattern that changes every loop](#34-a-pattern-that-changes-every-loop)
- [3.5 Bind it to the Y button](#35-bind-it-to-the-y-button)
- [3.6 Try it](#36-try-it)
- [Check your understanding](#check-your-understanding)

---

## 3.1 Pick the distances

Add two **thresholds** (a "threshold" is the line where the answer changes) to `DistanceSensorConstants`:

```java
/** Anything closer than this (millimeters) counts as "we have a game piece". 100mm = 10cm. */
public static final double kGamePieceThresholdMm = 100;

/** Proximity light: closer than this is "close" (yellow). */
public static final double kCloseThresholdMm = 300;
```

| Distance | Color | Meaning |
|---|---|---|
| 0 – 100 mm | green | a game piece is right there |
| 101 – 300 mm | yellow | something is close |
| more than 300 mm, **or invalid** | red | nothing there |

On a real robot you'd measure these: put a game piece in the intake, read **ToF/Distance (mm)** on
the dashboard, and pick a number a bit bigger than that.

## 3.2 Ask a question: isObjectWithin

Add a method to `DistanceSensorSubsystem` that answers **"is something closer than this?"**:

```java
/** @return true if the reading is valid AND closer than (or equal to) the threshold */
public boolean isObjectWithin(double thresholdMm) {
  return isWithin(m_distanceMm, m_rangeValid, thresholdMm);
}

// ---- Pure math, kept "static" so unit tests can check it without any hardware ----

public static boolean isWithin(double distanceMm, boolean valid, double thresholdMm) {
  return valid && distanceMm <= thresholdMm;
}
```

Two important details:

- **`valid &&`**: an invalid reading is **never** "close". When the sensor can't see anything it
  might report a tiny or random number. Without this check, the robot would think it has a game piece.
- The math is in a separate **`static`** method that only uses its inputs. It doesn't touch the
  sensor, so we can **unit test** it in [Chapter 4](04-Game-Piece-Sensor.md#46-unit-test-the-math).

Let's also show the answer on the dashboard. Add this line to `periodic()`:

```java
SmartDashboard.putBoolean(
    "ToF/Game Piece Close", isObjectWithin(DistanceSensorConstants.kGamePieceThresholdMm));
```

## 3.3 Turn a distance into a color

In `RobotContainer.java`, add three patterns and a method that picks one. This is an
**`if` / `else if` / `else`** chain. Java checks each question **in order** and uses the **first** one
that's true:

```java
private static final LEDPattern kGreen = LEDPattern.solid(Color.kLime);
private static final LEDPattern kYellow = LEDPattern.solid(Color.kYellow);
private static final LEDPattern kRed = LEDPattern.solid(Color.kRed);

/** Picks a color based on how far away the object is. Called every 20ms while Y is held. */
private LEDPattern proximityPattern() {
  if (m_distanceSensor.isObjectWithin(DistanceSensorConstants.kGamePieceThresholdMm)) {
    return kGreen;
  } else if (m_distanceSensor.isObjectWithin(DistanceSensorConstants.kCloseThresholdMm)) {
    return kYellow;
  } else {
    return kRed;
  }
}
```

(Add `import frc.robot.Constants.DistanceSensorConstants;` at the top.)

**Order matters!** 50 mm is within 300 mm too. Because the 100 mm check comes **first**, 50 mm
gives green. If you swapped the two checks, nothing would ever be green.

## 3.4 A pattern that changes every loop

In Tutorial 1, `runPattern(pattern)` took **one** pattern and showed it until the command ended.
Now the pattern must **change** as the distance changes, so we need a version that **asks which
pattern to show** every loop. Add this overload to `LEDSubsystem` (it needs
`import java.util.function.Supplier;`, which is already there from Tutorial 1):

```java
/**
 * Like runPattern(LEDPattern), but asks the supplier which pattern to show every loop.
 * Great for patterns that depend on a sensor.
 */
public Command runPattern(Supplier<LEDPattern> patternSupplier) {
  return run(() -> applyPattern(patternSupplier.get()))
      .ignoringDisable(true)
      .withName("LED Pattern (from supplier)");
}
```

A **`Supplier<LEDPattern>`** is "something you can call to get an `LEDPattern`". You saw the same
idea in Tutorial 1 with `Supplier<RobotSnapshot>`. Two methods with the same name but different
inputs is called **overloading**; Java picks the right one based on what you pass in.

## 3.5 Bind it to the Y button

In `configureBindings()`:

```java
// Y: proximity light. Green = game piece distance, yellow = close, red = far / nothing seen.
m_driverController.y().whileTrue(m_leds.runPattern(this::proximityPattern));
```

`this::proximityPattern` is a **method reference**: it passes the method itself (not its answer
right now), so the LED command can call it again every 20 ms.

`whileTrue` runs the command while Y is held. When you let go, it ends, and the LED state machine
from Tutorial 1 (the **default command**) takes over again.

## 3.6 Try it

1. Run the simulator. Keyboard 0 should be on Joystick[0] (the project's `simgui-ds.json` does it for you).
2. Click the simulator window so it gets your key presses, then hold **V** (= **Y** on the Xbox controller).
3. While holding V, change **Range (mm)** in **Other Devices** (click the box, type, press Enter;
   your keyboard is busy typing, so let go of V, type the number, then hold V again).

| Range (mm) | Range Valid | LEDs while holding Y |
|---|---|---|
| `500` | true | ![All LEDs red](images/tof-prox-far-strip.png) |
| `200` | true | ![All LEDs yellow](images/tof-prox-close-strip.png) |
| `60` | true | ![All LEDs green](images/tof-prox-piece-strip.png) |
| `60` | **false** | red (an invalid reading is never "close") |

![The simulator showing the proximity light](images/tof-prox-full-full.png)

**Experiment:** add a fourth color. For example, make anything closer than 30 mm blue ("too close!").
Where in the `if` chain does the new check have to go?

---

## Check your understanding

1. The distance is 80 mm and valid. Which color, and which line of `proximityPattern` decides it? <details><summary>Answer</summary>Green: the first `if` (80 ≤ 100) is true, so Java never checks the rest</details>
2. Why does `isWithin` check `valid` first? <details><summary>Answer</summary>Invalid readings can be tiny or random numbers. We must not treat them as "close"</details>
3. What's the difference between `runPattern(kRed)` and `runPattern(this::proximityPattern)`? <details><summary>Answer</summary>The first always shows red. The second calls `proximityPattern()` every loop, so the color follows the sensor</details>
4. What happens to the LEDs when you let go of Y? <details><summary>Answer</summary>The `whileTrue` command ends and the default command (the LED state machine) runs again</details>

---

[← Chapter 2](02-Reading-the-Sensor.md) · **Chapter 3** · [Chapter 4: A real game piece sensor →](04-Game-Piece-Sensor.md)

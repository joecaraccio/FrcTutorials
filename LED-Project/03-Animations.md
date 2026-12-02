# Chapter 3: Animations

[← Chapter 2](02-First-Colors.md) · **Chapter 3** · [Chapter 4 →](04-State-Machine.md)

> **Before you start:** finish the [Getting Started section](README.md#getting-started-read-this-first-every-tutorial-uses-it)
> and [Chapter 2](02-First-Colors.md). You need a working `LEDSubsystem`.
>
> **Finished code for this chapter:** [`checkpoints/chapter3/`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter3/)

Solid colors are great, but moving lights are better. WPILib's `LEDPattern` class can blink, breathe,
scroll, make rainbows and gradients, and **combine** all of them. At the end we'll write an
animation by hand so you see how it works inside.

## Contents

- [3.1 How animations work](#31-how-animations-work)
- [3.2 Set up: units and a general "run any pattern" command](#32-set-up-units-and-a-general-run-any-pattern-command)
- [3.3 Pick animations from a dashboard drop-down](#33-pick-animations-from-a-dashboard-drop-down)
- [3.4 The animation gallery](#34-the-animation-gallery)
- [3.5 Combining effects](#35-combining-effects)
- [3.6 A progress bar controlled by a trigger](#36-a-progress-bar-controlled-by-a-trigger)
- [3.7 Write your own animation by hand](#37-write-your-own-animation-by-hand)
- [Challenges](#challenges)

---

## 3.1 How animations work

Remember from [Chapter 1.7](01-LED-Basics.md#17-why-we-update-every-20-milliseconds): our command paints
the buffer **every 20ms**. An animated pattern looks at the **clock** each time it paints:

```text
time 0.00s  -> blink pattern says "ON"   -> paint red
time 0.02s  -> blink pattern says "ON"   -> paint red
...
time 0.50s  -> blink pattern says "OFF"  -> paint black
time 1.00s  -> blink pattern says "ON"   -> paint red
```

So you don't write any timing code. You just keep applying the pattern every loop, which our
`run(...)` commands already do.

**How to read the pictures in this chapter:** each picture is a *time-lapse* recorded from the real
simulator. **Every row is the same 60 LED strip, 0.25 seconds after the row above it.**

## 3.2 Set up: units and a general "run any pattern" command

Animations need **times** ("blink every 0.5 seconds") and **speeds** ("scroll at 1 meter per second").
WPILib uses a **units library** so you can't mix up seconds and milliseconds by accident.
Add these imports to any file that uses times or speeds:

```java
import static edu.wpi.first.units.Units.MetersPerSecond;
import static edu.wpi.first.units.Units.Percent;
import static edu.wpi.first.units.Units.Seconds;
```

Then you can write `Seconds.of(0.5)`, `MetersPerSecond.of(1)` and `Percent.of(25)`.
More: [The Java Units Library](https://docs.wpilib.org/en/stable/docs/software/basic-programming/java-units.html).

Scrolling patterns also need to know **how far apart the LEDs are**. Add this to `LEDConstants`:

```java
import static edu.wpi.first.units.Units.Meters;          // top of Constants.java
import edu.wpi.first.units.measure.Distance;
```

```java
    /** How far apart LEDs are. A "60 LEDs per meter" strip has 1/60 of a meter between LEDs. */
    public static final Distance kLedSpacing = Meters.of(1.0 / 60.0);
```

Next, instead of one command per color, give `LEDSubsystem` **one** command that can show **any** pattern:

```java
  /** Shows a pattern for as long as the command runs. */
  public Command runPattern(LEDPattern pattern) {
    return run(() -> pattern.applyTo(m_buffer)).ignoringDisable(true).withName("LED Pattern");
  }
```

And a second version that asks *"which pattern now?"* every loop. A `Supplier<LEDPattern>` is
"something you can call `.get()` on to get a pattern". We'll plug a dashboard drop-down into it:

```java
import java.util.function.Supplier;
```

```java
  /** Like runPattern, but asks the supplier which pattern to show every loop. */
  public Command runPattern(Supplier<LEDPattern> patternSupplier) {
    return run(() -> patternSupplier.get().applyTo(m_buffer))
        .ignoringDisable(true)
        .withName("LED Pattern (from supplier)");
  }
```

(Two methods with the same name but different inputs is allowed in Java. It's called **overloading**.)

## 3.3 Pick animations from a dashboard drop-down

A `SendableChooser` puts a drop-down menu on the dashboard. It's the same thing teams use to pick
their autonomous routine ([official guide](https://docs.wpilib.org/en/stable/docs/software/dashboards/smartdashboard/choosing-an-autonomous-program-from-smartdashboard.html)).
In `RobotContainer`:

```java
import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
```

```java
  // A drop-down menu that shows up on the dashboard. (Put this with the other fields.)
  private final SendableChooser<LEDPattern> m_animationChooser = new SendableChooser<>();
```

In the constructor (or `configureBindings()`), fill it in and make it the LED default command
(replace the `setDefaultCommand` line from Chapter 2):

```java
    LEDPattern red = LEDPattern.solid(Color.kRed);

    m_animationChooser.setDefaultOption("Solid red", red);
    m_animationChooser.addOption("Blink red", red.blink(Seconds.of(0.5)));
    m_animationChooser.addOption("Breathe red", red.breathe(Seconds.of(2)));
    // ...add the rest from the gallery below...
    SmartDashboard.putData("LED Animation", m_animationChooser);

    // Default: show whatever the drop-down says.
    m_leds.setDefaultCommand(m_leds.runPattern(m_animationChooser::getSelected));
```

`m_animationChooser::getSelected` is a **method reference**. It means "call `getSelected()` on the
chooser whenever you need a value", which is exactly what a `Supplier` wants.

**Open the drop-down in the simulator:** **NetworkTables** menu → **SmartDashboard** → **LED Animation**.

![The NetworkTables menu in the simulator showing SmartDashboard, LED Animation, String Chooser](images/sim-smartdashboard-menu.png)

A small window appears. Pick an animation and the LEDs change instantly:

![The LED Animation drop-down open, listing all the animations, with a rainbow on the LEDs](images/sim-ch3-chooser-open.png)

> In a real match you'd use a driver dashboard like Elastic or Shuffleboard instead, but it's the
> same `SendableChooser`.

## 3.4 The animation gallery

All of these are in the checkpoint's [`Chapter3RobotContainer.java`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter3/Chapter3RobotContainer.java).
Every picture was recorded in the simulator (rows = 0.25 seconds apart).

### Solid

```java
LEDPattern red = LEDPattern.solid(Color.kRed);
```

![Solid red time-lapse: every row identical](images/ch3-solid-timelapse.png)

Nothing changes over time. Boring, but useful!

### Blink

```java
red.blink(Seconds.of(0.5))                     // 0.5s on, 0.5s off
red.blink(Seconds.of(0.2), Seconds.of(0.8))    // 0.2s on, 0.8s off (a quick "flash")
```

![Blink time-lapse: rows alternate between red and off](images/ch3-blink-timelapse.png)

Notice `blink` is called **on** a pattern. It takes the red pattern and makes a new, blinking version.

### Breathe

```java
red.breathe(Seconds.of(2))   // fades from bright to dark and back every 2 seconds
```

![Breathe time-lapse: rows fade from bright red to dark and back](images/ch3-breathe-timelapse.png)

Smooth and calm. Great for "robot is disabled and waiting".

### Brightness

```java
red.atBrightness(Percent.of(25))   // a quarter as bright
```

![Dim red time-lapse: a dark red that doesn't change](images/ch3-dim-timelapse.png)

LEDs at full brightness are *really* bright (and use lots of power). Dimming is good for idle states.

### Rainbow

```java
LEDPattern rainbow = LEDPattern.rainbow(255, 128);   // saturation 255 (full color), brightness 128 (half)
```

![Rainbow time-lapse: the full rainbow along the strip, not moving](images/ch3-rainbow-timelapse.png)

### Scrolling (moving) rainbow

```java
rainbow.scrollAtAbsoluteSpeed(MetersPerSecond.of(1), LEDConstants.kLedSpacing)
```

![Scrolling rainbow time-lapse: each row the rainbow has shifted along the strip](images/ch3-scrolling-rainbow-timelapse.png)

Any pattern can scroll. `scrollAtAbsoluteSpeed` uses real-world speed (meters per second), which is
why it needs `kLedSpacing`. There's also `scrollAtRelativeSpeed(Percent.per(Second).of(25))` which
moves "25% of the strip per second" no matter how long the strip is.

### Gradient

```java
LEDPattern redToBlue = LEDPattern.gradient(GradientType.kContinuous, Color.kRed, Color.kBlue);
```

![Red to blue gradient](images/ch3-gradient-timelapse.png)

Blends smoothly between the colors you list. `kContinuous` wraps back to the first color at the end
(so it scrolls smoothly). `kDiscontinuous` stops at the last color.
Import: `import edu.wpi.first.wpilibj.LEDPattern.GradientType;`

### Scrolling gradient

```java
redToBlue.scrollAtAbsoluteSpeed(MetersPerSecond.of(0.5), LEDConstants.kLedSpacing)
```

![Scrolling red/blue gradient](images/ch3-scrolling-gradient-timelapse.png)

### Steps

```java
LEDPattern.steps(Map.of(0.0, Color.kGreen, 0.5, Color.kBlack))   // first half green, second half off
```

![Steps: first half green, second half off](images/ch3-steps-timelapse.png)

`steps` uses fractions of the strip: `0.0` is the start, `0.5` is the middle, `1.0` is the end.
Import: `import java.util.Map;`

## 3.5 Combining effects

Because every effect makes a **new** pattern, you can chain them with dots like a sentence:
*"a rainbow, that scrolls, that blinks"*:

```java
rainbow
    .scrollAtAbsoluteSpeed(MetersPerSecond.of(1), LEDConstants.kLedSpacing)
    .blink(Seconds.of(0.25))
```

![A scrolling rainbow that also blinks](images/ch3-combined-timelapse.png)

Other combining tools:

| Method | What it does |
|---|---|
| `a.overlayOn(b)` | Show `a`, but wherever `a` is black (off), show `b` underneath |
| `a.blend(b)` | Average the two patterns' colors |
| `a.mask(b)` | Only show `a` where `b` is lit (used for the progress bar below) |
| `a.reversed()` | Run the pattern backwards along the strip |
| `a.offsetBy(5)` | Shift the pattern 5 LEDs along |

## 3.6 A progress bar controlled by a trigger

`LEDPattern.progressMaskLayer(...)` lights up a fraction of the strip: `0.0` = nothing, `1.0` = the
whole strip. Mask a rainbow with it to make a progress bar. Here the controller's left trigger
(0.0 to 1.0) controls it, but on a real robot you might use elevator height or shooter speed:

```java
    LEDPattern progressBar =
        rainbow.mask(LEDPattern.progressMaskLayer(m_driverController::getLeftTriggerAxis));
    m_driverController.b().whileTrue(m_leds.runPattern(progressBar));
```

In the simulator: hold the **`X`** key (Xbox B) and press **`R`** / **`E`** to move the left trigger up and down.

> **Real robot idea:** `LEDPattern.progressMaskLayer(() -> m_elevator.getHeight() / kMaxHeight)`
> shows how high the elevator is. Drivers love this!

## 3.7 Write your own animation by hand

`LEDPattern` is handy, but it's good to know how to do it yourself. This "chase" animation moves a
5-LED comet along the strip, one LED per loop. Add to `LEDSubsystem`:

```java
  // Which LED is the "head" of the chase. A field, so it remembers between loops.
  private int m_chasePosition = 0;

  /** An animation written by hand: a 5 LED "comet" moves forward one LED every loop. */
  public Command manualChase(Color color) {
    return run(() -> {
          int length = m_buffer.getLength();
          for (int i = 0; i < length; i++) {
            // How far behind the head is LED i? floorMod wraps around the end of the strip.
            int distanceBehindHead = Math.floorMod(m_chasePosition - i, length);
            if (distanceBehindHead < 5) {
              m_buffer.setLED(i, color);
            } else {
              m_buffer.setLED(i, Color.kBlack);
            }
          }
          // Move the head forward one LED. When it falls off the end, go back to 0.
          m_chasePosition = (m_chasePosition + 1) % length;
        })
        .ignoringDisable(true)
        .withName("Manual Chase");
  }
```

```java
    // RobotContainer: hold A for the hand-written chase
    m_driverController.a().whileTrue(m_leds.manualChase(Color.kCyan));
```

How it works:

1. `m_chasePosition` is a **field**, so it keeps its value between loops (a local variable would reset to 0 every time).
2. Every loop, each LED checks: *am I within 5 LEDs behind the head?* If yes, color. If not, off.
3. `%` is the **remainder** operator. `(59 + 1) % 60` is `0`, so the head wraps back to the start.
4. Because it moves once per loop (50 times a second), it crosses a 60 LED strip in 1.2 seconds.
   To slow it down, only move every 2nd or 3rd loop (see challenge 3).

> **Hand-made vs. `LEDPattern`:** this version's speed depends on how often the code runs. The
> `LEDPattern` versions use the clock, so they're the same speed even if the code hiccups. Prefer
> `LEDPattern` for real robots, but now you know what's under the hood!

✅ **Checkpoint:** compare with [`Chapter3LEDSubsystem.java`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter3/Chapter3LEDSubsystem.java)
and [`Chapter3RobotContainer.java`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter3/Chapter3RobotContainer.java).

---

## Challenges

1. Make a **police light**: red on the left half and blue on the right, swapping every 0.5 seconds.
   (Hint: two views from Chapter 2, and a pattern that blinks combined with another using `overlayOn`.)
2. Make a gradient with **three** colors: your team colors plus white.
3. Make the hand-made chase **half as fast**. (Hint: add a loop counter and only move when it's even.)
4. Make a "Larson scanner" (KITT / Cylon eye): a red dot that bounces back and forth.

<details>
<summary>Hint for challenge 1</summary>

```java
LEDPattern red = LEDPattern.solid(Color.kRed).blink(Seconds.of(0.5));
LEDPattern blue = LEDPattern.solid(Color.kBlue);
// On the left view: red blinking, with blue showing during the "off" half
LEDPattern left = red.overlayOn(blue);
// On the right view: do the same but start with blue (swap the colors)
```
</details>

---

[← Chapter 2](02-First-Colors.md) · **Chapter 3** · [Chapter 4: A state machine →](04-State-Machine.md)

# Chapter 2: Your First Colors

[← Chapter 1](01-LED-Basics.md) · **Chapter 2** · [Chapter 3 →](03-Animations.md)

> **Before you start:** finish the [Getting Started section](README.md#getting-started-read-this-first-every-tutorial-uses-it)
> and read [Chapter 1](01-LED-Basics.md). You need a fresh **Command Robot** project.
>
> **Finished code for this chapter:** [`checkpoints/chapter2/`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter2/)

By the end of this chapter the strip is **red**, turns **blue** while you hold a button, and you can light
up **single LEDs** and **halves** of the strip.

## Contents

- [2.1 Add the LED constants](#21-add-the-led-constants)
- [2.2 Create the LED subsystem](#22-create-the-led-subsystem)
- [2.3 Create the subsystem in RobotContainer and run it](#23-create-the-subsystem-in-robotcontainer-and-run-it)
- [2.4 Command a color, then another color](#24-command-a-color-then-another-color)
- [2.5 Light up single LEDs](#25-light-up-single-leds)
- [2.6 Light up part of the strip with views](#26-light-up-part-of-the-strip-with-views)
- [Challenges](#challenges)

---

## 2.1 Add the LED constants

Open `src/main/java/frc/robot/Constants.java`. Inside the `Constants` class, under
`OperatorConstants`, add a new `LEDConstants` class:

```java
public final class Constants {
  public static class OperatorConstants {
    public static final int kDriverControllerPort = 0;
  }

  // NEW: everything about our LED strip
  public static class LEDConstants {
    /** The roboRIO PWM port the LED strip's data wire is plugged into. Must be a PWM header. */
    public static final int kPwmPort = 9;

    /** How many LEDs (pixels) are on the strip. Count them, or check the product page! */
    public static final int kLength = 60;
  }
}
```

`public static final` means "anyone can read it, it belongs to the class (not an object), and it can
never change". That's what a constant is.

## 2.2 Create the LED subsystem

1. In the VS Code file explorer, right-click the `subsystems` folder → **New File**.
2. Name it exactly `LEDSubsystem.java` (capital letters matter in Java!).
3. Type this in. Read the comments, they explain every line.

```java
package frc.robot.subsystems;

import edu.wpi.first.wpilibj.AddressableLED;
import edu.wpi.first.wpilibj.AddressableLEDBuffer;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.LEDConstants;

/** The LED subsystem owns the LED strip. Nobody else talks to the LED hardware directly. */
public class LEDSubsystem extends SubsystemBase {
  // The "cable": the LED strip's data wire is plugged into a PWM port on the roboRIO.
  private final AddressableLED m_led = new AddressableLED(LEDConstants.kPwmPort);

  // The "coloring page": one color slot per LED.
  private final AddressableLEDBuffer m_buffer = new AddressableLEDBuffer(LEDConstants.kLength);

  /** The constructor runs ONCE, when the robot code starts. */
  public LEDSubsystem() {
    // Setting the length is slow, so we only do it once.
    m_led.setLength(m_buffer.getLength());

    // Paint every LED red, the "long way", with a for loop.
    // i starts at 0 and counts up to 59 (it stops BEFORE reaching 60).
    for (int i = 0; i < m_buffer.getLength(); i++) {
      m_buffer.setRGB(i, 255, 0, 0); // red = 255, green = 0, blue = 0
    }

    m_led.setData(m_buffer); // send the colors
    m_led.start();           // turn on the output. Without this, nothing happens!
  }

  /** periodic() is called automatically every 20ms by the command scheduler. */
  @Override
  public void periodic() {
    // Send the buffer to the LEDs every loop.
    m_led.setData(m_buffer);
  }
}
```

> **What's `extends SubsystemBase`?** It means "LEDSubsystem is a kind of subsystem". We get lots of
> free features from WPILib, like `periodic()` being called for us and being able to make commands.
> More: [Subsystems](https://docs.wpilib.org/en/stable/docs/software/commandbased/subsystems.html).

> **Red squiggles under `AddressableLED`?** You're missing an import. Hover over the red word →
> **Quick Fix...** → **Import 'AddressableLED' (edu.wpi.first.wpilibj)**.

## 2.3 Create the subsystem in RobotContainer and run it

A subsystem does nothing until someone creates it with `new`. Open `RobotContainer.java` and add a field
next to the existing `m_exampleSubsystem`:

```java
import frc.robot.subsystems.LEDSubsystem;   // add with the other imports at the top

public class RobotContainer {
  // The robot's subsystems and commands are defined here...
  private final ExampleSubsystem m_exampleSubsystem = new ExampleSubsystem();
  private final LEDSubsystem m_leds = new LEDSubsystem();   // NEW
  ...
```

Now **build** ([GS-5](README.md#gs-5-build-the-code)) and **simulate** ([GS-6](README.md#gs-6-launch-the-simulator)).
In the simulator, open **Hardware → Addressable LEDs**.

**You should see 60 red LEDs!** 🎉

![The simulator showing 60 red LEDs in the Addressable LEDs window](images/ch2-red-full.png)

> **Tip:** the LED window shows the LEDs in rows. Set **Columns** to `60` to see the whole strip as
> one line, like the real thing. LED 0 is in the **upper left** corner.

## 2.4 Command a color, then another color

Painting in the constructor only happens once. To **change** colors while the robot runs, we use
**commands**.

### Step 1: use `LEDPattern` instead of a for loop

`LEDPattern.solid(color)` makes a pattern that paints every LED one color, so we don't need the loop.
Add these imports and this method to `LEDSubsystem`:

```java
import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.util.Color;
import edu.wpi.first.wpilibj2.command.Command;
```

```java
  /**
   * Shows one color on the whole strip for as long as the command runs.
   *
   * @param color the color to show
   * @return the command
   */
  public Command solidColor(Color color) {
    LEDPattern pattern = LEDPattern.solid(color);
    return run(() -> pattern.applyTo(m_buffer)).ignoringDisable(true).withName("Solid Color");
  }
```

Let's read that `return` line piece by piece:

| Piece | Meaning |
|---|---|
| `run(...)` | Make a command that runs the code inside **every 20ms** for as long as it's scheduled. It also *requires* this subsystem, so two LED commands can never fight over the strip |
| `() -> pattern.applyTo(m_buffer)` | A **lambda** ([GS-8](README.md#gs-8-java-crash-course-just-enough-for-frc)): "here's some code to run later": paint the buffer with the pattern |
| `.ignoringDisable(true)` | Normally commands stop when the robot is **disabled**. We want lights while disabled too! |
| `.withName("Solid Color")` | A friendly name that shows up on dashboards. Optional |

Notice the method doesn't change any colors itself. It **builds** a command and hands it back.
This pattern is called a **command factory** and it's the WPILib-recommended style.

### Step 2: red by default, blue while B is held

In `RobotContainer.java`, inside `configureBindings()`, add:

```java
import edu.wpi.first.wpilibj.util.Color;   // at the top
```

```java
  private void configureBindings() {
    // (the template's example bindings can stay here)

    // When no other LED command is running, the strip is red.
    m_leds.setDefaultCommand(m_leds.solidColor(Color.kRed));

    // While B is held, the strip is blue. Let go and the default (red) comes back.
    m_driverController.b().whileTrue(m_leds.solidColor(Color.kBlue));
  }
```

A **default command** runs whenever no other command is using the subsystem. When you press B, the
blue command *interrupts* the red one. When you let go, the blue command ends and the default red
command comes back automatically.

Build, simulate, open **Hardware → Addressable LEDs**, plug in the keyboard
([GS-7](README.md#gs-7-use-the-keyboard-as-an-xbox-controller)), click the simulator window, and
**hold the `X` key** (that's Xbox **B**):

| Not pressed | Holding `X` key (Xbox B) |
|---|---|
| ![red strip](images/ch2-red-strip.png) | ![blue strip](images/ch2-blue-strip.png) |

> **Wait, the robot is Disabled and it still works?** Yes, thanks to `ignoringDisable(true)`.
> Try removing it and see what happens!

### The ways to bind a button

| Code | What happens | Good for |
|---|---|---|
| `.whileTrue(cmd)` | Runs while held, stops when released | "blue while holding B" |
| `.onTrue(cmd)` | Starts once when pressed, keeps running until it finishes or is interrupted | Starting something that ends by itself |
| `.toggleOnTrue(cmd)` | Press once to start, press again to stop | Turning a mode on and off |
| `.onFalse(cmd)` | Starts when released | Cleanup actions |

More: [Binding Commands to Triggers](https://docs.wpilib.org/en/stable/docs/software/commandbased/binding-commands-to-triggers.html)

## 2.5 Light up single LEDs

Sometimes you want to control exactly which LEDs light up. Use `setLED(index, color)` on the buffer.
Add this command to `LEDSubsystem`:

```java
  /** Lights individual LEDs to show how indexes work. */
  public Command indexDemo() {
    return run(() -> {
          LEDPattern.kOff.applyTo(m_buffer);                    // start with everything off
          m_buffer.setLED(0, Color.kGreen);                     // the FIRST LED is number 0
          m_buffer.setLED(10, Color.kWhite);                    // the 11th LED is number 10
          m_buffer.setLED(m_buffer.getLength() - 1, Color.kBlue); // the LAST LED is length - 1
        })
        .ignoringDisable(true)
        .withName("Index Demo");
  }
```

Notice the lambda has `{ }` curly braces now because it runs several lines. And `LEDPattern.kOff`
is a ready-made pattern that turns everything off.

Bind it to the **A** button in `configureBindings()`:

```java
    m_driverController.a().whileTrue(m_leds.indexDemo());
```

Hold the **`Z`** key (Xbox **A**): LED 0 is green, LED 10 is white, LED 59 is blue.

![LED 0 green, LED 10 white, LED 59 blue, the rest off](images/ch2-index-demo-strip.png)

> **Try it:** change `m_buffer.getLength() - 1` to `m_buffer.getLength()`. Build and press A.
> The code crashes with `IndexOutOfBoundsException`, because there is no LED number 60. Read the
> error in the terminal, then change it back. Learning to read crash messages is a superpower!

## 2.6 Light up part of the strip with views

A **view** ([Chapter 1.4](01-LED-Basics.md#sections-of-a-strip-views)) lets you treat a piece of the
strip like its own strip. Patterns can paint a view just like a whole buffer.

Add two views as fields in `LEDSubsystem` (under `m_buffer`), plus the import:

```java
import edu.wpi.first.wpilibj.AddressableLEDBufferView;
```

```java
  // LEDs 0-29 are the left half, LEDs 30-59 are the right half. (Both numbers are included.)
  private final AddressableLEDBufferView m_leftHalf = m_buffer.createView(0, 29);
  private final AddressableLEDBufferView m_rightHalf = m_buffer.createView(30, 59);
```

And a command that paints each half a different color:

```java
  /** Paints the two halves of the strip different colors using views. */
  public Command splitColors(Color left, Color right) {
    LEDPattern leftPattern = LEDPattern.solid(left);
    LEDPattern rightPattern = LEDPattern.solid(right);
    return run(() -> {
          leftPattern.applyTo(m_leftHalf);
          rightPattern.applyTo(m_rightHalf);
        })
        .ignoringDisable(true)
        .withName("Split Colors");
  }
```

Bind it to **X** in `RobotContainer`:

```java
    m_driverController.x().whileTrue(m_leds.splitColors(Color.kRed, Color.kBlue));
```

Hold the **`C`** key (Xbox **X**):

![Left half red, right half blue](images/ch2-split-strip.png)

> **Real robot idea:** if your strip runs up one side of the elevator and down the other, use
> `m_buffer.createView(30, 59).reversed()` so LED 0 of the view is at the bottom on both sides.

✅ **Checkpoint:** your code should now match
[`Chapter2LEDSubsystem.java`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter2/Chapter2LEDSubsystem.java) and
[`Chapter2RobotContainer.java`](LedTutorial/src/main/java/frc/robot/checkpoints/chapter2/Chapter2RobotContainer.java)
(the class names are different in the checkpoint so they don't clash with the final code, but the insides are the same).

---

## Challenges

1. Make the **Y** button (`V` key) show your team colors.
2. Make your own color with `new Color(255, 105, 180)`. What color is it?
3. Light up **every other** LED (0, 2, 4, ...). Hint: in a for loop, `i += 2` counts by twos.
4. Split the strip into **three** views and give each a different color.

<details>
<summary>Hint for challenge 3</summary>

```java
public Command everyOther(Color color) {
  return run(() -> {
        LEDPattern.kOff.applyTo(m_buffer);
        for (int i = 0; i < m_buffer.getLength(); i += 2) {
          m_buffer.setLED(i, color);
        }
      }).ignoringDisable(true);
}
```
</details>

---

[← Chapter 1](01-LED-Basics.md) · **Chapter 2** · [Chapter 3: Animations →](03-Animations.md)

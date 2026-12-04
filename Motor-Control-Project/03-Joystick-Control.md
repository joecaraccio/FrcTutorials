# Chapter 3: Drive It with a Joystick

[← Chapter 2](02-Spin-With-Buttons.md) · **Chapter 3** · [Chapter 4 →](04-Position-Control.md)

Buttons give you one speed. A **joystick** gives you every speed in between: push a little for
slow, push all the way for fast. In this chapter the operator's **left stick** drives the motor.

> **Finished code for this chapter:** [`checkpoints/chapter3/`](MotorTutorial/src/main/java/frc/robot/checkpoints/chapter3/).

## Contents

- [3.1 Joystick axes](#31-joystick-axes)
- [3.2 Deadband: ignore tiny movements](#32-deadband-ignore-tiny-movements)
- [3.3 Scaling: limit the top speed](#33-scaling-limit-the-top-speed)
- [3.4 The joystick command](#34-the-joystick-command)
- [3.5 Only when the stick moves: a Trigger](#35-only-when-the-stick-moves-a-trigger)
- [3.6 Try it](#36-try-it)
- [Check your understanding](#check-your-understanding)

---

## 3.1 Joystick axes

Each stick on an Xbox controller has two **axes**: left/right (X) and up/down (Y). Each axis gives a
number from **−1.0 to 1.0**, and **0** in the middle.

```java
double y = m_operatorController.getLeftY();
```

**Watch out:** on Xbox controllers, pushing the stick **up** gives a **negative** number. (This comes
from old flight-sim joysticks where pushing forward = nose down.) So for "up = forward" we flip it:

```java
double forward = -m_operatorController.getLeftY();   // up is now positive
```

## 3.2 Deadband: ignore tiny movements

A real stick never rests at exactly 0.000. It might sit at 0.03 or −0.05, which would make the
motor creep. A **deadband** says "anything smaller than this counts as 0":

```java
double stick = MathUtil.applyDeadband(rawStick, 0.1);
```

| Raw stick | After `applyDeadband(x, 0.1)` |
|---|---|
| 0.05 | 0.0 (ignored) |
| −0.08 | 0.0 (ignored) |
| 0.5 | about 0.44 |
| 1.0 | 1.0 |

WPILib's `applyDeadband` also **rescales** what's left, so just outside the deadband starts near 0
instead of jumping to 0.1, and full stick is still 1.0.

## 3.3 Scaling: limit the top speed

A bare Falcon at full power spins at 100 rotations per second, which is too fast for a first test.
Multiply the stick by a maximum:

```java
setSpeed(stick * 0.3);   // full stick = 30% power
```

Add the two numbers to `MotorConstants`:

```java
/** The joystick can ask for at most this much power (30%). Keep it low on a bare motor! */
public static final double kJoystickMaxSpeed = 0.3;

/** Joystick readings smaller than this are treated as 0 (sticks never rest exactly at 0). */
public static final double kJoystickDeadband = 0.1;
```

## 3.4 The joystick command

In `MotorSubsystem`, add (with `import edu.wpi.first.math.MathUtil;` and
`import java.util.function.DoubleSupplier;`):

```java
/**
 * Drives the motor from a joystick axis.
 *
 * @param joystick gives the stick position, from -1.0 to 1.0
 */
public Command driveWithJoystick(DoubleSupplier joystick) {
  return runEnd(
          () -> {
            // Ignore tiny stick movements, then scale down so full stick = kJoystickMaxSpeed.
            double stick =
                MathUtil.applyDeadband(joystick.getAsDouble(), MotorConstants.kJoystickDeadband);
            setSpeed(stick * MotorConstants.kJoystickMaxSpeed);
          },
          this::stop)
      .withName("Joystick drive");
}
```

Why a **`DoubleSupplier`** and not just a `double`? If we passed `getLeftY()` as a number, we'd
pass the stick position **once**, when the button bindings are made at startup, and it would never
change. A `DoubleSupplier` is "something you can call to get a number", so the command can read the
stick **every 20 ms**. It's the same idea as the `Supplier<LEDPattern>` in Tutorial 2.

## 3.5 Only when the stick moves: a Trigger

When should the joystick command run? If it were the **default command**, it would fight with the
buttons: as soon as you let go of A, the stick (at 0) would take over, which is fine, but it would
also take over from the position control in Chapter 4 and stop the motor from holding its position.

Better: run it **only while the stick is pushed**. Remember from Tutorial 2 that a `Trigger` can be
made from any true/false question. In `configureMotorBindings()`:

```java
// Left stick: drive the motor while the stick is pushed. Pushing the stick UP gives a
// NEGATIVE number on Xbox controllers, so we flip it with a minus sign: up = forward.
Trigger stickMoved =
    new Trigger(
        () -> Math.abs(m_operatorController.getLeftY()) > MotorConstants.kJoystickDeadband);
stickMoved.whileTrue(m_motor.driveWithJoystick(() -> -m_operatorController.getLeftY()));
```

- `Math.abs(...)` is the size of the number without its sign, so pushing up **or** down counts.
- `whileTrue` starts the command when you push the stick and ends it (stopping the motor) when you let go.
- Pushing the stick **interrupts** whatever else the motor was doing. That's what you want: the
  operator can always take over by hand.

## 3.6 Try it

On Keyboard 1, the left stick's up/down axis is **I** (up) and **K** (down). In the simulator a key
is either all the way or not at all, so I gives full stick.

1. Run the simulator, **Teleoperated**.
2. Hold **I**. **Command** says `Joystick drive`, **Applied Voltage** is about 3.6 V (30% of 12 V)
   and the motor spins forward at about 30 rotations per second.
3. Hold **K**: the same, backward.
4. Let go: `Stopped`.

![Holding I: Joystick drive at 30%, Applied Voltage 3.6](images/motor-joystick-full.png)

Expand the **Joysticks** window (click its title) to watch **Joystick[1] Axis[1]** go to −1 when you
press I. That's the "up is negative" rule in action, and our minus sign flips it to forward.

**Real robot:** with a real Xbox controller you can push the stick a little for slow speeds.
Try it, gently, with the motor clamped down.

---

## Check your understanding

1. You push the left stick all the way up. What does `getLeftY()` return? <details><summary>Answer</summary>−1.0 (up is negative on Xbox controllers)</details>
2. Why do we need a deadband? <details><summary>Answer</summary>Sticks don't rest at exactly 0, so without it the motor would creep</details>
3. With `kJoystickMaxSpeed = 0.3`, what duty cycle does a full stick give? <details><summary>Answer</summary>0.3 (30%)</details>
4. Why does `driveWithJoystick` take a `DoubleSupplier`? <details><summary>Answer</summary>So it can read the stick again every loop, not just once at startup</details>
5. You hold A (slow forward) and push the stick. What happens? <details><summary>Answer</summary>The joystick command interrupts the button's command, because both need the motor subsystem and the stick command started last</details>

---

[← Chapter 2](02-Spin-With-Buttons.md) · **Chapter 3** · [Chapter 4: Position control →](04-Position-Control.md)

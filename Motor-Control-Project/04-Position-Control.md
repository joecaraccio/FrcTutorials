# Chapter 4: Position Control: Go 10 Rotations

[← Chapter 3](03-Joystick-Control.md) · **Chapter 4** · [Chapter 5 →](05-PID-Tuning.md)

So far we've said "use 10% power" and hoped for the best. Now we'll say **"go to exactly 10
rotations and stay there"**. The Talon FX will measure where the motor is, work out the **error**,
and correct itself 1000 times a second. This is **closed-loop control** with a **PID controller**,
the most important control idea in FRC. Arms, elevators, turrets and swerve modules all use it.

> **Finished code for this chapter:** [`checkpoints/chapter4/`](MotorTutorial/src/main/java/frc/robot/checkpoints/chapter4/).

## Contents

- [4.1 How position control works](#41-how-position-control-works)
- [4.2 Constants and the first PID gain](#42-constants-and-the-first-pid-gain)
- [4.3 The PositionVoltage request](#43-the-positionvoltage-request)
- [4.4 The goToPosition command](#44-the-gotoposition-command)
- [4.5 Seeing the error](#45-seeing-the-error)
- [4.6 Are we there yet? (+ a unit test)](#46-are-we-there-yet--a-unit-test)
- [4.7 Buttons: X goes to 10, Y goes back to 0](#47-buttons-x-goes-to-10-y-goes-back-to-0)
- [4.8 Try it](#48-try-it)
- [Check your understanding](#check-your-understanding)

---

## 4.1 How position control works

![Diagram: target minus position gives the error, the PID controller turns error into volts, the motor spins, the encoder measures the new position](images/diagram-pid-loop.svg)

Over and over, very fast:

1. **Error** = target − position. (Target 10, position 7.5 → error 2.5.)
2. The controller turns the error into **volts**. The simplest rule is **P** (proportional):
   `volts = kP × error`. Big error → lots of power. Small error → a little power.
3. The motor moves, the encoder measures the new position, and we go back to step 1.

What happens as the motor gets closer? The error shrinks, so the power shrinks, so the motor slows
down as it arrives. At the target the error is 0, so the power is 0. If it goes **past** the target,
the error turns **negative** and the power pushes it **back**. It corrects itself.

**kP** is a **gain**: a number you choose. With `kP = 1`, an error of 10 rotations asks for 10 volts.
Chapter 5 is all about picking good gains. For now we use **kP = 1**.

## 4.2 Constants and the first PID gain

Add to `MotorConstants`:

```java
/** The position-control button moves the motor to this many rotations. */
public static final double kTargetRotations = 10.0;

/** "Close enough" for the position loop, in rotations. */
public static final double kToleranceRotations = 0.1;

// ---- PID gains for position control (Slot 0). Units: volts per rotation of error. ----

/** Proportional gain: volts of output for every rotation of error. */
public static final double kP = 1.0;

/** Integral gain: volts per (rotation x second) of accumulated error. Usually 0. */
public static final double kI = 0.0;

/** Derivative gain: volts per (rotation per second) of speed. Adds "braking". */
public static final double kD = 0.0;
```

The Talon FX can store several sets of gains, called **slots** (0, 1, 2). We only need **Slot 0**.
In the `MotorSubsystem` constructor, before `apply(config)`:

```java
// PID gains for position control live in "Slot 0".
config.Slot0.kP = MotorConstants.kP;
config.Slot0.kI = MotorConstants.kI;
config.Slot0.kD = MotorConstants.kD;
```

> In the finished project, `Constants.java` already holds the **Chapter 5** gains, so the Chapter 4
> checkpoint writes `config.Slot0.kP = 1.0;` directly instead.

## 4.3 The PositionVoltage request

Position control is just another **control request**. Add it next to the others
(`import com.ctre.phoenix6.controls.PositionVoltage;`):

```java
private final PositionVoltage m_positionRequest =
    new PositionVoltage(0).withSlot(0).withEnableFOC(false);
```

`PositionVoltage` means "go to this position, and the PID's answer is in **volts**". `withSlot(0)`
picks the Slot 0 gains.

We also want to remember **where we're going** and **whether position control is on**:

```java
// Where the position loop is trying to go (for the dashboard and "at target?").
private double m_targetRotations = 0;
private boolean m_positionControlActive = false;
```

## 4.4 The goToPosition command

```java
/**
 * Moves the motor to a position and HOLDS it there until another command takes over.
 *
 * @param rotations where to go, in rotations (0 = where the motor was when the robot started or
 *     was last zeroed)
 */
public Command goToPosition(double rotations) {
  return runEnd(() -> setTargetPosition(rotations), this::stop).withName("Go to " + rotations);
}

private void setTargetPosition(double rotations) {
  m_targetRotations = rotations;
  m_positionControlActive = true;
  m_motor.setControl(m_positionRequest.withPosition(rotations));
}
```

And add `m_positionControlActive = false;` as the first line of both `setSpeed(...)` and `stop()`,
so we always know which mode we're in.

Notice this command **never finishes by itself**. That's on purpose: when the motor reaches 10 it
should **hold** 10 (push it by hand on a real motor and it pushes back!). It ends when another motor
command (a button, the stick) takes over, or the robot is disabled.

## 4.5 Seeing the error

The Talon FX calculates the error itself and sends it back as a status signal. Add:

```java
private final StatusSignal<Double> m_closedLoopError = m_motor.getClosedLoopError();
```

Add `m_closedLoopError` to the `BaseStatusSignal.refreshAll(...)` list in `periodic()`, and show it:

```java
// The PID loop's view of the world. Error = target - position. Only means something while
// position control is running.
SmartDashboard.putNumber("Motor/PID/Target (rotations)", m_targetRotations);
SmartDashboard.putNumber(
    "Motor/PID/Error (rotations)",
    m_positionControlActive ? m_closedLoopError.getValueAsDouble() : 0.0);
SmartDashboard.putBoolean("Motor/PID/At Target", isAtTarget());
```

Here's what the error does when you press X with kP = 1 (recorded from the simulator):

![Graph: the error starts at 10 and shrinks smoothly to 0 in about half a second](images/pid-error-kp-1.png)

And the position, which is the same story upside down:

![Graph: with kP = 1 the position rises smoothly to 10 in about half a second](images/pid-kp-1.png)

## 4.6 Are we there yet? (+ a unit test)

The position will rarely be **exactly** 10.000000, so "at target" means "close enough":

```java
/** @return true if the position loop is running and the motor is close enough to the target */
public boolean isAtTarget() {
  return m_positionControlActive
      && isWithinTolerance(
          m_targetRotations, getPositionRotations(), MotorConstants.kToleranceRotations);
}

/** Pure math, so it can be unit tested. */
public static boolean isWithinTolerance(double target, double actual, double tolerance) {
  return Math.abs(target - actual) <= tolerance;
}
```

And a test, `src/test/java/frc/robot/subsystems/MotorMathTest.java`:

```java
package frc.robot.subsystems;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests for the motor's "close enough?" math. No motor needed! */
class MotorMathTest {
  @Test
  void exactlyOnTargetIsWithinTolerance() {
    assertTrue(MotorSubsystem.isWithinTolerance(10, 10, 0.1));
  }

  @Test
  void slightlyShortOrPastIsStillWithinTolerance() {
    assertTrue(MotorSubsystem.isWithinTolerance(10, 9.95, 0.1)); // a little short
    assertTrue(MotorSubsystem.isWithinTolerance(10, 10.05, 0.1)); // a little past
  }

  @Test
  void farAwayIsNotWithinTolerance() {
    assertFalse(MotorSubsystem.isWithinTolerance(10, 9.5, 0.1)); // short
    assertFalse(MotorSubsystem.isWithinTolerance(10, 13.8, 0.1)); // overshot
  }
}
```

Run **WPILib: Test Robot Code**: 16 tests should pass (9 LED, 4 distance sensor, 3 motor).

`isAtTarget()` is useful for more than the dashboard. In a real robot you'd use it to wait:
`goToPosition(10).until(m_motor::isAtTarget)`, or to light the LEDs when an arm is in position.

## 4.7 Buttons: X goes to 10, Y goes back to 0

In `configureMotorBindings()`:

```java
// X: go to 10 rotations. Y: go back to 0. Press once; the motor holds the position until
// another motor command (a button or the stick) takes over.
m_operatorController.x().onTrue(m_motor.goToPosition(MotorConstants.kTargetRotations));
m_operatorController.y().onTrue(m_motor.goToPosition(0));

// Buttons on the dashboard too (handy for testing and tuning).
SmartDashboard.putData("Motor/Go to target", m_motor.goToPosition(MotorConstants.kTargetRotations));
SmartDashboard.putData("Motor/Go to 0 rotations", m_motor.goToPosition(0));
```

`onTrue` (not `whileTrue`): **one press** starts the command and it keeps running after you let go.

## 4.8 Try it

1. Run the simulator, **Teleoperated**.
2. Press **.** (period = X). The motor spins up and stops at **10 rotations**. In
   **NetworkTables → Motor → PID**: **Target** is 10, **Error** shrinks to about 0 and
   **At Target** turns `true`.
3. Press **/** (slash = Y). It goes back to 0.
4. Press **.** again, then hold **M** halfway there. The button takes over (Command = `Run at 0.1`).
   Let go and the motor just stops: the position command was **interrupted**, not paused.
5. **Zeroing:** hold **M** for a second so the motor is somewhere random, say 12.3 rotations. Now
   "go to 0" would spin it back 12.3 rotations. If you'd rather call *this* spot 0, run the
   **Zero position** command: in **NetworkTables → SmartDashboard → Motor**, expand **Zero position**
   and change **running** to `true`. Position jumps to 0 without the motor moving.

![The motor at 10 rotations: Command "Go to 10.0", Error about 0, At Target true](images/motor-at-target-full.png)

![NetworkTables: Motor and Motor/PID values at the target](images/motor-nt-pid.png)

> These screenshots come from the finished project, which uses the **tuned** gains from Chapter 5
> (kP = 5, kD = 0.15), so your kP and kD values will be different for now.

**Real robot:** press X. A bare Falcon goes 10 rotations in well under a second; watch for it to
stop. Then gently try to turn the shaft by hand (with the motor clamped down!): it resists and
returns to 10. That's the PID loop working.

---

## Check your understanding

1. Target 10, position 12. What's the error, and which way does the motor push? <details><summary>Answer</summary>10 − 12 = −2 rotations; it pushes backward</details>
2. With kP = 1, how many volts does the P part ask for with an error of 3 rotations? <details><summary>Answer</summary>3 volts</details>
3. Why does `goToPosition` never finish by itself? <details><summary>Answer</summary>So the motor keeps holding the position until something else takes over</details>
4. Why `onTrue` for X instead of `whileTrue`? <details><summary>Answer</summary>One press is enough; the command keeps running after you let go</details>
5. Where does the PID loop run: the roboRIO or the Talon FX? <details><summary>Answer</summary>Inside the Talon FX, 1000 times a second</details>

---

[← Chapter 3](03-Joystick-Control.md) · **Chapter 4** · [Chapter 5: PID tuning →](05-PID-Tuning.md)

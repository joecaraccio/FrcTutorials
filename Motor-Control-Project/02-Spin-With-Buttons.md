# Chapter 2: Spin It with Buttons

[← Chapter 1](01-Motor-Basics.md) · **Chapter 2** · [Chapter 3 →](03-Joystick-Control.md)

In this chapter the motor spins **slowly forward while you hold A** and **slowly backward while you
hold B** on a second controller. You'll install CTRE's library, write a `MotorSubsystem`, configure
the motor, and add a small physics simulation so it works without a robot.

> **Start from:** your finished Tutorial 2 project (or a copy of
> [`ToF-Sensor-Project/ToFTutorial`](../ToF-Sensor-Project/ToFTutorial/)).
> **Finished code for this chapter:** [`checkpoints/chapter2/`](MotorTutorial/src/main/java/frc/robot/checkpoints/chapter2/).

## Contents

- [2.1 Install the Phoenix 6 vendor library](#21-install-the-phoenix-6-vendor-library)
- [2.2 Add the motor constants](#22-add-the-motor-constants)
- [2.3 Create the MotorSubsystem](#23-create-the-motorsubsystem)
- [2.4 Configure the motor](#24-configure-the-motor)
- [2.5 Commands: run at a speed, and stop](#25-commands-run-at-a-speed-and-stop)
- [2.6 Read the motor's values](#26-read-the-motors-values)
- [2.7 Simulate the motor](#27-simulate-the-motor)
- [2.8 A second controller and the buttons](#28-a-second-controller-and-the-buttons)
- [2.9 Try it](#29-try-it)
- [Check your understanding](#check-your-understanding)

---

## 2.1 Install the Phoenix 6 vendor library

Just like the Playing With Fusion library in
[Tutorial 2](../ToF-Sensor-Project/02-Reading-the-Sensor.md#21-install-the-playing-with-fusion-vendor-library):

1. Make sure you're **online**.
2. **Ctrl+Shift+P** → **WPILib: Manage Vendor Libraries** → **Install new libraries (online)**.
3. Paste this URL and press Enter:

   ```text
   https://maven.ctr-electronics.com/release/com/ctre/phoenix6/latest/Phoenix6-frc2026-latest.json
   ```

4. Build when VS Code asks.

**Check it worked:** you now have `vendordeps/Phoenix6-frc2026-latest.json`.
(You can also install it from the WPILib **Vendor Dependencies** sidebar, where it's listed as
**CTRE-Phoenix (v6)**.)

> Tested with Phoenix 6 version **26.3.1**. A newer 2026 version should work the same.
> Install **Phoenix 6**, not the old "Phoenix 5" library.

## 2.2 Add the motor constants

In `Constants.java`, add a second controller port to `OperatorConstants`:

```java
/** TUTORIAL 3: the operator's Xbox controller (port 1, or "Keyboard 1" in the simulator). */
public static final int kOperatorControllerPort = 1;
```

and a new class:

```java
public static class MotorConstants {
  /** The CAN ID of the Falcon 500's built-in Talon FX. Set it with Phoenix Tuner X. */
  public static final int kCanId = 2;

  /** "Slow" button speed: 10% of full power. Duty cycle goes from -1.0 to 1.0. */
  public static final double kSlowSpeed = 0.1;

  /**
   * Never let the motor pull more than this many amps from the battery (protects the breaker and
   * the battery, and keeps a bare motor from jumping too hard).
   */
  public static final double kSupplyCurrentLimitAmps = 30;

  /**
   * Simulator only: how hard the motor is to spin up (moment of inertia, kg*m^2). A bare motor's
   * spinning part (the rotor) is very light, so this is a small number.
   */
  public static final double kSimMomentOfInertia = 0.0001;
}
```

## 2.3 Create the MotorSubsystem

Create `src/main/java/frc/robot/subsystems/MotorSubsystem.java`. Start with the motor and the
**control requests**:

```java
package frc.robot.subsystems;

import com.ctre.phoenix6.controls.DutyCycleOut;
import com.ctre.phoenix6.controls.NeutralOut;
import com.ctre.phoenix6.hardware.TalonFX;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.MotorConstants;

public class MotorSubsystem extends SubsystemBase {
  // The motor controller. The number is its CAN ID.
  private final TalonFX m_motor = new TalonFX(MotorConstants.kCanId);

  // "Control requests": the different ways we can ask the motor to move. We make each one ONCE
  // and reuse it (Java creates less garbage that way, which keeps the robot loop smooth).
  // withEnableFOC(false): FOC is an extra-power mode that needs a paid Phoenix Pro license.
  private final DutyCycleOut m_dutyCycleRequest = new DutyCycleOut(0).withEnableFOC(false);
  private final NeutralOut m_stopRequest = new NeutralOut();
}
```

In Phoenix 6 you control a motor by sending it a **control request**: an object that says *how*
to move.

| Request | Means |
|---|---|
| `DutyCycleOut` | "use this fraction of the battery" (−1.0 to 1.0) |
| `NeutralOut` | "stop" (brake or coast, whichever is configured) |
| `PositionVoltage` | "go to this position" (Chapter 4) |

You send one with `m_motor.setControl(request)`. The `with...` methods change a setting and give
the same request back, so you can chain them: `m_dutyCycleRequest.withOutput(0.1)`.

## 2.4 Configure the motor

Motor settings (brake mode, direction, current limits, PID gains...) live in a
**`TalonFXConfiguration`**. You fill it in and send all of it to the motor **once**, in the
constructor. Add these imports:

```java
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.signals.InvertedValue;
import com.ctre.phoenix6.signals.NeutralModeValue;
```

and the constructor:

```java
public MotorSubsystem() {
  TalonFXConfiguration config = new TalonFXConfiguration();

  // Brake mode: when we stop, the motor actively resists turning (instead of coasting).
  config.MotorOutput.NeutralMode = NeutralModeValue.Brake;
  // Which way is "forward"? Counter-clockwise when you look at the motor's shaft.
  config.MotorOutput.Inverted = InvertedValue.CounterClockwise_Positive;

  // Current limit: protects the motor, the breaker and the battery.
  config.CurrentLimits.SupplyCurrentLimit = MotorConstants.kSupplyCurrentLimitAmps;
  config.CurrentLimits.SupplyCurrentLimitEnable = true;

  // Send the whole configuration to the motor over CAN.
  m_motor.getConfigurator().apply(config);

  // Call wherever the motor is right now "0 rotations".
  m_motor.setPosition(0);
}
```

- **Why configure in code** instead of in Tuner X? If you swap a broken motor, the new one gets the
  exact same settings the moment the robot code starts.
- `apply(config)` replaces **all** settings with ours. Anything we didn't set goes back to its default.
- If "forward" spins the wrong way for your mechanism, change `Inverted` to `Clockwise_Positive`.
  Don't put minus signs all over your code.

## 2.5 Commands: run at a speed, and stop

Add three small methods and two commands (and `import edu.wpi.first.wpilibj2.command.Command;`):

```java
/**
 * Spins the motor at a fixed duty cycle while the command runs, then stops it.
 *
 * @param speed from -1.0 (full reverse) to 1.0 (full forward)
 */
public Command runAtSpeed(double speed) {
  // runEnd(whileRunning, whenEnded): the first part runs every 20ms, the second once at the end.
  return runEnd(() -> setSpeed(speed), this::stop).withName("Run at " + speed);
}

/** Stops the motor. Used as the default command, so the motor stops when nothing else uses it. */
public Command stopCommand() {
  return run(this::stop).withName("Stopped");
}

/** Says "wherever the motor is now is 0 rotations". */
public Command zeroPosition() {
  return runOnce(() -> m_motor.setPosition(0)).ignoringDisable(true).withName("Zero position");
}

private void setSpeed(double speed) {
  m_motor.setControl(m_dutyCycleRequest.withOutput(speed));
}

private void stop() {
  m_motor.setControl(m_stopRequest);
}
```

**`runEnd`** is the safety net: whatever happens (button released, another command takes over,
robot disabled), the "end" part runs and the motor **stops**. Always make sure a motor command stops
the motor when it ends.

## 2.6 Read the motor's values

The Talon FX constantly sends values back over CAN. In Phoenix 6 each one is a **status signal**.
Add imports:

```java
import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.StatusSignal;
import edu.wpi.first.units.measure.Angle;
import edu.wpi.first.units.measure.AngularVelocity;
import edu.wpi.first.units.measure.Current;
import edu.wpi.first.units.measure.Voltage;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
```

the signals (next to the control requests):

```java
// "Status signals": values the motor sends back to us over CAN.
private final StatusSignal<Angle> m_position = m_motor.getPosition();
private final StatusSignal<AngularVelocity> m_velocity = m_motor.getVelocity();
private final StatusSignal<Voltage> m_appliedVoltage = m_motor.getMotorVoltage();
private final StatusSignal<Current> m_statorCurrent = m_motor.getStatorCurrent();
```

and `periodic()` plus two getters:

```java
@Override
public void periodic() {
  // Get the latest values the motor sent over CAN (all at once, which is faster).
  BaseStatusSignal.refreshAll(m_position, m_velocity, m_appliedVoltage, m_statorCurrent);

  SmartDashboard.putNumber("Motor/Position (rotations)", getPositionRotations());
  SmartDashboard.putNumber("Motor/Velocity (rotations per sec)", getVelocityRps());
  SmartDashboard.putNumber("Motor/Applied Voltage", m_appliedVoltage.getValueAsDouble());
  SmartDashboard.putNumber("Motor/Current (amps)", m_statorCurrent.getValueAsDouble());
  SmartDashboard.putString(
      "Motor/Command", getCurrentCommand() == null ? "none" : getCurrentCommand().getName());
}

public double getPositionRotations() {
  return m_position.getValueAsDouble();
}

public double getVelocityRps() {
  return m_velocity.getValueAsDouble();
}
```

Same idea as the distance sensor in Tutorial 2: read once per loop in `periodic()`, show it on the
dashboard. The **Motor/Command** entry shows which command is using the motor right now, which is
very handy for debugging buttons.

## 2.7 Simulate the motor

Phoenix 6 **simulates the Talon FX** (its settings, its control requests, even its PID loop), but
it doesn't know what's attached to it: a heavy arm? a flywheel? nothing? We have to supply the
**physics**. WPILib has a ready-made model, `DCMotorSim`, that knows how a Falcon 500 behaves.

Every 5 milliseconds we:

1. ask the simulated Talon FX what **voltage** it's sending to the motor,
2. let `DCMotorSim` work out how the motor moves with that voltage,
3. tell the Talon FX where the (pretend) motor **is now** and how fast it's spinning.

Imports:

```java
import com.ctre.phoenix6.sim.TalonFXSimState;
import edu.wpi.first.math.system.plant.DCMotor;
import edu.wpi.first.math.system.plant.LinearSystemId;
import edu.wpi.first.wpilibj.Notifier;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.RobotController;
import edu.wpi.first.wpilibj.simulation.DCMotorSim;
```

At the end of the constructor:

```java
if (RobotBase.isSimulation()) {
  startSimulation();
}
```

And the simulation code at the bottom of the class:

```java
// A physics model of a Falcon 500 spinning freely (no gearbox: gear ratio 1).
private final DCMotorSim m_motorSim =
    new DCMotorSim(
        LinearSystemId.createDCMotorSystem(
            DCMotor.getFalcon500(1), MotorConstants.kSimMomentOfInertia, 1.0),
        DCMotor.getFalcon500(1));

private static final double kSimLoopPeriodSeconds = 0.005; // 5ms: faster than the robot loop
private double m_lastSimTime;
private Notifier m_simNotifier;

private void startSimulation() {
  m_lastSimTime = RobotController.getFPGATime() / 1e6;
  m_simNotifier =
      new Notifier(
          () -> {
            double now = RobotController.getFPGATime() / 1e6;
            double dt = now - m_lastSimTime;
            m_lastSimTime = now;

            TalonFXSimState simState = m_motor.getSimState();
            simState.setSupplyVoltage(RobotController.getBatteryVoltage());

            m_motorSim.setInputVoltage(simState.getMotorVoltage());
            m_motorSim.update(dt);

            simState.setRawRotorPosition(m_motorSim.getAngularPositionRotations());
            simState.setRotorVelocity(m_motorSim.getAngularVelocityRPM() / 60.0);
          });
  m_simNotifier.setName("Motor sim");
  m_simNotifier.startPeriodic(kSimLoopPeriodSeconds);
}
```

You don't need to understand every line. The important ideas:

- A **`Notifier`** runs a piece of code on a timer, here every **5 ms**. That's 4 times faster than
  the robot loop, which keeps the simulated position loop (Chapter 4) smooth. CTRE's own examples
  do the same.
- `kSimMomentOfInertia` is how "heavy" the spinning part is. A bare motor is very light.
- On a real robot `RobotBase.isSimulation()` is `false`, so none of this runs.

> The simulated Talon FX models a **Kraken X60** motor's electrical behavior (Phoenix can't be told
> it's a Falcon), while our physics model is a Falcon 500. Position and speed are realistic, but the
> **current** readings in the simulator are only rough. Trust current readings on a real motor.

## 2.8 A second controller and the buttons

Our driver controller (port 0) already uses A, B, X and Y for the LEDs. A motor that someone other
than the driver controls (an intake, an arm...) usually goes on the **operator** controller, so we
add one on **port 1**. In `RobotContainer.java`:

```java
import frc.robot.Constants.MotorConstants;
import frc.robot.subsystems.MotorSubsystem;
```

```java
private final MotorSubsystem m_motor = new MotorSubsystem();
```

```java
// TUTORIAL 3: a second controller just for the motor.
private final CommandXboxController m_operatorController =
    new CommandXboxController(OperatorConstants.kOperatorControllerPort);
```

At the end of `configureBindings()`, call a new method, and write it:

```java
configureMotorBindings();
```

```java
/** TUTORIAL 3: buttons and the joystick for the Falcon 500. */
private void configureMotorBindings() {
  // When no other command is using the motor, keep it stopped.
  m_motor.setDefaultCommand(m_motor.stopCommand());

  // A: forward slowly while held. B: reverse slowly while held.
  m_operatorController.a().whileTrue(m_motor.runAtSpeed(MotorConstants.kSlowSpeed));
  m_operatorController.b().whileTrue(m_motor.runAtSpeed(-MotorConstants.kSlowSpeed));

  // Buttons on the dashboard too (handy for testing).
  SmartDashboard.putData("Motor/Stop", m_motor.stopCommand());
  SmartDashboard.putData("Motor/Zero position", m_motor.zeroPosition());
}
```

`-MotorConstants.kSlowSpeed` is `-0.1`: the same speed, backward.

## 2.9 Try it

The finished project's `simgui-ds.json` already connects **Keyboard 1** to **Joystick[1]**. If
you're using your own project, drag **Keyboard 1** from **System Joysticks** onto **Joystick[1]**
in the **Joysticks** window (like you did for Keyboard 0 in [GS-7](README.md#gs-7-use-the-keyboard-as-an-xbox-controller)).

Keyboard 1's buttons are **M** (A), **,** (B), **.** (X) and **/** (Y).

1. Run the simulator and set **Robot State → Teleoperated**. (Motors only move when the robot is
   **enabled**; that's a safety rule built into FRC.)
2. In **Other Devices**, open **Talon FX (v6)[2]**. That's your motor (`[2]` is the CAN ID).
3. Click on the simulator window, then **hold M**. In **NetworkTables → SmartDashboard → Motor**:
   **Command** says `Run at 0.1`, **Applied Voltage** is about 1.2 V (10% of 12 V),
   **Velocity** climbs to about 10 rotations per second, and **Position** counts up.
4. Let go. **Command** goes back to `Stopped` and the motor stops.
5. **Hold ,** (comma): everything goes negative. The motor spins backward and Position counts down.

![Holding M: the motor runs at 10% forward, Applied Voltage 1.2, Command "Run at 0.1"](images/motor-slow-forward-full.png)

![Talon FX (v6)[2] in Other Devices: supply voltage 12, duty cycle 0.1, motor voltage 1.2](images/motor-other-devices.png)

![Holding comma: Applied Voltage -1.2, Command "Run at -0.1"](images/motor-reverse-full.png)

**Real robot:** clamp the motor down, check the CAN ID is 2, deploy, enable, and tap A. It should
turn gently. If it spins the "wrong" way, that's what `Inverted` is for.

---

## Check your understanding

1. What does `runEnd(() -> setSpeed(speed), this::stop)` do when you release the button? <details><summary>Answer</summary>The command ends, so the second part (`stop`) runs and the motor stops</details>
2. Why is `stopCommand()` the default command? <details><summary>Answer</summary>So the motor is told to stop whenever no other command is using it</details>
3. Why do we set the configuration in code instead of only in Tuner X? <details><summary>Answer</summary>A replacement motor gets the same settings automatically when the code starts</details>
4. At 10% duty cycle with a 12 V battery, about what voltage does the motor get? <details><summary>Answer</summary>About 1.2 V</details>
5. What part of the simulation do *we* have to supply, and what does Phoenix do? <details><summary>Answer</summary>We supply the physics (how the motor moves); Phoenix simulates the Talon FX itself</details>

---

[← Chapter 1](01-Motor-Basics.md) · **Chapter 2** · [Chapter 3: Drive it with a joystick →](03-Joystick-Control.md)

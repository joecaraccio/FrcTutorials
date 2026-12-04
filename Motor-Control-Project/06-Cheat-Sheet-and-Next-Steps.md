# Chapter 6: Troubleshooting, Cheat Sheet & Next Steps

[← Chapter 5](05-PID-Tuning.md) · **Chapter 6** · [Back to Motor Project home](README.md)

> Also see [Getting Started GS-9](README.md#gs-9-if-something-goes-wrong),
> the [LED troubleshooting table](../LED-Project/06-Cheat-Sheet-and-Next-Steps.md#troubleshooting)
> and the [distance sensor troubleshooting table](../ToF-Sensor-Project/05-Cheat-Sheet-and-Next-Steps.md#troubleshooting).

## Contents

- [Troubleshooting](#troubleshooting)
- [Using a real Falcon 500](#using-a-real-falcon-500)
- [Cheat sheet: Phoenix 6 TalonFX](#cheat-sheet-phoenix-6-talonfx)
- [Cheat sheet: control requests](#cheat-sheet-control-requests)
- [Cheat sheet: PID gains](#cheat-sheet-pid-gains)
- [Cheat sheet: simulator keyboard](#cheat-sheet-simulator-keyboard)
- [Where everything lives in the finished project](#where-everything-lives-in-the-finished-project)
- [Next steps](#next-steps)
- [Links](#links)

---

## Troubleshooting

| Problem | Likely cause | Fix |
|---|---|---|
| `package com.ctre.phoenix6 does not exist` | Phoenix 6 vendordep not installed | [2.1](02-Spin-With-Buttons.md#21-install-the-phoenix-6-vendor-library): install it while online |
| Motor doesn't move at all (sim or real) | Robot is **disabled** | Set **Teleoperated** / enable in the Driver Station |
| Buttons on Keyboard 1 do nothing | Keyboard 1 isn't on Joystick[1], or the sim window isn't focused | Drag **Keyboard 1** onto **Joystick[1]**; click the sim window first |
| **Motor/Command** shows `Stopped` while you hold a button | Wrong key/button | M = A, `,` = B, `.` = X, `/` = Y on Keyboard 1 |
| Motor runs forever after letting go | The command doesn't stop the motor when it ends | Use `runEnd(..., this::stop)`, and give the subsystem a stop default command |
| Joystick makes the motor creep | No deadband | `MathUtil.applyDeadband(...)` ([3.2](03-Joystick-Control.md#32-deadband-ignore-tiny-movements)) |
| Stick up makes it go backward | Xbox Y axis is negative when up | Use `-getLeftY()` |
| The joystick only reads once / never changes | Passed a `double` instead of a supplier | Pass `() -> -m_operatorController.getLeftY()` |
| Position control does nothing | kP is 0, or the robot is disabled | Check **Motor/PID/kP**; enable |
| Overshoots and wobbles | kP too high, no kD | Lower kP or add kD ([5.5](05-PID-Tuning.md#55-step-2-add-kd-to-stop-the-overshoot)) |
| Stops a little short (real mechanism) | Friction or gravity | Small kI, or a feedforward ([5.6](05-PID-Tuning.md#56-what-about-ki)) |
| Buzzing / jittery when holding position | kD (or kP) too high | Lower kD |
| Changed gains on the dashboard, nothing happened | Not pressing Enter, or the code doesn't read them | Press Enter; check `updateGainsFromDashboard()` runs in `periodic()` |
| Gains reset after restarting | Dashboard values aren't saved | Copy them into `Constants.java` ([5.7](05-PID-Tuning.md#57-save-your-gains)) |
| Real motor: Phoenix "device not found" / no values | Wrong CAN ID, CAN wiring, or no power | Check with Phoenix Tuner X; ID must be **2** |
| Real motor: spins the wrong way | Mounted the other way | Change `config.MotorOutput.Inverted` |
| Real motor: hits a current limit / browns out | Limit too low for the job, or a stalled mechanism | Check what's stuck first; raise the limit only with a mentor |
| Simulator: current readings look odd | The sim Talon FX models a Kraken X60 electrically | Normal; trust current on a real motor ([2.7](02-Spin-With-Buttons.md#27-simulate-the-motor)) |

## Using a real Falcon 500

1. **Firmware and CAN ID:** with **Phoenix Tuner X**, update the Talon FX firmware and set its ID to **2**.
2. **Mount it:** clamp the motor down; nothing loose on the shaft. Safety glasses on.
3. **Deploy** the code, open a dashboard (Elastic, Shuffleboard or AdvantageScope) and find the `Motor/` values.
4. **Enable** and test in this order: A (slow forward), B (slow reverse), the stick, then X (10
   rotations). Say "Enabling!" first and keep a hand on **Enter** (disable).
5. **Re-tune:** the real motor has friction and inertia the simulator doesn't know exactly. Start with
   the Chapter 5 gains and adjust.

## Cheat sheet: Phoenix 6 TalonFX

`import com.ctre.phoenix6.hardware.TalonFX;`

| Code | What it does |
|---|---|
| `new TalonFX(canId)` | Connect to a Talon FX (Falcon 500, Kraken...) |
| `getConfigurator().apply(config)` | Send a whole `TalonFXConfiguration` (resets anything not set) |
| `getConfigurator().apply(slot0Configs)` | Send just one part of the configuration |
| `setControl(request)` | Tell the motor what to do |
| `setPosition(0)` | Call the current spot "0 rotations" (zeroing) |
| `getPosition()` | Position in rotations (a `StatusSignal`) |
| `getVelocity()` | Speed in rotations per second |
| `getMotorVoltage()` | Volts going to the motor |
| `getStatorCurrent()` / `getSupplyCurrent()` | Current in the motor / from the battery |
| `getClosedLoopError()` | The PID loop's error |
| `BaseStatusSignal.refreshAll(a, b, ...)` | Get fresh values for several signals at once |
| `signal.getValueAsDouble()` | The signal's value as a number |
| `getSimState()` | The simulation interface (`TalonFXSimState`) |

Configuration fields used in this tutorial:

| Field | Our value |
|---|---|
| `MotorOutput.NeutralMode` | `NeutralModeValue.Brake` |
| `MotorOutput.Inverted` | `InvertedValue.CounterClockwise_Positive` |
| `CurrentLimits.SupplyCurrentLimit` / `...Enable` | 30 A / `true` |
| `Slot0.kP` / `kI` / `kD` | 5 / 0 / 0.15 |

## Cheat sheet: control requests

`import com.ctre.phoenix6.controls.*;`

| Request | Means | Example |
|---|---|---|
| `DutyCycleOut` | Fraction of battery, −1 to 1 | `new DutyCycleOut(0).withOutput(0.1)` |
| `VoltageOut` | Volts | `new VoltageOut(0).withOutput(2.0)` |
| `PositionVoltage` | Go to a position (PID output in volts) | `new PositionVoltage(0).withSlot(0).withPosition(10)` |
| `VelocityVoltage` | Spin at a speed (rps), PID in volts | Flywheels, shooters |
| `MotionMagicVoltage` | Go to a position along a smooth speed profile | Arms, elevators |
| `NeutralOut` | Stop (using the configured brake/coast) | `new NeutralOut()` |

Add `.withEnableFOC(false)` unless your team has a Phoenix Pro license.

## Cheat sheet: PID gains

| Gain | Units (position control, volts) | Raise it when | Lower it when |
|---|---|---|---|
| kP | volts per rotation of error | too slow | overshoots / oscillates |
| kI | volts per (rotation × second) | stops short (friction, gravity) | big slow overshoots |
| kD | volts per (rotation per second) | overshoots | jittery / buzzing / sluggish at the end |

Tuning order: **kP** until it just overshoots → **kD** until the overshoot is gone → **kI** only if needed.

## Cheat sheet: simulator keyboard

| Keyboard 1 key | Operator Xbox | Does |
|---|---|---|
| M | A (hold) | 10% forward |
| , (comma) | B (hold) | 10% reverse |
| . (period) | X (press) | Go to 10 rotations and hold |
| / (slash) | Y (press) | Go to 0 rotations and hold |
| I / K | Left stick up / down | Joystick drive (up to 30%) |

Keyboard 0 (Z, X, C, V) still controls the LEDs from Tutorials 1 and 2.

## Where everything lives in the finished project

```text
MotorTutorial/
├── vendordeps/
│   ├── Phoenix6-frc2026-latest.json         <- CTRE Phoenix 6
│   └── playingwithfusion2026.json           <- from Tutorial 2
├── src/main/java/frc/robot/
│   ├── Constants.java                       <- MotorConstants: CAN ID, speeds, PID gains
│   ├── RobotContainer.java                  <- operator controller + configureMotorBindings()
│   ├── subsystems/
│   │   ├── MotorSubsystem.java              <- the Falcon 500: commands, telemetry, tuning, sim
│   │   ├── DistanceSensorSubsystem.java     <- Tutorial 2
│   │   └── LEDSubsystem.java                <- Tutorial 1
│   ├── led/                                 <- Tutorial 1 state machine
│   └── checkpoints/chapter2, 3, 4/          <- finished code for those chapters
└── src/test/java/frc/robot/
    ├── led/LEDStateMachineTest.java
    └── subsystems/DistanceSensorMathTest.java, MotorMathTest.java
```

## Next steps

- **Add a gearbox:** set `config.Feedback.SensorToMechanismRatio` to your gear ratio (e.g. 10 for
  10:1), and positions are reported in **mechanism** rotations instead of motor rotations.
- **Motion Magic:** swap `PositionVoltage` for `MotionMagicVoltage` to move along a smooth speed
  profile instead of "full power, then brake". Great for arms and elevators.
- **Feedforward:** add `kS` (to overcome friction), `kV` (volts per rps) and, for arms and
  elevators, `kG` (to hold against gravity) to Slot 0. They let the PID do less work.
- **Velocity control:** `VelocityVoltage` keeps a flywheel at an exact speed.
- **Connect the systems:** use `isAtTarget()` to light the LEDs green when the motor arrives, or
  run the motor until the Time of Flight sensor sees a game piece (an automatic intake!).
- **Try WPILib's interactive PID tutorials** (link below) to build intuition on a flywheel and an arm.

## Links

- [CTRE Phoenix 6 documentation](https://v6.docs.ctr-electronics.com/en/stable/)
- [Phoenix 6: control requests](https://v6.docs.ctr-electronics.com/en/stable/docs/api-reference/api-usage/control-requests.html)
- [Phoenix 6: closed-loop control and gains](https://v6.docs.ctr-electronics.com/en/stable/docs/api-reference/device-specific/talonfx/closed-loop-requests.html)
- [Phoenix 6: simulation](https://v6.docs.ctr-electronics.com/en/stable/docs/api-reference/simulation/simulation-intro.html)
- [Phoenix Tuner X](https://v6.docs.ctr-electronics.com/en/stable/docs/tuner/index.html)
- [WPILib: Introduction to PID](https://docs.wpilib.org/en/stable/docs/software/advanced-controls/introduction/introduction-to-pid.html)
- [WPILib: Tuning tutorials (interactive)](https://docs.wpilib.org/en/stable/docs/software/advanced-controls/introduction/tutorial-intro.html)
- [WPILib: Joysticks](https://docs.wpilib.org/en/stable/docs/software/basic-programming/joystick.html)

---

[← Chapter 5](05-PID-Tuning.md) · **Chapter 6** · [Back to Motor Project home](README.md)

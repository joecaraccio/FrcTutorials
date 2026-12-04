# Chapter 5: Troubleshooting, Cheat Sheet & Next Steps

[← Chapter 4](04-Game-Piece-Sensor.md) · **Chapter 5** · [Back to ToF Project home](README.md)

> Also see the general problems table in [Getting Started GS-9](README.md#gs-9-if-something-goes-wrong)
> and the [LED troubleshooting table](../LED-Project/06-Cheat-Sheet-and-Next-Steps.md#troubleshooting).

## Contents

- [Troubleshooting](#troubleshooting)
- [Using the real sensor on a robot](#using-the-real-sensor-on-a-robot)
- [Cheat sheet: TimeOfFlight (Playing With Fusion)](#cheat-sheet-timeofflight-playing-with-fusion)
- [Cheat sheet: SimDevice](#cheat-sheet-simdevice)
- [Cheat sheet: Triggers](#cheat-sheet-triggers)
- [Cheat sheet: simulator keyboard](#cheat-sheet-simulator-keyboard)
- [Where everything lives in the finished project](#where-everything-lives-in-the-finished-project)
- [Next steps](#next-steps)
- [Links](#links)

---

## Troubleshooting

| Problem | Likely cause | Fix |
|---|---|---|
| `package com.playingwithfusion does not exist` | Vendordep not installed | [2.1](02-Reading-the-Sensor.md#21-install-the-playing-with-fusion-vendor-library): install `playingwithfusion2026.json` while online |
| Build fails downloading `PlayingWithFusion-java` | Offline on the first build | Connect to the internet and build once; after that it's cached |
| No **TimeOfFlight[1]** in **Other Devices** | Subsystem never created, or the window is closed | Create `new DistanceSensorSubsystem()` in `RobotContainer`; open **Hardware → Other Devices** |
| Typed a number but nothing changed | Didn't press **Enter**, or typed into the wrong box | Click the **Range (mm)** box, type, press **Enter** |
| Keys type into the Range box instead of pressing buttons | The text box still has focus | Click an empty part of the simulator window first |
| LEDs flicker between green and the alliance color | Reading is right at the threshold | Use `.debounce(...)`, or move the threshold away from the real distance |
| Robot thinks it has a game piece when nothing is there | Not checking `isRangeValid()` | Use `isObjectWithin(...)`, which checks validity ([3.2](03-Proximity-Light.md#32-ask-a-question-isobjectwithin)) |
| `NullPointerException` on startup in `RobotContainer` | A Trigger field uses `m_distanceSensor` before it's created | Declare `m_hasGamePiece` **after** `m_distanceSensor` ([4.3](04-Game-Piece-Sensor.md#43-replace-the-fake-game-piece)) |
| Nothing ever turns green in the proximity light | `if` checks in the wrong order | Check the smallest distance first ([3.3](03-Proximity-Light.md#33-turn-a-distance-into-a-color)) |
| Real robot: distance is always 0 / never valid | Wrong CAN ID, no power, or CAN wiring problem | Check the ID on the PWF config page, the power wires, and the yellow/green CAN wires |
| Real robot: readings jump around a lot | Bright light, dark or shiny target, or target too far | Use `Short` mode, a longer sample time, point at a matte surface, or shade the sensor |
| Real robot: **ToF/Status** says `SigmaHigh` or `ReturnSignalLow` | The sensor isn't confident (weak or noisy return) | Same as above. These readings come back invalid, which is why we check validity |
| Real robot: other CAN devices stop working when the sensor is added | Duplicate ID or a broken CAN chain | Check IDs; tug-test every CAN connection ([1.2](01-CAN-and-ToF-Basics.md#12-wiring-a-can-bus)) |

## Using the real sensor on a robot

Your code already works on a real robot. `SimDevice.create(...)` returns `null` there, so
`periodic()` reads the real sensor. Before you deploy:

1. **Power and CAN:** wire the sensor's power to a 12 V source (6–16 V) and its CAN to the bus, following
   PWF's wiring guide. Ask a mentor to check it.
2. **CAN ID:** set it to match `DistanceSensorConstants.kCanId` (see [1.6](01-CAN-and-ToF-Basics.md#16-setting-the-sensors-can-id)).
3. **Mount it** pointing across the intake, where a game piece will block it, and not at a shiny surface.
4. **Measure:** deploy, open a dashboard, and watch **ToF/Distance (mm)** with and without a game
   piece. Set `kGamePieceThresholdMm` between the two numbers.
5. **Check** **ToF/Status** if readings are invalid.

## Cheat sheet: TimeOfFlight (Playing With Fusion)

`import com.playingwithfusion.TimeOfFlight;`

| Code | What it does |
|---|---|
| `new TimeOfFlight(canId)` | Connect to the sensor with that CAN ID |
| `setRangingMode(RangingMode.Short, sampleTimeMs)` | `Short` (~1.3 m), `Medium` (~2.9 m) or `Long` (3.5 m+); sample time 24–1000 ms |
| `getRange()` | Distance in **millimeters** |
| `isRangeValid()` | `true` if the last measurement is trustworthy |
| `getStatus()` | Why a reading is (in)valid: `Valid`, `SigmaHigh`, `ReturnSignalLow`, `ReturnPhaseBad`, `HardwareFailure`, `WrappedTarget`, `InternalError`, `Invalid` |
| `getRangeSigma()` | How noisy the measurement is (standard deviation, mm) |
| `getAmbientLightLevel()` | How much background infrared light it sees |
| `identifySensor()` | Blink the sensor's LED so you can find it |
| `setRangeOfInterest(...)` | Narrow the sensor's field of view (advanced) |

## Cheat sheet: SimDevice

`import edu.wpi.first.hal.*;`

| Code | What it does |
|---|---|
| `SimDevice.create("Name", index)` | Make a pretend device. Shows as `Name[index]` in **Other Devices**. Returns `null` on a real robot |
| `device.createDouble("Label", Direction.kInput, start)` | A number you type in the simulator |
| `device.createBoolean("Label", Direction.kInput, start)` | A true/false you pick in the simulator |
| `Direction.kOutput` | A value the code writes and the simulator only shows |
| `simDouble.get()` / `simDouble.set(x)` | Read / write the value |

## Cheat sheet: Triggers

| Code | What it does |
|---|---|
| `new Trigger(() -> someBoolean())` | A Trigger from any true/false question |
| `trigger.debounce(0.1)` | Must stay true for 0.1 s before it becomes true |
| `trigger.debounce(0.1, DebounceType.kBoth)` | Debounce both turning on and turning off |
| `trigger.getAsBoolean()` | Is it true right now? |
| `trigger.onTrue(cmd)` / `whileTrue(cmd)` / `onFalse(cmd)` | Run commands, exactly like buttons |
| `trigger.and(other)` / `.or(other)` / `.negate()` | Combine Triggers |

## Cheat sheet: simulator keyboard

Keyboard 0 → Joystick[0] (the Xbox controller):

| Key | Xbox | Does |
|---|---|---|
| Z | A | Intake animation (hold) |
| X | B | Distance gauge (hold) |
| C | X | Scoring animation (hold) |
| V | Y | Proximity light (hold) |

The distance itself is typed into **Other Devices → TimeOfFlight[1] → Range (mm)**.

## Where everything lives in the finished project

```text
ToFTutorial/
├── vendordeps/playingwithfusion2026.json     <- the PWF vendor library
├── src/main/java/frc/robot/
│   ├── Constants.java                        <- DistanceSensorConstants (CAN ID, thresholds)
│   ├── RobotContainer.java                   <- hasGamePiece Trigger, proximity light, gauge
│   ├── subsystems/
│   │   ├── DistanceSensorSubsystem.java      <- reads the sensor (or the SimDevice)
│   │   └── LEDSubsystem.java                 <- + runPattern(Supplier<LEDPattern>)
│   ├── led/                                  <- the LED state machine from Tutorial 1 (unchanged)
│   └── checkpoints/chapter2, chapter3/       <- finished code for those chapters
└── src/test/java/frc/robot/
    ├── led/LEDStateMachineTest.java          <- Tutorial 1 tests
    └── subsystems/DistanceSensorMathTest.java <- distance math tests
```

## Next steps

Ideas to try:

- **Auto-stop an intake:** `m_distanceSensor.objectWithin(100).onTrue(intake.stop())`.
- **Blue for "too close":** add a fourth color to the proximity light.
- **Two sensors:** add a second sensor with CAN ID 2 to see when the game piece is all the way in.
- **Average the readings:** use WPILib's `LinearFilter.movingAverage(5)` to smooth the distance.
- **Log it:** open **AdvantageScope** and graph `ToF/Distance (mm)` while you move your hand.

**Up next: [Tutorial 3: Motor Control with a Falcon 500](../Motor-Control-Project/README.md).**
You'll use CAN again, this time to drive a motor with buttons and a joystick and make it spin
exactly 10 rotations with a PID controller.

## Links

- [WPILib: CAN devices](https://docs.wpilib.org/en/stable/docs/software/can-devices/index.html)
- [WPILib: Wiring the robot (CAN)](https://docs.wpilib.org/en/stable/docs/zero-to-robot/step-1/how-to-wire-a-robot.html)
- [WPILib: 3rd party libraries](https://docs.wpilib.org/en/stable/docs/software/vscode-overview/3rd-party-libraries.html)
- [WPILib: Binding commands to triggers](https://docs.wpilib.org/en/stable/docs/software/commandbased/binding-commands-to-triggers.html)
- [WPILib: Device simulation (SimDevice)](https://docs.wpilib.org/en/stable/docs/software/wpilib-tools/robot-simulation/device-sim.html)
- [Playing With Fusion](https://www.playingwithfusion.com/)

---

[← Chapter 4](04-Game-Piece-Sensor.md) · **Chapter 5** · [Back to ToF Project home](README.md)

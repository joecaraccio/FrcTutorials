# FRC Tutorials

Step-by-step guides for **brand-new FRC students** learning to program a robot in **Java** with
**WPILib**. Every tutorial runs in the **WPILib simulator**, so you don't need a robot to follow along.

> Written and tested with **WPILib 2026** (GradleRIO `2026.2.1`).

## How these tutorials work

- Each tutorial lives in **its own folder**.
- Each tutorial **starts with the same [Getting Started](Getting-Started/README.md) section**: how to install
  WPILib, create a Java project, open it, build it, launch the simulator, and a Java crash course.
  If you've done it once, you can skip it next time.
- Each tutorial includes a **complete, working, tested project** you can open and run, plus
  **checkpoints** with the finished code for each chapter.
- Screenshots come from the real WPILib simulator running the tutorial's code.

## Tutorials

| # | Tutorial | What you'll build | Level |
|---|---|---|---|
| 0 | [Getting Started](Getting-Started/README.md) | Install WPILib, create/build/simulate a project, Java basics | Start here |
| 1 | [LED Project](LED-Project/README.md) | An LED subsystem: colors, animations, a state machine, and live match info (alliance color, endgame warning) | Beginner |
| 2 | [Time of Flight Sensor Project](ToF-Sensor-Project/README.md) | CAN basics, a Playing With Fusion distance sensor, and LEDs that react to distance | Beginner |
| 3 | [Motor Control Project](Motor-Control-Project/README.md) | A Falcon 500 over CAN: buttons, a joystick, position control (10 rotations), and PID tuning | Beginner |

**Do them in order.** Each tutorial starts from the finished code of the one before it, so by the end
you have one robot project with LEDs, a sensor and a motor working together.

### LED Project chapters

1. [How addressable LEDs work](LED-Project/01-LED-Basics.md): wiring, strip length, LED numbering
2. [Your first colors](LED-Project/02-First-Colors.md): a subsystem, one color, another color on a button
3. [Animations](LED-Project/03-Animations.md): blink, breathe, rainbow, scrolling, gradients, your own animation
4. [A state machine](LED-Project/04-State-Machine.md): states, rules, and timed transitions
5. [Real robot logic](LED-Project/05-Real-Robot-Logic.md): FMS, alliance, match time, priorities, unit tests
6. [Troubleshooting, cheat sheet & next steps](LED-Project/06-Cheat-Sheet-and-Next-Steps.md)

![LEDs in the WPILib simulator](LED-Project/images/ch3-rainbow-full.png)

### Time of Flight Sensor Project chapters

1. [CAN and the Time of Flight sensor](ToF-Sensor-Project/01-CAN-and-ToF-Basics.md): the CAN bus, wiring, CAN IDs, how the sensor measures distance
2. [Reading the sensor](ToF-Sensor-Project/02-Reading-the-Sensor.md): vendor libraries, a sensor subsystem, seeing the value in the simulator
3. [Simple control: a proximity light](ToF-Sensor-Project/03-Proximity-Light.md): distance thresholds → LED colors
4. [A real game piece sensor](ToF-Sensor-Project/04-Game-Piece-Sensor.md): Triggers, debouncing, a distance gauge, unit tests
5. [Troubleshooting, cheat sheet & next steps](ToF-Sensor-Project/05-Cheat-Sheet-and-Next-Steps.md)

### Motor Control Project chapters

1. [Motors, the Falcon 500 & safety](Motor-Control-Project/01-Motor-Basics.md): duty cycle, encoders, brake/coast, open vs. closed loop, Phoenix Tuner X
2. [Spin it with buttons](Motor-Control-Project/02-Spin-With-Buttons.md): Phoenix 6, a motor subsystem, configuration, simulation
3. [Drive it with a joystick](Motor-Control-Project/03-Joystick-Control.md): axes, deadband, scaling
4. [Position control: go 10 rotations](Motor-Control-Project/04-Position-Control.md): `PositionVoltage`, the error, "at target"
5. [PID tuning](Motor-Control-Project/05-PID-Tuning.md): kP, kI, kD, live tuning, reading graphs
6. [Troubleshooting, cheat sheet & next steps](Motor-Control-Project/06-Cheat-Sheet-and-Next-Steps.md)

![PID tuning: kP = 5, kD = 0.15 reaches 10 rotations quickly with no overshoot](Motor-Control-Project/images/pid-kp-5-kd-0.15.png)

## Repository layout

```text
FrcTutorials/
├── README.md                    <- you are here
├── Getting-Started/             <- the shared Getting Started section (+ its images)
├── LED-Project/
│   ├── README.md                <- start of the LED tutorial (includes Getting Started)
│   ├── 01-...06-*.md            <- chapters
│   ├── images/                  <- screenshots and diagrams
│   └── LedTutorial/             <- the complete WPILib project
├── ToF-Sensor-Project/          <- Tutorial 2 (same layout; project in ToFTutorial/)
├── Motor-Control-Project/       <- Tutorial 3 (same layout; project in MotorTutorial/)
└── tools/
    └── sync_getting_started.py  <- copies Getting-Started into every tutorial README
```

## For contributors: adding a new tutorial

1. Make a new folder, e.g. `Drivetrain-Project/`, with a `README.md`.
2. Put these two lines near the top of that README:

   ```markdown
   <!-- GETTING-STARTED:BEGIN -->
   <!-- GETTING-STARTED:END -->
   ```

3. Run `python3 tools/sync_getting_started.py`. It copies the shared Getting Started section in between.
   Run it again whenever you edit `Getting-Started/README.md` so every tutorial stays the same.
4. Put a full WPILib project in the folder and make sure `./gradlew build` and `./gradlew test` pass.

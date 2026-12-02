# Chapter 6: Troubleshooting, Cheat Sheet & Next Steps

[← Chapter 5](05-Real-Robot-Logic.md) · **Chapter 6** · [Back to LED Project home](README.md)

> Also see the general problems table in [Getting Started GS-9](README.md#gs-9-if-something-goes-wrong).

## Contents

- [Troubleshooting](#troubleshooting)
- [Cheat sheet: hardware classes](#cheat-sheet-hardware-classes)
- [Cheat sheet: LEDPattern](#cheat-sheet-ledpattern)
- [Cheat sheet: commands and buttons](#cheat-sheet-commands-and-buttons)
- [Cheat sheet: DriverStation](#cheat-sheet-driverstation)
- [Cheat sheet: simulator keyboard](#cheat-sheet-simulator-keyboard)
- [Where everything lives in the finished project](#where-everything-lives-in-the-finished-project)
- [Next steps](#next-steps)
- [Links](#links)

---

## Troubleshooting

| Problem | Likely cause | Fix |
|---|---|---|
| No **Addressable LEDs** item / window in the simulator | No `AddressableLED` was created, or it's greyed out | Make sure `RobotContainer` creates `new LEDSubsystem()` and you clicked **Hardware → Addressable LEDs** |
| LED window shows LEDs but they're all black | Forgot `m_led.start()`, or never call `m_led.setData(m_buffer)` | Check the constructor and `periodic()` |
| Colors change in code but not on the LEDs | Painting the buffer but not sending it | `m_led.setData(m_buffer)` must run every loop (in `periodic()`) |
| Animation is frozen | Pattern only applied once | Apply it inside `run(...)` (every loop), not `runOnce(...)` or the constructor |
| LEDs go dark / stop changing when the robot is disabled | Commands are cancelled when disabled | Add `.ignoringDisable(true)` to LED commands |
| Button does nothing | Wrong button, controller not plugged in, or sim window not focused | Check the [keyboard table](#cheat-sheet-simulator-keyboard); click the sim window; is Keyboard 0 on Joystick[0]? |
| Two LED commands fight / flicker | Code writes to the buffer outside of a command, or a command doesn't use `run(...)` from the subsystem | Only paint the buffer from commands made by the LED subsystem (so they *require* it) |
| `IndexOutOfBoundsException` | Used an LED index ≥ length (or < 0) | The last LED is `length - 1` |
| Endgame warning is on the whole time while practicing | `getMatchTime()` returned `-1` and you only checked `<= 20` | Also check `>= 0` ([5.1](05-Real-Robot-Logic.md#51-what-the-robot-knows-about-the-match)) |
| `NoSuchElementException: No value present` | Called `.get()` on an empty `Optional` (usually `getAlliance()`) | Check `.isPresent()` first |
| Real strip: wrong colors (asked for red, got green) | The strip uses a different color order | `m_led.setColorOrder(AddressableLED.ColorOrder.kRGB)` (try the different orders until red is red) |
| Real strip: only the first part lights up | `kLength` too small | Count the LEDs again |
| Real strip: random flickering / wrong colors far down the strip | Power or ground problem | Power from a proper 5V supply, connect grounds, keep the data wire short |
| Real strip: nothing at all | Data wire on the wrong end, or not on a PWM port | Data goes in the end the arrows point *away* from; use the PWM signal pin |
| `java: cannot find symbol` for `Seconds`, `MetersPerSecond`... | Missing static import | `import static edu.wpi.first.units.Units.Seconds;` etc. |

## Cheat sheet: hardware classes

```java
AddressableLED led = new AddressableLED(9);                 // PWM port 9
AddressableLEDBuffer buffer = new AddressableLEDBuffer(60); // 60 LEDs
led.setLength(buffer.getLength());                          // once! (slow)
led.start();                                                // once
led.setData(buffer);                                        // every loop

buffer.setRGB(i, 255, 0, 0);          // LED i to red, by numbers
buffer.setLED(i, Color.kBlue);        // LED i to blue, by name
buffer.setHSV(i, hue, sat, value);    // hue is 0-180 in WPILib!
buffer.getLength();                   // how many LEDs
buffer.getLED(i);                     // what color is LED i?

AddressableLEDBufferView part = buffer.createView(10, 19);  // LEDs 10..19 (both included)
AddressableLEDBufferView flipped = part.reversed();         // same LEDs, numbered backwards
```

## Cheat sheet: LEDPattern

Imports: `edu.wpi.first.wpilibj.LEDPattern`, `edu.wpi.first.wpilibj.util.Color`,
`static edu.wpi.first.units.Units.*` ([API reference](https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/LEDPattern.html))

| Make a pattern | Example |
|---|---|
| Off | `LEDPattern.kOff` |
| Solid color | `LEDPattern.solid(Color.kRed)` |
| Rainbow | `LEDPattern.rainbow(255, 128)` (saturation, brightness: 0-255) |
| Gradient | `LEDPattern.gradient(GradientType.kContinuous, Color.kRed, Color.kBlue)` |
| Steps | `LEDPattern.steps(Map.of(0.0, Color.kRed, 0.5, Color.kBlue))` |
| Progress bar mask | `LEDPattern.progressMaskLayer(() -> fraction0to1)` |

| Change a pattern (chain these!) | Example |
|---|---|
| Blink | `.blink(Seconds.of(0.5))` or `.blink(onTime, offTime)` |
| Blink with a signal | `.synchronizedBlink(() -> someBoolean)` |
| Breathe (fade in/out) | `.breathe(Seconds.of(2))` |
| Brightness | `.atBrightness(Percent.of(50))` |
| Scroll (real speed) | `.scrollAtAbsoluteSpeed(MetersPerSecond.of(1), kLedSpacing)` |
| Scroll (fraction of strip) | `.scrollAtRelativeSpeed(Percent.per(Second).of(25))` |
| Backwards | `.reversed()` |
| Shift | `.offsetBy(5)` |
| Only show where another pattern is lit | `.mask(otherPattern)` |
| Show another pattern where this is off | `.overlayOn(otherPattern)` |
| Mix with another | `.blend(otherPattern)` |

Use it: `pattern.applyTo(buffer)` (or `applyTo(view)`) **every loop**.

## Cheat sheet: commands and buttons

```java
// In the subsystem: command factories
public Command runPattern(LEDPattern p) {
  return run(() -> p.applyTo(m_buffer)).ignoringDisable(true);   // runs every 20ms
}

// In RobotContainer
m_leds.setDefaultCommand(m_leds.runPattern(LEDPattern.solid(Color.kRed)));  // when nothing else runs
m_driverController.b().whileTrue(cmd);      // while held
m_driverController.a().onTrue(cmd);         // start when pressed
m_driverController.y().toggleOnTrue(cmd);   // press to start, press again to stop
m_driverController.x().onFalse(cmd);        // start when released
new Trigger(() -> someBoolean).onTrue(cmd); // any true/false condition can be a trigger
Commands.runOnce(() -> doSomething());      // a command that runs once
```

## Cheat sheet: DriverStation

```java
DriverStation.isDSAttached()      // DS connected?
DriverStation.isEStopped()        // E-stopped?
DriverStation.isEnabled()         // allowed to move?
DriverStation.isAutonomous()      // in auto?
DriverStation.isTeleop()          // in teleop?
DriverStation.isFMSAttached()     // on a real field?
DriverStation.getAlliance()       // Optional<Alliance>: check isPresent()!
DriverStation.getMatchTime()      // seconds left in this period, or -1 if unknown
DriverStation.getGameSpecificMessage()  // game-specific info (some years)
```

## Cheat sheet: simulator keyboard

(after dragging **Keyboard 0** onto **Joystick[0]**, see [GS-7](README.md#gs-7-use-the-keyboard-as-an-xbox-controller))

| Key | Xbox | Used for in this tutorial |
|---|---|---|
| `Z` | A | Ch2: index demo · Ch3: hand-made chase · Ch4/5: intake |
| `X` | B | Ch2: blue · Ch3: progress bar · Ch4/5: toggle the pretend game piece |
| `C` | X | Ch2: split colors · Ch4/5: score |
| `V` | Y | (free for the challenges!) |
| `E` / `R` | left trigger | Ch3: progress bar amount |

## Where everything lives in the finished project

```text
LedTutorial/src/main/java/frc/robot/
├── Main.java                     <- pick which checkpoint to run
├── Robot.java                    <- unchanged from the template
├── RobotContainer.java           <- creates the LEDs, buttons, takes the RobotSnapshot
├── Constants.java                <- LEDConstants: port, length, spacing, endgame times
├── subsystems/LEDSubsystem.java  <- owns the hardware, runs the state machine command
├── led/
│   ├── LEDState.java             <- every state + its pattern
│   ├── LEDStateMachine.java      <- layer 1 (game piece) + layer 2 (overrides)
│   └── RobotSnapshot.java        <- everything the LEDs need to know, in one record
└── checkpoints/                  <- finished code for chapters 2, 3 and 4
LedTutorial/src/test/java/frc/robot/led/
└── LEDStateMachineTest.java      <- unit tests
```

## Next steps

- **Do the challenges** at the end of Chapters [2](02-First-Colors.md#challenges), [3](03-Animations.md#challenges),
  [4](04-State-Machine.md#challenges) and [5](05-Real-Robot-Logic.md#challenges).
- **Several sections of strip:** make one view per side of the robot, and give each side its own pattern.
- **Use real sensors:** a beam break (`DigitalInput`) for the game piece, a limit switch for "at the top".
- **Tell the driver about other subsystems:** *"shooter is up to speed"* is a classic LED state.
- **Log it:** look up AdvantageScope and WPILib's data logging to record LED states during matches.
- Read the official [Addressable LEDs](https://docs.wpilib.org/en/stable/docs/software/hardware-apis/misc/addressable-leds.html) page again. You'll understand all of it now!

## Links

| Topic | Link |
|---|---|
| WPILib docs: Addressable LEDs | https://docs.wpilib.org/en/stable/docs/software/hardware-apis/misc/addressable-leds.html |
| `LEDPattern` API | https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/LEDPattern.html |
| `Color` API (all named colors) | https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/util/Color.html |
| `DriverStation` API | https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/DriverStation.html |
| Command-based programming | https://docs.wpilib.org/en/stable/docs/software/commandbased/index.html |
| Binding commands to buttons | https://docs.wpilib.org/en/stable/docs/software/commandbased/binding-commands-to-triggers.html |
| Units library | https://docs.wpilib.org/en/stable/docs/software/basic-programming/java-units.html |
| Simulation GUI | https://docs.wpilib.org/en/stable/docs/software/wpilib-tools/robot-simulation/simulation-gui.html |
| Unit testing | https://docs.wpilib.org/en/stable/docs/software/wpilib-tools/robot-simulation/unit-testing.html |
| Deploying code | https://docs.wpilib.org/en/stable/docs/software/vscode-overview/deploying-robot-code.html |

---

[← Chapter 5](05-Real-Robot-Logic.md) · **Chapter 6** · [Back to LED Project home](README.md)

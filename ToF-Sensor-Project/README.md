# Time of Flight Sensor Project: Measure Distance over CAN

Add a **Playing With Fusion Time of Flight (ToF) distance sensor** to the robot from the
[LED Project](../LED-Project/README.md). You'll learn what the **CAN bus** is, read a distance in
millimeters, watch it change live, and make the LEDs react: green when a game piece is in the
intake, yellow when something is close, red when nothing is there.

![The finished project in the simulator: the sensor sees a game piece at 60mm and the LEDs turn green](images/tof-has-piece-full.png)

> **This is Tutorial 2.** It continues from the **finished code of Tutorial 1**
> ([LED Project](../LED-Project/README.md)). If you haven't done Tutorial 1, either do it first or
> start from the copy of its finished code in [`../LED-Project/LedTutorial/`](../LED-Project/LedTutorial/).
> Everything you built there (the `LEDSubsystem`, the LED state machine) is still used here.

**What you'll build, step by step:**

| | Chapter | You will learn |
|---|---|---|
| 0 | [Getting Started](#getting-started-read-this-first-every-tutorial-uses-it) (below) | Install WPILib, create, build and simulate a Java project, Java basics |
| 1 | [CAN and the Time of Flight sensor](01-CAN-and-ToF-Basics.md) | What CAN is, wiring, CAN IDs, how a ToF "lidar" sensor measures distance |
| 2 | [Reading the sensor](02-Reading-the-Sensor.md) | Install a vendor library, write a `DistanceSensorSubsystem`, see the value live in the simulator |
| 3 | [Simple control: a proximity light](03-Proximity-Light.md) | Use `if` / `else if` / `else` to turn a distance into an LED color |
| 4 | [A real game piece sensor](04-Game-Piece-Sensor.md) | Replace the fake game-piece button with the sensor, `Trigger`, debouncing, a distance gauge, unit tests |
| 5 | [Troubleshooting, cheat sheet & next steps](05-Cheat-Sheet-and-Next-Steps.md) | Quick reference, common mistakes, using the real sensor |

**Finished code:** the complete, working, tested project is in [`ToFTutorial/`](ToFTutorial/).
It includes a **checkpoint** for the end of chapters 2 and 3. See [Using the finished code](#using-the-finished-code).

**Official docs for this topic:**
[CAN devices in FRC (WPILib)](https://docs.wpilib.org/en/stable/docs/software/can-devices/index.html)
· [Wiring the CAN bus (WPILib)](https://docs.wpilib.org/en/stable/docs/zero-to-robot/step-1/how-to-wire-a-robot.html)
· [3rd party libraries / vendordeps (WPILib)](https://docs.wpilib.org/en/stable/docs/software/vscode-overview/3rd-party-libraries.html)
· [Playing With Fusion](https://www.playingwithfusion.com/) (sensor part number **SEN-36005**)

---

## Table of contents

- [Getting Started (read this first, every tutorial uses it)](#getting-started-read-this-first-every-tutorial-uses-it)
- [Using the finished code](#using-the-finished-code)
- [Chapter 1: CAN and the Time of Flight sensor](01-CAN-and-ToF-Basics.md)
- [Chapter 2: Reading the sensor](02-Reading-the-Sensor.md)
- [Chapter 3: Simple control: a proximity light](03-Proximity-Light.md)
- [Chapter 4: A real game piece sensor](04-Game-Piece-Sensor.md)
- [Chapter 5: Troubleshooting, cheat sheet & next steps](05-Cheat-Sheet-and-Next-Steps.md)

---

<!-- GETTING-STARTED:BEGIN -->
## Getting Started (read this first, every tutorial uses it)

> **Who this is for:** brand-new FRC programmers. You do not need to know Java yet.
> **Time:** about 45 minutes the first time (mostly waiting for downloads).
> **Season:** written and tested with **WPILib 2026** (GradleRIO `2026.2.1`). Newer versions work almost the same way.

### Getting Started: table of contents

- [GS-1. What you need](#gs-1-what-you-need)
- [GS-2. Install WPILib](#gs-2-install-wpilib)
- [GS-3. Create a new Java robot project](#gs-3-create-a-new-java-robot-project)
- [GS-4. Open the project and look around](#gs-4-open-the-project-and-look-around)
- [GS-5. Build the code](#gs-5-build-the-code)
- [GS-6. Launch the simulator](#gs-6-launch-the-simulator)
- [GS-7. Use the keyboard as an Xbox controller](#gs-7-use-the-keyboard-as-an-xbox-controller)
- [GS-8. Java crash course (just enough for FRC)](#gs-8-java-crash-course-just-enough-for-frc)
- [GS-9. If something goes wrong](#gs-9-if-something-goes-wrong)

---

### GS-1. What you need

| Thing | Why | Required? |
|---|---|---|
| A Windows, macOS, or Linux computer | To write and run the code | Yes |
| About 5 GB of free disk space | WPILib includes Java, VS Code and tools | Yes |
| Internet (only for the first install + first build) | Downloads WPILib and libraries | Yes |
| [WPILib installer](https://github.com/wpilibsuite/allwpilib/releases) | Gives you **WPILib VS Code**, Java, and the simulator | Yes |
| [FRC Game Tools](https://docs.wpilib.org/en/stable/docs/zero-to-robot/step-2/frc-game-tools.html) (Driver Station) | Driving a **real** robot (Windows only) | No, not for the simulator |
| A real robot + LED strip | Seeing it in real life | No! Everything in these tutorials runs in the simulator |

### GS-2. Install WPILib

Full official guide with screenshots: **[WPILib Installation Guide](https://docs.wpilib.org/en/stable/docs/zero-to-robot/step-2/wpilib-setup.html)**

1. Go to the [WPILib releases page](https://github.com/wpilibsuite/allwpilib/releases) and download the installer for your computer (the newest **2026.x.x** release).
2. Windows: right-click the downloaded `.iso` file and choose **Mount**, then run `WPILibInstaller.exe`.
   macOS / Linux: open the downloaded file and run the installer inside it.
3. Choose **Everything** when it asks what to install.
4. Choose **Install for this User** (easiest; no admin needed).
5. When it asks about VS Code, choose **Download for this computer only**.
6. Wait. It can take 10+ minutes. When it finishes, you will have a desktop shortcut named **"2026 WPILib VS Code"**.

> **Important:** always use the **"2026 WPILib VS Code"** shortcut, not a regular VS Code you may already have.
> The WPILib one has all the FRC tools and the right version of Java built in.

### GS-3. Create a new Java robot project

Official guide with screenshots: **[Creating a Robot Program](https://docs.wpilib.org/en/stable/docs/software/vscode-overview/creating-robot-program.html)**

1. Open **2026 WPILib VS Code**.
2. Press **Ctrl+Shift+P** (Mac: **Cmd+Shift+P**). This opens the *Command Palette*, a search box for commands.
3. Type `WPILib: Create a new project` and press **Enter**. (Or click the red **W** icon in the top-right corner of VS Code.)
4. Fill in the project creator:

   | Field | What to choose |
   |---|---|
   | Project type | **Template** |
   | Language | **java** |
   | Project base | **Command Robot** |
   | Base folder | Somewhere easy to find, for example `Documents/FRC` |
   | Project name | For example `LedTutorial` (no spaces) |
   | Create a new folder? | ✅ checked |
   | Team number | Your team's number (use any number if you don't have one yet) |
   | Enable Desktop Support | ✅ checked (lets us run unit tests on your computer) |

5. Click **Generate Project**.
6. When it asks *"Would you like to open the folder?"* click **Yes (Current Window)**.
7. If VS Code asks *"Do you trust the authors of the files in this folder?"* click **Yes, I trust the authors**.

### GS-4. Open the project and look around

If you closed VS Code, reopen it with **File → Open Folder...** and pick the **project folder** (the one that contains `build.gradle`). Opening the wrong folder is the #1 reason new students see red errors everywhere.

Your project looks like this. You will mostly work in `src/main/java/frc/robot`:

```text
LedTutorial/
├── build.gradle            <- build settings. Don't change this unless a tutorial says so
├── gradlew / gradlew.bat   <- the build tool (used behind the scenes)
├── vendordeps/             <- extra libraries (WPILib's command library is in here)
└── src/
    ├── main/java/frc/robot/
    │   ├── Main.java           <- starts the robot. Don't touch!
    │   ├── Robot.java          <- runs the robot loop every 20ms. We rarely change it
    │   ├── RobotContainer.java <- WHERE YOU WIRE THINGS UP: subsystems + buttons
    │   ├── Constants.java      <- numbers that never change (ports, lengths, speeds)
    │   ├── commands/           <- commands (robot actions)
    │   └── subsystems/         <- subsystems (robot parts: drivetrain, arm, LEDs...)
    └── test/java/              <- unit tests (code that checks your code)
```

**Command-based in one paragraph:** the robot is split into **subsystems** (physical parts like the LEDs, the arm, the drivetrain).
**Commands** are actions that use subsystems ("make the LEDs blue", "raise the arm").
**Triggers** (like buttons) start and stop commands. The **scheduler** runs every 20 milliseconds and makes it all happen.
More: [What is "command-based" programming?](https://docs.wpilib.org/en/stable/docs/software/commandbased/index.html)

### GS-5. Build the code

"Building" turns your Java into something the robot (or simulator) can run, and checks for mistakes.

**Option A (easiest):** press **Ctrl+Shift+P**, type `WPILib: Build Robot Code`, press **Enter**.

**Option B:** click the red **W** in the top-right and pick **Build Robot Code**.

**Option C (terminal):** open **Terminal → New Terminal** and run:

```bash
./gradlew build          # macOS / Linux
.\gradlew.bat build      # Windows
```

You want to see this at the bottom of the terminal:

```text
BUILD SUCCESSFUL in 16s
```

If you see `BUILD FAILED`, scroll up and find the **first** line that says `error:`. It tells you the file and line number.
The first build downloads things from the internet and can take several minutes. After that it's fast.

### GS-6. Launch the simulator

The simulator runs your real robot code on your computer, with a window that shows what the robot "hardware" is doing.

1. Press **Ctrl+Shift+P**, type `WPILib: Simulate Robot Code`, press **Enter**.
2. If it asks which extensions to use, make sure **Sim GUI** is checked and click **OK**.
3. A window called **Robot Simulation** opens. (The code builds first, so give it a moment.)

Official guide: [Simulation GUI](https://docs.wpilib.org/en/stable/docs/software/wpilib-tools/robot-simulation/simulation-gui.html)

The important parts of the simulator window:

| Window | What it does |
|---|---|
| **Robot State** | Pretend Driver Station: **Disconnected**, **Disabled**, **Autonomous**, **Teleoperated**, **Test**. Click one to change mode |
| **FMS** | Pretend field: alliance color (Red 1, Blue 2...), match time, "FMS Attached" |
| **System Joysticks** / **Joysticks** | Plug a real controller or the keyboard into a pretend USB port |
| **NetworkTables** | Every value your code puts on the dashboard (`SmartDashboard.putNumber(...)` etc.) |
| **Hardware** menu | Open windows for hardware your code created, like **Addressable LEDs** |

To see LEDs: click the **Hardware** menu → **Addressable LEDs**.

![The Hardware menu in the WPILib simulator with Addressable LEDs at the top](../Getting-Started/images/sim-hardware-menu.png)

To stop the simulator, close its window (or click the red square ⏹ in VS Code's debug toolbar).

> **Tip:** the simulator remembers where you put windows. That's saved in `simgui-window.json` and `simgui-ds.json` in your project.

### GS-7. Use the keyboard as an Xbox controller

No controller? No problem. In the simulator, **drag "Keyboard 0"** from the **System Joysticks** window and **drop it on "Joystick[0]"** in the **Joysticks** window.

![Dragging Keyboard 0 onto Joystick 0](../Getting-Started/images/sim-drag-keyboard.png)

Now these keys act like an Xbox controller in port 0 (the simulator window must be focused, so click on it first):

| Key | Acts like | Xbox name in code |
|---|---|---|
| **Z** | Button 1 | `A` |
| **X** | Button 2 | `B` |
| **C** | Button 3 | `X` |
| **V** | Button 4 | `Y` |
| **A / D** | Axis 0 | left stick X |
| **W / S** | Axis 1 | left stick Y |
| **E / R** | Axis 2 | left trigger |

> The keys and the Xbox letters don't match (the **X** key is Xbox **B**!). Keep this table handy.
> You can change which keys do what from the simulator's **DS** menu (Keyboard 0 Settings).

### GS-8. Java crash course (just enough for FRC)

Want more? Try [dev.java/learn](https://dev.java/learn/) or the [Java Tutorials: Language Basics](https://docs.oracle.com/javase/tutorial/java/nutsandbolts/index.html).

**Comments** are notes for humans. Java ignores them.

```java
// This is a one-line comment.
/* This is a
   multi-line comment. */
```

**Variables** hold values. You write the *type*, then the *name*.

```java
int ledCount = 60;          // int = whole number
double speed = 0.5;         // double = decimal number
boolean hasGamePiece = false; // boolean = true or false
String name = "Rainbow";    // String = text (capital S!)
final int kPort = 9;        // final = can never change. FRC names these kSomething
```

**If / else** makes decisions.

```java
if (matchTime < 20) {
    System.out.println("Hurry up!");   // prints to the VS Code terminal
} else if (matchTime < 60) {
    System.out.println("Halfway there");
} else {
    System.out.println("Lots of time");
}
// && means AND, || means OR, ! means NOT, == means "is equal to"
```

**For loops** repeat code. This counts `i = 0, 1, 2, ... 59`:

```java
for (int i = 0; i < 60; i++) {
    // do something with LED number i
}
```

**Methods** are named blocks of code you can run (call) again and again.

```java
// "void" means it gives nothing back. "int" means it gives back a whole number.
int addOne(int number) {
    return number + 1;
}
int five = addOne(4);
```

**Classes and objects.** A *class* is a blueprint. An *object* is one thing built from the blueprint with `new`.

```java
AddressableLED led = new AddressableLED(9);   // build an LED object on port 9
led.start();                                  // call one of its methods with a dot
```

**Fields** are variables that belong to an object. WPILib code names them with `m_` ("member"):

```java
public class LEDSubsystem extends SubsystemBase {   // "extends" = is a kind of
    private final AddressableLED m_led = new AddressableLED(9);
}
```

**Imports** tell Java where to find a class. VS Code can add them for you: hover the red squiggle → **Quick Fix** (Ctrl+.) → **Import ...**.

```java
import edu.wpi.first.wpilibj.AddressableLED;
```

**Enums** are a fixed list of named choices:

```java
enum Mood { HAPPY, SAD, EXCITED }
Mood current = Mood.HAPPY;
```

**Switch** picks code based on a value:

```java
switch (current) {
    case HAPPY -> System.out.println(":)");
    case SAD -> System.out.println(":(");
    default -> System.out.println("!!!");
}
```

**Lambdas** are tiny unnamed methods you can hand to other code. FRC uses them *everywhere* for commands.

```java
// "() -> something" means: "here is some code, run it later".
Runnable sayHi = () -> System.out.println("hi");
sayHi.run();

// "this::myMethod" is a shortcut for "() -> this.myMethod()"
```

### GS-9. If something goes wrong

| Problem | Fix |
|---|---|
| Red squiggles everywhere, "cannot find symbol" for WPILib classes | You opened the wrong folder. **File → Open Folder** and pick the folder that has `build.gradle` in it. Then wait for the Java extension to finish loading (bottom status bar) |
| `WPILib:` commands don't show up in Ctrl+Shift+P | You're in regular VS Code. Use the **2026 WPILib VS Code** shortcut |
| First build fails with download / network errors | You need internet the first time. Try again; if your school network blocks it, try another network |
| `BUILD FAILED` with `error: ';' expected` | A missing semicolon. The error tells you the file and line |
| `Joystick Button 2 on port 0 not available, check if controller is plugged in` spam in the terminal | The code is reading a controller that isn't plugged in. Do [GS-7](#gs-7-use-the-keyboard-as-an-xbox-controller). It's only a warning |
| Simulator window never appears | Look at the VS Code terminal for an error. Make sure the build succeeds first |
| Keyboard keys do nothing in the simulator | Click on the simulator window so it has focus, and check Keyboard 0 is on Joystick[0] |

<!-- GETTING-STARTED:END -->

---

## Using the finished code

You'll learn the most by adding the code yourself to **your Tutorial 1 project**. But if you want
to run the finished version:

1. Download this repository (green **Code** button on GitHub → **Download ZIP**, then unzip it), or clone it with
   [Git](https://docs.wpilib.org/en/stable/docs/software/basic-programming/git-getting-started.html).
2. In **2026 WPILib VS Code**: **File → Open Folder...** → pick `ToF-Sensor-Project/ToFTutorial`
   (the folder that contains `build.gradle`).
3. Run **WPILib: Simulate Robot Code** ([GS-6](#gs-6-launch-the-simulator)).
   The project already opens the Addressable LEDs and **Other Devices** windows and plugs Keyboard 0
   into Joystick 0 for you.

> The first build downloads the Playing With Fusion library from the internet, so be online for it.

### Running a chapter checkpoint

The project contains the finished code from the end of chapters 2 and 3 in
`src/main/java/frc/robot/checkpoints/`. To run one, open `Main.java`, put `//` in front of the
normal line and remove the `//` from the checkpoint you want:

```java
public static void main(String... args) {
    // The finished tutorial (Tutorial 2, Chapter 4: Time of Flight sensor + LEDs)
    // RobotBase.startRobot(Robot::new);       // <-- now commented out

    // Chapter 2 checkpoint: read the Time of Flight sensor and show it on the dashboard
    RobotBase.startRobot(() -> new frc.robot.checkpoints.CheckpointRobot(
        frc.robot.checkpoints.chapter2.Chapter2RobotContainer::new));  // <-- now active
    ...
```

Only **one** `startRobot` line may be active at a time.

| Checkpoint | Files |
|---|---|
| Start (= Tutorial 1 finished) | [`../LED-Project/LedTutorial/`](../LED-Project/LedTutorial/) |
| Chapter 2 | [`checkpoints/chapter2/`](ToFTutorial/src/main/java/frc/robot/checkpoints/chapter2/) |
| Chapter 3 | [`checkpoints/chapter3/`](ToFTutorial/src/main/java/frc/robot/checkpoints/chapter3/) |
| Chapter 4 (final) | [`RobotContainer.java`](ToFTutorial/src/main/java/frc/robot/RobotContainer.java), [`subsystems/DistanceSensorSubsystem.java`](ToFTutorial/src/main/java/frc/robot/subsystems/DistanceSensorSubsystem.java), [`Constants.java`](ToFTutorial/src/main/java/frc/robot/Constants.java) |

---

**Next:** [Chapter 1: CAN and the Time of Flight sensor →](01-CAN-and-ToF-Basics.md)

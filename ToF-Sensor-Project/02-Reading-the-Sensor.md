# Chapter 2: Reading the Sensor

[← Chapter 1](01-CAN-and-ToF-Basics.md) · **Chapter 2** · [Chapter 3 →](03-Proximity-Light.md)

Time to write code. By the end of this chapter, the robot reads the distance sensor 50 times a
second and shows the value on the dashboard, and you can change the "distance" yourself in the simulator.

> **Start from:** your finished Tutorial 1 project (or a copy of
> [`LED-Project/LedTutorial`](../LED-Project/LedTutorial/)).
> **Finished code for this chapter:** [`checkpoints/chapter2/`](ToFTutorial/src/main/java/frc/robot/checkpoints/chapter2/).

## Contents

- [2.1 Install the Playing With Fusion vendor library](#21-install-the-playing-with-fusion-vendor-library)
- [2.2 Add the sensor constants](#22-add-the-sensor-constants)
- [2.3 Create the DistanceSensorSubsystem](#23-create-the-distancesensorsubsystem)
- [2.4 Read the sensor every loop](#24-read-the-sensor-every-loop)
- [2.5 Make it work in the simulator (SimDevice)](#25-make-it-work-in-the-simulator-simdevice)
- [2.6 Add the subsystem to RobotContainer](#26-add-the-subsystem-to-robotcontainer)
- [2.7 Try it: see the value](#27-try-it-see-the-value)
- [Check your understanding](#check-your-understanding)

---

## 2.1 Install the Playing With Fusion vendor library

1. Make sure your computer is **online**.
2. In WPILib VS Code press **Ctrl+Shift+P** (**Cmd+Shift+P** on Mac), type **WPILib: Manage Vendor Libraries** and press Enter.
3. Pick **Install new libraries (online)**.
4. Paste this URL and press Enter:

   ```text
   https://www.playingwithfusion.com/frc/playingwithfusion2026.json
   ```

5. If VS Code asks to **build** the project, say **Yes**.

You can also use the **WPILib** icon in the left bar → **Vendor Dependencies**, which shows the
installed libraries and lets you install or update them with a click.

**Check it worked:** your project now has a file `vendordeps/playingwithfusion2026.json`.
If you ever get `package com.playingwithfusion does not exist`, the vendordep is missing.

> This tutorial was tested with PWF library version **2026.5.08**. A newer version should work the same.

## 2.2 Add the sensor constants

Open `Constants.java` and add a new class next to `LEDConstants`:

```java
public static class DistanceSensorConstants {
    /** The CAN ID of the Playing With Fusion Time of Flight sensor. Set it on the PWF config page. */
    public static final int kCanId = 1;

    /** How long each measurement takes, in milliseconds (24 to 1000). Shorter = faster, noisier. */
    public static final double kSampleTimeMs = 24;
}
```

`kSampleTimeMs` is how long the sensor spends on each measurement. **24 ms** is the fastest the
sensor allows, and it's about one reading per robot loop (20 ms). Longer times give smoother readings
but update less often.

## 2.3 Create the DistanceSensorSubsystem

Like the LEDs, the sensor gets its own **subsystem**. Create
`src/main/java/frc/robot/subsystems/DistanceSensorSubsystem.java`:

```java
package frc.robot.subsystems;

import com.playingwithfusion.TimeOfFlight;
import com.playingwithfusion.TimeOfFlight.RangingMode;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.DistanceSensorConstants;

public class DistanceSensorSubsystem extends SubsystemBase {
  // The real sensor. The number is its CAN ID, so the code can find it on the CAN bus.
  private final TimeOfFlight m_sensor = new TimeOfFlight(DistanceSensorConstants.kCanId);

  // The latest reading. We read the sensor ONCE per loop (in periodic) and save it here, so
  // everyone who asks during this loop gets the same answer.
  private double m_distanceMm = 0;
  private boolean m_rangeValid = false;

  public DistanceSensorSubsystem() {
    // Short mode: works up to about 1.3m and isn't bothered much by bright lights.
    m_sensor.setRangingMode(RangingMode.Short, DistanceSensorConstants.kSampleTimeMs);
  }

  public double getDistanceMm() {
    return m_distanceMm;
  }

  public boolean isRangeValid() {
    return m_rangeValid;
  }
}
```

What's new here:

| Code | What it does |
|---|---|
| `new TimeOfFlight(kCanId)` | Connects to the sensor with that CAN ID. Nothing is plugged into a port: the CAN ID is how it's found |
| `setRangingMode(RangingMode.Short, kSampleTimeMs)` | Short range mode ([1.5](01-CAN-and-ToF-Basics.md#15-the-playing-with-fusion-tof-sensor)), 24 ms per measurement |
| `getDistanceMm()` / `isRangeValid()` | "Getter" methods so other code can **ask** for the value without changing it |

## 2.4 Read the sensor every loop

Every subsystem has a `periodic()` method that WPILib calls **every 20 ms** (remember
[Tutorial 1, 1.7](../LED-Project/01-LED-Basics.md#17-why-we-update-every-20-milliseconds)?).
That's the perfect place to read a sensor. Add this to the class:

```java
@Override
public void periodic() {
  m_distanceMm = m_sensor.getRange();      // distance in millimeters
  m_rangeValid = m_sensor.isRangeValid();  // was that a good measurement?

  // Show the values on the dashboard so we can SEE what the sensor sees.
  SmartDashboard.putNumber("ToF/Distance (mm)", m_distanceMm);
  SmartDashboard.putBoolean("ToF/Range Valid", m_rangeValid);
}
```

Why read once and save it, instead of calling `m_sensor.getRange()` everywhere?

- **Everyone gets the same answer** during a loop. If the LEDs and an intake each called
  `getRange()` separately, they might get two different numbers and disagree.
- It's **one place** to change if you swap sensors.
- It makes the simulator trick in the next section easy.

The `"ToF/..."` names make a **folder** called `ToF` on the dashboard, keeping things tidy.

## 2.5 Make it work in the simulator (SimDevice)

There's a catch: the PWF library **doesn't simulate the sensor**. In the simulator, `getRange()`
never gives you a useful distance, so we can't test anything.

WPILib has a tool for this: a **`SimDevice`**. It's a pretend device that shows up in the
simulator's **Other Devices** window, with values you can **type in**. On a real robot,
`SimDevice.create(...)` returns `null`, so the pretend device doesn't exist there.

Add these imports:

```java
import edu.wpi.first.hal.SimBoolean;
import edu.wpi.first.hal.SimDevice;
import edu.wpi.first.hal.SimDevice.Direction;
import edu.wpi.first.hal.SimDouble;
```

Add these fields under `m_sensor`:

```java
// Simulator-only pretend sensor. On a real robot SimDevice.create(...) returns null.
private final SimDevice m_simDevice = SimDevice.create("TimeOfFlight", DistanceSensorConstants.kCanId);
private SimDouble m_simRangeMm;
private SimBoolean m_simRangeValid;
```

Create the two values in the constructor:

```java
if (m_simDevice != null) {
  // kInput means "the simulator user types this in".
  m_simRangeMm = m_simDevice.createDouble("Range (mm)", Direction.kInput, 500.0);
  m_simRangeValid = m_simDevice.createBoolean("Range Valid", Direction.kInput, true);
}
```

And change `periodic()` so it reads from the pretend sensor in the simulator and the real one on a robot:

```java
@Override
public void periodic() {
  if (m_simDevice != null) {
    // Simulator: use the values typed into the "Other Devices" window.
    m_distanceMm = m_simRangeMm.get();
    m_rangeValid = m_simRangeValid.get();
  } else {
    // Real robot: ask the sensor.
    m_distanceMm = m_sensor.getRange();
    m_rangeValid = m_sensor.isRangeValid();
  }

  SmartDashboard.putNumber("ToF/Distance (mm)", m_distanceMm);
  SmartDashboard.putBoolean("ToF/Range Valid", m_rangeValid);
  if (m_simDevice == null) {
    // On a real robot, also show WHY a reading is invalid (e.g. "SigmaHigh" or "ReturnSignalLow").
    SmartDashboard.putString("ToF/Status", m_sensor.getStatus().name());
  }
}
```

Now you see why we read the sensor in **one place**: only `periodic()` needed to know about the
simulator. Everything else just calls `getDistanceMm()`.

## 2.6 Add the subsystem to RobotContainer

Open `RobotContainer.java`, import the subsystem and create it next to the LEDs:

```java
import frc.robot.subsystems.DistanceSensorSubsystem;
```

```java
private final LEDSubsystem m_leds = new LEDSubsystem();
private final DistanceSensorSubsystem m_distanceSensor = new DistanceSensorSubsystem();
```

Creating the subsystem is enough for `periodic()` to start running. You don't need any buttons yet.
Keep everything else from Tutorial 1 (including **B** toggling the pretend game piece). We'll replace
that with the real sensor in [Chapter 4](04-Game-Piece-Sensor.md).

## 2.7 Try it: see the value

1. Run **WPILib: Simulate Robot Code** ([GS-6](README.md#gs-6-launch-the-simulator)).
2. In the simulator, open **Hardware → Other Devices** if it isn't open. You'll see **TimeOfFlight[1]**
   (the `[1]` is the CAN ID) with the two values you created.
3. Open the **NetworkTables** window and expand **SmartDashboard → ToF**.
4. Click the **Range (mm)** box, type `60` and press **Enter**. Watch **Distance (mm)** change.
5. Change **Range Valid** to `false` and watch **ToF/Range Valid** change.

![Other Devices shows TimeOfFlight[1] with Range (mm) = 60; NetworkTables shows ToF/Distance (mm) = 60](images/tof-other-devices.png)
![NetworkTables SmartDashboard folder with the ToF values](images/tof-networktables.png)

> The screenshots come from the finished project, so you'll see a couple of extra values
> (like **Game Piece Close**) that you'll add in later chapters.

Here's the whole simulator with the sensor at its starting value of 500 mm:

![The simulator with the Other Devices window showing the Time of Flight sensor at 500 mm](images/tof-disabled-500-full.png)

**On a real robot**, you'd open a dashboard (Shuffleboard, Elastic, or AdvantageScope), find
**ToF/Distance (mm)**, and wave your hand in front of the sensor. The number should go down as your
hand gets closer.

---

## Check your understanding

1. You get `package com.playingwithfusion does not exist` when building. What's wrong? <details><summary>Answer</summary>The PWF vendordep isn't installed (no `vendordeps/playingwithfusion2026.json`)</details>
2. Why do we read the sensor in `periodic()`? <details><summary>Answer</summary>`periodic()` runs every 20 ms, so the saved value is always fresh, and everyone in a loop gets the same reading</details>
3. What does `SimDevice.create(...)` return on a real robot? <details><summary>Answer</summary>`null`. That's how the code knows to use the real sensor</details>
4. What would `m_sensor.getRange()` return in the simulator, and why don't we use it there? <details><summary>Answer</summary>Nothing useful. The PWF library doesn't simulate the sensor, so we use the SimDevice values</details>

---

[← Chapter 1](01-CAN-and-ToF-Basics.md) · **Chapter 2** · [Chapter 3: Simple control: a proximity light →](03-Proximity-Light.md)

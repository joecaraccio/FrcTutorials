# Chapter 1: CAN and the Time of Flight Sensor

[← Back to ToF Project home](README.md) · **Chapter 1** · [Chapter 2 →](02-Reading-the-Sensor.md)

> **Before you start:** finish the [Getting Started section](README.md#getting-started-read-this-first-every-tutorial-uses-it)
> and [Tutorial 1 (LED Project)](../LED-Project/README.md). This tutorial adds to that code.

No code in this chapter. It explains **CAN**, which almost every motor controller and smart sensor on
an FRC robot uses, and how the distance sensor works. You'll need both ideas again in Tutorial 3.

## Contents

- [1.1 What is CAN?](#11-what-is-can)
- [1.2 Wiring a CAN bus](#12-wiring-a-can-bus)
- [1.3 CAN IDs: every device needs a number](#13-can-ids-every-device-needs-a-number)
- [1.4 What is a Time of Flight sensor?](#14-what-is-a-time-of-flight-sensor)
- [1.5 The Playing With Fusion ToF sensor](#15-the-playing-with-fusion-tof-sensor)
- [1.6 Setting the sensor's CAN ID](#16-setting-the-sensors-can-id)
- [1.7 Vendor libraries (vendordeps)](#17-vendor-libraries-vendordeps)
- [Check your understanding](#check-your-understanding)

---

## 1.1 What is CAN?

In Tutorial 1 the LED strip had its **own wire** to its **own port** (PWM port 9). That works for a
few things, but a robot can have 10+ motors and many sensors, and the roboRIO doesn't have enough
ports, or room for all those wires.

**CAN** (Controller Area Network) fixes this. It is a **network**, a bit like the internet in your
house: **one pair of wires** runs from device to device, and every device sends and receives
**messages** on it. Cars have used CAN for decades, which is why it's tough and reliable.

| | PWM / DIO (Tutorial 1) | CAN (this tutorial) |
|---|---|---|
| Wires | One cable per device, each to its own roboRIO port | One shared pair of wires for everything |
| Direction | Mostly one way (roboRIO → device) | **Both ways**: the roboRIO sends commands, devices send back data |
| Data | A simple signal | Rich messages: distance, status, temperature, errors... |
| How a device is found | By the port number it's plugged into | By its **CAN ID** (a number stored inside the device) |

Because CAN goes both ways, a CAN sensor can send its **distance reading** back, and a CAN motor
controller can tell you its **position, speed and current** (you'll use this in Tutorial 3).

## 1.2 Wiring a CAN bus

![Diagram: the roboRIO, two Talon FXs, a ToF sensor and the PDH connected in a chain by a yellow and a green wire](images/diagram-can-bus.svg)

- The two wires are **CAN High (yellow)** and **CAN Low (green)**. Always yellow to yellow, green to green.
- Devices are connected in a **chain** ("daisy chain"): from the roboRIO to device 1, from device 1 to
  device 2, and so on. It is **not** a star with every device wired back to the roboRIO.
- The bus needs a **120 Ω terminating resistor at each end**. The roboRIO has one built in, so put it
  at one end. At the other end, the **PDH** (REV Power Distribution Hub) or **PDP** (CTRE Power
  Distribution Panel) has a switch or jumper for termination, so it's usually the last device.
- CAN only carries **data**. Each device still needs its own **power** wires (usually from the PDH/PDP).
- A loose or swapped wire can break communication for **every device after it** in the chain. When
  something "disappears", check the CAN wiring first.

> In the simulator there are no wires. WPILib (and the vendor libraries) pretend the devices are connected.

Read more: [WPILib: CAN wiring basics](https://docs.wpilib.org/en/stable/docs/hardware/hardware-basics/can-wiring-basics.html) and [How to wire an FRC robot](https://docs.wpilib.org/en/stable/docs/zero-to-robot/step-1/how-to-wire-a-robot.html).

## 1.3 CAN IDs: every device needs a number

Every device hears every message on the bus. To know which messages are for it, each device has a
**CAN ID**, a number you store **in the device** (not in your code). Your code then says "talk to
the distance sensor with ID 1":

```java
TimeOfFlight sensor = new TimeOfFlight(1);   // 1 is the CAN ID
```

The rules:

1. **Two devices of the same kind must have different IDs.** Two Talon FX motor controllers can't
   both be ID 1. If they are, neither works properly.
2. **Different kinds of devices may share a number.** A Talon FX with ID 1 and a ToF sensor with ID 1
   are fine together, because they're different device types. (Many teams still give everything a
   different number to avoid confusion.)
3. New devices usually come with ID **0** from the factory. Change it before you put several on the bus.
4. Write the IDs on a label on each device **and** in `Constants.java`. Future you will thank you.

We keep the ID in `Constants.java`, just like the LED port:

```java
public static class DistanceSensorConstants {
    public static final int kCanId = 1;
}
```

## 1.4 What is a Time of Flight sensor?

![Diagram: the sensor sends out infrared light, it bounces off a game piece and comes back](images/diagram-tof.svg)

A **Time of Flight** (ToF) sensor shoots out a tiny pulse of **invisible infrared laser light** and
measures how long it takes to bounce off something and come back. Light travels at a known speed, so:

```text
distance = speed of light × time ÷ 2
```

(÷ 2 because the light went **there and back**.) The light comes back in a few billionths of a
second, so the sensor has a special chip for this. It does the math for you and just reports the
distance. This is the same idea as **lidar** (**li**ght **d**etection **a**nd **r**anging). Our
sensor is a single-point lidar: it measures **one distance**, straight ahead.

What teams use them for:

- **"Do we have a game piece?"**: point it across the intake. A short distance means a piece is there.
- **How far is the wall / elevator / arm?**: measure the distance to something.
- **Lining up**: drive until the distance is just right.

Things that make it less accurate:

- **Bright sunlight or very bright lights** (they contain infrared too).
- **Very dark, shiny, or see-through** objects (less light bounces back).
- **Very far** objects (see the ranging modes below).

When the sensor isn't sure, it says so: every reading comes with a **"range valid"** flag. **Only
trust the distance when the reading is valid.** You'll write code for this in Chapter 2.

## 1.5 The Playing With Fusion ToF sensor

[Playing With Fusion](https://www.playingwithfusion.com/) (PWF) sells an FRC Time of Flight sensor
that talks over **CAN** (part number **SEN-36005**). From its datasheet:

| | |
|---|---|
| Power | 6–16 V (so it can be powered from the robot's 12 V system) |
| Range | up to about 4 m (depends on the mode and lighting) |
| Speed | up to 50 measurements per second |
| CAN | 1 Mbit/s, the same speed as the FRC CAN bus |
| Units | the library reports distance in **millimeters** (1000 mm = 1 m, 25.4 mm = 1 inch) |
| Laser | 940 nm infrared, Class 1 (eye safe in normal use, but don't stare into it) |

It has three **ranging modes**, a trade-off between how far it sees and how well it handles light:

| Mode | Sees up to about | Notes |
|---|---|---|
| `Short` | 1.3 m | Best in bright light. **Great for "is a game piece in the intake?"** |
| `Medium` | 2.9 m | |
| `Long` | 3.5 m+ | Gets worse in bright light |

We use **Short** mode, because a game piece in an intake is only a few centimeters away.

> Always check the **current** datasheet and wiring guide on the PWF website for your exact sensor.
> Ask a mentor to help connect power and CAN.

## 1.6 Setting the sensor's CAN ID

Every vendor has its own tool for setting CAN IDs (for CTRE devices, it's **Phoenix Tuner X**, which
you'll use in Tutorial 3). For Playing With Fusion devices, the PWF library runs a small
**configuration web page on the roboRIO** while your robot code is running. Teams report it at port
**5812** of the roboRIO, for example `http://172.22.11.2:5812` when connected by USB. On that page you
can see the sensors on the bus, **set the CAN ID**, and blink a sensor to find it.

Check PWF's current instructions if that address doesn't work. You can also make a sensor
blink from code with `sensor.identifySensor()`, which helps you tell sensors apart.

Our code uses **CAN ID 1**. Set your sensor to 1, or change `kCanId` to match your sensor.

## 1.7 Vendor libraries (vendordeps)

WPILib knows about the roboRIO's own ports (PWM, DIO, analog...), but **not** about every company's
CAN devices. Each vendor (Playing With Fusion, CTRE, REV, ...) publishes a **vendor library**, called a
**vendordep**, that you add to your project. It's a small `.json` file in your project's
`vendordeps/` folder that tells the build where to download the vendor's code.

You'll install the PWF vendordep in [Chapter 2](02-Reading-the-Sensor.md#21-install-the-playing-with-fusion-vendor-library).

---

## Check your understanding

1. What color are CAN High and CAN Low? <details><summary>Answer</summary>CAN High is yellow, CAN Low is green</details>
2. Two Talon FX motor controllers are both set to CAN ID 3. What happens? <details><summary>Answer</summary>They conflict and won't work properly. Same-type devices need different IDs</details>
3. A ToF sensor reports `35` with "range valid" = false. Is there a game piece 35 mm away? <details><summary>Answer</summary>You don't know! An invalid reading must not be trusted</details>
4. Why is there a "÷ 2" in the distance formula? <details><summary>Answer</summary>The light travels to the object AND back, so it covers twice the distance</details>
5. Where is the CAN ID stored? <details><summary>Answer</summary>Inside the device. Your code just uses the same number to talk to it</details>

---

[← Back to ToF Project home](README.md) · **Chapter 1** · [Chapter 2: Reading the sensor →](02-Reading-the-Sensor.md)

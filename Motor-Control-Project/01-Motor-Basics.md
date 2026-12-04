# Chapter 1: Motors, the Falcon 500 & Safety

[← Back to Motor Project home](README.md) · **Chapter 1** · [Chapter 2 →](02-Spin-With-Buttons.md)

> **Before you start:** finish the [Getting Started section](README.md#getting-started-read-this-first-every-tutorial-uses-it),
> [Tutorial 1](../LED-Project/README.md) and [Tutorial 2](../ToF-Sensor-Project/README.md).
> This tutorial adds to the Tutorial 2 code.

No code in this chapter. It explains how an FRC motor is controlled and, most importantly, how to
stay **safe** around one. Read the safety section even if you skip everything else.

## Contents

- [1.1 Safety first](#11-safety-first)
- [1.2 What is a Falcon 500?](#12-what-is-a-falcon-500)
- [1.3 Wiring: power and CAN](#13-wiring-power-and-can)
- [1.4 Telling a motor what to do: duty cycle and volts](#14-telling-a-motor-what-to-do-duty-cycle-and-volts)
- [1.5 The encoder: counting rotations](#15-the-encoder-counting-rotations)
- [1.6 Brake vs. coast](#16-brake-vs-coast)
- [1.7 Open loop vs. closed loop](#17-open-loop-vs-closed-loop)
- [1.8 Phoenix 6 and Phoenix Tuner X](#18-phoenix-6-and-phoenix-tuner-x)
- [Check your understanding](#check-your-understanding)

---

## 1.1 Safety first

A Falcon 500 spins at over **6000 RPM** (100 rotations per second) with no load. That's enough to
throw a loose part across the room or pull in hair, sleeves or fingers.

- **Clamp the motor down.** A bare motor twists when it starts and stops. Bolt or clamp it to
  something heavy, or use a test stand.
- **Nothing on the shaft that can fly off.** No loose collars or hubs. If you add a wheel, tighten it.
- **Safety glasses** on, long hair tied back, no loose sleeves or lanyards near it.
- **Know how to stop the robot.** In the FRC Driver Station, **Enter** disables the robot and the
  **space bar** is an emergency stop. Keep a hand near the keyboard whenever the robot is enabled.
- **Say "Enabling!"** out loud before you enable, so everyone nearby knows.
- **Start slow.** Our code uses 10% power for the buttons and at most 30% for the joystick. Only go
  faster once everything works.
- Our code has a **current limit** (Chapter 2). Never turn it off on a real robot "just to test".

> In the simulator nothing can hurt you, which is why we try everything there first.

## 1.2 What is a Falcon 500?

The **Falcon 500** is a **brushless** motor made for FRC by VEX Robotics with CTRE (Cross the Road
Electronics). Two things make it special:

1. It has a **motor controller built in**: a CTRE **Talon FX**. A "motor controller" is the
   electronics that turn battery power into the exact current the motor needs. Older FRC motors
   needed a separate controller box; the Falcon has it inside.
2. It has an **encoder built in** that measures how far the motor has turned (1.5).

So in code, a Falcon 500 is a **`TalonFX`**:

```java
TalonFX motor = new TalonFX(2);   // 2 is the CAN ID
```

| | |
|---|---|
| Free speed (no load) | about 6380 RPM ≈ 106 rotations per second |
| Stall torque | about 4.7 N·m |
| Controller | Talon FX, built in, talks over **CAN** |
| Encoder | built in, counts rotations |

Other motors with a built-in Talon FX (like the **Kraken X60**) use the **same code**. Only the
physics in the simulator would change.

## 1.3 Wiring: power and CAN

![Diagram: the CAN bus chain from Tutorial 2](../ToF-Sensor-Project/images/diagram-can-bus.svg)

- **Power:** the red and black wires go to the robot's power distribution (PDH or PDP), on a
  channel with the breaker size the motor's manual recommends (often **40 A**). Ask a mentor.
- **CAN:** the yellow (CAN High) and green (CAN Low) wires join the CAN chain you learned about in
  [Tutorial 2, Chapter 1](../ToF-Sensor-Project/01-CAN-and-ToF-Basics.md#12-wiring-a-can-bus).
- **CAN ID:** every Talon FX needs its own ID. Ours is **2** (the ToF sensor is 1). You set it with
  Phoenix Tuner X (1.8).

## 1.4 Telling a motor what to do: duty cycle and volts

There are two simple ways to say "spin":

| | Duty cycle (percent output) | Voltage |
|---|---|---|
| You say | "use **10%** of the battery" | "use **1.2 volts**" |
| Range | −1.0 (full reverse) to 1.0 (full forward) | about −12 V to +12 V |
| Phoenix 6 class | `DutyCycleOut` | `VoltageOut` |
| Downside | A tired battery (11 V) makes the motor slower than a full one (13 V) | None really, as long as you ask for less than the battery has |

**Negative means backward.** `0.1` is 10% forward, `-0.1` is 10% backward.

We use **duty cycle** for the buttons and joystick (it's like a gas pedal). The position controller
in Chapter 4 outputs **volts**.

## 1.5 The encoder: counting rotations

The Falcon's built-in **encoder** counts how far the motor's shaft has turned. Phoenix 6 reports it in
**rotations**:

- `0` = where it was when the robot code started (or when you **zeroed** it).
- `10` = ten full turns forward. `-2.5` = two and a half turns backward.
- **Velocity** is in **rotations per second** (rps). 100 rps = 6000 RPM.

Our motor has no gearbox, so "motor rotations" and "shaft rotations" are the same thing. With a
gearbox you'd tell Phoenix the ratio (Chapter 6, next steps).

## 1.6 Brake vs. coast

When you tell the motor to stop, it can either:

- **Coast:** let go. The motor spins down slowly by itself.
- **Brake:** short its own windings so it resists turning and stops quickly.

Most mechanisms use **brake** (an arm shouldn't fall when you let go). We use brake too. You'll set
it in the motor's configuration in Chapter 2.

## 1.7 Open loop vs. closed loop

- **Open loop:** "use 10% power". The motor does it, but **nobody checks** where it ends up. Chapters 2 and 3.
- **Closed loop:** "go to 10 rotations". The controller **measures** the position with the encoder,
  compares it to the target, and adjusts the power **again and again** until it's there. The
  difference between target and position is the **error**. Chapters 4 and 5.

![Diagram: target minus position gives the error, the PID controller turns error into volts, the motor spins, the encoder measures the new position](images/diagram-pid-loop.svg)

The Talon FX runs this loop **inside the motor**, 1000 times a second. That's much faster than our
robot code (50 times a second), so it reacts better.

## 1.8 Phoenix 6 and Phoenix Tuner X

CTRE makes two things you'll use:

| | What it is | You use it to |
|---|---|---|
| **Phoenix 6** | The vendor library (vendordep) for your Java code | Control the motor from code (Chapter 2) |
| **Phoenix Tuner X** | An app for Windows / Android, from CTRE | Set the **CAN ID**, update **firmware**, see live values, test-spin a motor, plot signals |

Before using a real Falcon 500:

1. Connect your computer to the roboRIO (USB or Wi-Fi) and open **Phoenix Tuner X**.
2. Find the Talon FX in the device list, **update its firmware** to the latest version for this
   season, and **set its ID to 2**.
3. Test it in Tuner X's control page, slowly, with the motor clamped down.

See CTRE's [Phoenix Tuner X documentation](https://v6.docs.ctr-electronics.com/en/stable/docs/tuner/index.html) for details.

> **Fun fact:** Phoenix Tuner X can also connect to the **simulator**. While your robot code is
> running in simulation, point Tuner X at `localhost` and you'll see the simulated Talon FX.

---

## Check your understanding

1. You hold the A button and the motor runs at `0.1`. What does that mean? <details><summary>Answer</summary>10% duty cycle: 10% of the battery's power, forward</details>
2. What is the class name for a Falcon 500 in Phoenix 6? <details><summary>Answer</summary>`TalonFX` (the Falcon has a Talon FX built in)</details>
3. The encoder says `-3`. What happened? <details><summary>Answer</summary>The motor turned 3 rotations backward since it was last zeroed</details>
4. Target = 10, position = 6. What's the error? <details><summary>Answer</summary>10 − 6 = 4 rotations</details>
5. Name two keys that stop the robot in the Driver Station. <details><summary>Answer</summary>Enter (disable) and space bar (emergency stop)</details>

---

[← Back to Motor Project home](README.md) · **Chapter 1** · [Chapter 2: Spin it with buttons →](02-Spin-With-Buttons.md)

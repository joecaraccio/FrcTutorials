# Chapter 5: PID Tuning

[← Chapter 4](04-Position-Control.md) · **Chapter 5** · [Chapter 6 →](06-Cheat-Sheet-and-Next-Steps.md)

kP = 1 works, but is it the **best** we can do? **Tuning** means picking the gains (kP, kI, kD) so
the motor gets to the target **quickly**, **without overshooting**, and **stays** there. In this
chapter you'll change the gains **live**, while the robot runs, and see exactly what each one does.

> **Finished code for this chapter:** the final project,
> [`MotorSubsystem.java`](MotorTutorial/src/main/java/frc/robot/subsystems/MotorSubsystem.java) and
> [`Constants.java`](MotorTutorial/src/main/java/frc/robot/Constants.java).

## Contents

- [5.1 P, I and D in plain words](#51-p-i-and-d-in-plain-words)
- [5.2 Tune live from the dashboard](#52-tune-live-from-the-dashboard)
- [5.3 How to run a tuning test](#53-how-to-run-a-tuning-test)
- [5.4 Step 1: find kP](#54-step-1-find-kp)
- [5.5 Step 2: add kD to stop the overshoot](#55-step-2-add-kd-to-stop-the-overshoot)
- [5.6 What about kI?](#56-what-about-ki)
- [5.7 Save your gains](#57-save-your-gains)
- [5.8 Tuning a real mechanism](#58-tuning-a-real-mechanism)
- [Check your understanding](#check-your-understanding)

---

## 5.1 P, I and D in plain words

The controller adds up three parts to decide how many volts to send:

```text
volts = kP × error  +  kI × (error added up over time)  +  kD × (how fast the error is changing)
```

| Gain | Plain words | Too little | Too much |
|---|---|---|---|
| **kP** (proportional) | "The farther away I am, the harder I push." | Slow, may stop short | Overshoots, wobbles back and forth |
| **kI** (integral) | "I've been a little bit off for a while, push harder." | Stays slightly short forever (only if something resists, like gravity or friction) | Overshoots a lot, slow wobbles |
| **kD** (derivative) | "I'm closing in fast, ease off!" Like brakes. | Overshoots | Jittery, buzzing motor |

A car analogy: you want to stop at a stop line. **P** is pressing the gas harder the farther away
the line is. **D** is braking because you're approaching fast. **I** is noticing you've stopped a
little short and creeping forward.

## 5.2 Tune live from the dashboard

Rebuilding and restarting the robot every time you change a number is slow. Instead, put the gains on
the dashboard and send new ones to the motor whenever they change.

In `MotorSubsystem`, add the current gains as fields (`import com.ctre.phoenix6.configs.Slot0Configs;`):

```java
// The PID gains we're using right now. They can be changed live from the dashboard.
private double m_kP = MotorConstants.kP;
private double m_kI = MotorConstants.kI;
private double m_kD = MotorConstants.kD;
```

In the constructor, use them for the configuration and publish them:

```java
config.Slot0.kP = m_kP;
config.Slot0.kI = m_kI;
config.Slot0.kD = m_kD;
```

```java
// Put the gains on the dashboard so we can tune them live (see periodic()).
SmartDashboard.putNumber("Motor/PID/kP", m_kP);
SmartDashboard.putNumber("Motor/PID/kI", m_kI);
SmartDashboard.putNumber("Motor/PID/kD", m_kD);
```

Add this method, and call `updateGainsFromDashboard();` at the end of `periodic()`:

```java
/** If someone typed new PID gains on the dashboard, send them to the motor. */
private void updateGainsFromDashboard() {
  double kP = SmartDashboard.getNumber("Motor/PID/kP", m_kP);
  double kI = SmartDashboard.getNumber("Motor/PID/kI", m_kI);
  double kD = SmartDashboard.getNumber("Motor/PID/kD", m_kD);

  // Only talk to the motor when something CHANGED. Sending configs every loop would flood CAN.
  if (kP != m_kP || kI != m_kI || kD != m_kD) {
    m_kP = kP;
    m_kI = kI;
    m_kD = kD;
    Slot0Configs slot0 = new Slot0Configs().withKP(kP).withKI(kI).withKD(kD);
    m_motor.getConfigurator().apply(slot0);
    System.out.printf("New PID gains: kP=%.3f kI=%.3f kD=%.3f%n", kP, kI, kD);
  }
}
```

Two things to notice:

- `SmartDashboard.getNumber(name, default)` **reads** a value that someone else (you, on the
  dashboard) may have changed.
- Applying **only `Slot0Configs`** changes just the gains and leaves everything else (brake mode,
  current limit) alone. Applying a whole new `TalonFXConfiguration` would reset those.

![NetworkTables window: Motor/PID with kP, kI, kD, Target, Error and At Target](images/motor-nt-pid.png)

In the simulator, the gains are in **NetworkTables → SmartDashboard → Motor → PID**. Click a value,
type a new number, press **Enter**. The robot prints `New PID gains: ...` in the VS Code terminal.

## 5.3 How to run a tuning test

Every test is the same, so you can compare fairly:

1. Press **/** (Y) to go back to 0 and wait until it stops.
2. Type the new gain(s).
3. Press **.** (X) to go to 10 and watch **Position** and **Error**.
4. Write down what happened: How long did it take? Did it go past 10? By how much? Did it wobble?

To see a **graph**, open **Plot** → **New Plot Window**, then drag **Position (rotations)** from the
NetworkTables window into the plot. On a real robot, **AdvantageScope** or Phoenix Tuner X's plot
work great too.

The graphs below were recorded from this exact project in the simulator. The dashed line is the
target, 10 rotations.

## 5.4 Step 1: find kP

Set **kI = 0** and **kD = 0**. Start small and **double** kP until it overshoots.

**kP = 0.2**: with 10 rotations of error that's only 2 volts. Very gentle:

![kP = 0.2: the position crawls up and is still short of 10 after 2 seconds](images/pid-kp-0.2.png)

**kP = 1** (Chapter 4): much better. Smooth, about half a second, no overshoot:

![kP = 1: smooth, reaches 10 in about half a second](images/pid-kp-1.png)

**kP = 5**: faster at the start (it's at full power), but it **overshoots** to almost 14 and wobbles
before settling:

![kP = 5: faster, overshoots to almost 14 and wobbles](images/pid-kp-5.png)

Here's the **error** for kP = 5. It goes **negative** when the motor is past the target: that's the
controller saying "too far, back up!".

![Error for kP = 5: starts at 10, dips to about -4 when it overshoots, then settles at 0](images/pid-error-kp-5.png)

**kP = 20**: way too much. It swings back and forth (**oscillates**) for over a second:

![kP = 20: big oscillation around 10 that slowly dies out](images/pid-kp-20.png)

**What we learned:** more kP = faster, but too much = overshoot and oscillation. A common recipe is
to raise kP until it **just starts to overshoot**, then add kD to calm it down. We'll keep **kP = 5**
because it's fast, and fix the overshoot with kD.

## 5.5 Step 2: add kD to stop the overshoot

kD pushes **against fast movement**. Near the target the motor is moving fast, so kD "brakes" it
before it overshoots. Keep kP = 5 and try small kD values: 0.1, 0.15, 0.2, 0.3...

**kP = 5, kD = 0.15**: fast **and** no overshoot. Tuned!

![kP = 5, kD = 0.15: rises quickly and stops right at 10 with no overshoot](images/pid-kp-5-kd-0.15.png)

**kP = 5, kD = 0.3**: also no overshoot, but now there's **too much braking** and it creeps the
last bit. Slower than kD = 0.15:

![kP = 5, kD = 0.3: no overshoot but slower to reach 10](images/pid-kp-5-kd-0.3.png)

"Settled" below means "within 0.1 rotations of 10 and staying there":

| Gains | Settled after | Overshoot | Verdict |
|---|---|---|---|
| kP 0.2 | not in 2 s | none | too slow |
| kP 1 | ~0.48 s | none | OK |
| kP 5 | ~0.46 s (after wobbling) | ~3.8 rotations | too bouncy |
| kP 20 | ~1.3 s (after wobbling) | ~6 rotations | way too much |
| kP 5, kD 0.3 | ~0.40 s | none | too much braking |
| **kP 5, kD 0.15** | **~0.26 s** | **none** | **tuned: almost twice as fast as kP 1** |

If kD is **too** big, the motor gets jittery or buzzes, because kD reacts to every tiny bit of noise
in the speed measurement. Use the smallest kD that stops the overshoot.

## 5.6 What about kI?

Our bare motor in the simulator has no friction or gravity fighting it, so P and D get it all the
way to 10. **We don't need kI** and leave it at **0**.

On a real mechanism, something may stop it just short (a little friction, or gravity on an arm), and
kP × a tiny error isn't enough volts to overcome it. kI adds up that small error over time and pushes
harder and harder until it gets there. But kI is easy to overdo: it causes big, slow overshoots.
Add it **last**, **tiny** (start around 1/100 of kP), and only if you see the motor stopping short.
For gravity, a **feedforward** (`kG`) is usually a better fix (see [Chapter 6](06-Cheat-Sheet-and-Next-Steps.md#next-steps)).

## 5.7 Save your gains

Dashboard changes are **lost** when the robot code restarts. When you're happy, copy the numbers
into `Constants.java`:

```java
/** Proportional gain: volts of output for every rotation of error. */
public static final double kP = 5.0;

/** Integral gain: volts per (rotation x second) of accumulated error. Usually 0. */
public static final double kI = 0.0;

/** Derivative gain: volts per (rotation per second) of speed. Adds "braking". */
public static final double kD = 0.15;
```

## 5.8 Tuning a real mechanism

The simulator's numbers are a **starting point**, not the answer. A real motor has friction, and as
soon as you add a gearbox, a wheel or an arm, everything changes and you tune again. The process is
the same:

1. Safety first: clamp it down, start with a **small** kP, keep a hand on the disable key.
2. Raise kP until it just overshoots.
3. Add kD until the overshoot is gone.
4. Only if it stops short: add a tiny kI, or a feedforward.
5. Save the gains in `Constants.java`.

---

## Check your understanding

1. The motor overshoots and wobbles. Which gain do you lower, and which do you add? <details><summary>Answer</summary>Lower kP, or add kD (or both)</details>
2. The motor is very slow to reach the target but never overshoots. What do you try? <details><summary>Answer</summary>Raise kP</details>
3. Why do we only send new gains when they change? <details><summary>Answer</summary>Sending configs every 20 ms would flood the CAN bus</details>
4. Why apply `Slot0Configs` instead of a whole `TalonFXConfiguration` when tuning? <details><summary>Answer</summary>So only the gains change; brake mode, current limits etc. stay as they are</details>
5. Why didn't we need kI here? <details><summary>Answer</summary>Nothing (friction, gravity) stops the bare simulated motor short of the target, so P and D get it there</details>

---

[← Chapter 4](04-Position-Control.md) · **Chapter 5** · [Chapter 6: Troubleshooting, cheat sheet & next steps →](06-Cheat-Sheet-and-Next-Steps.md)

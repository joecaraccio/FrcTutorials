# Chapter 1: How Addressable LEDs Work

[← Back to LED Project home](README.md) · **Chapter 1** · [Chapter 2 →](02-First-Colors.md)

> **Before you start:** finish the [Getting Started section](README.md#getting-started-read-this-first-every-tutorial-uses-it).
> You should be able to create, build and simulate a Command Robot project.

No code in this chapter (well, almost). It explains the ideas every other chapter uses. It's short, so don't skip it!

## Contents

- [1.1 What is an addressable LED strip?](#11-what-is-an-addressable-led-strip)
- [1.2 Wiring it to the roboRIO](#12-wiring-it-to-the-roborio)
- [1.3 Strip length: how many LEDs?](#13-strip-length-how-many-leds)
- [1.4 LED numbers (indexes) start at 0](#14-led-numbers-indexes-start-at-0)
- [1.5 Colors: red, green, blue](#15-colors-red-green-blue)
- [1.6 The three WPILib classes you need](#16-the-three-wpilib-classes-you-need)
- [1.7 Why we update every 20 milliseconds](#17-why-we-update-every-20-milliseconds)
- [Check your understanding](#check-your-understanding)

---

## 1.1 What is an addressable LED strip?

A normal LED strip is all one color. An **addressable** strip has a tiny chip in every LED, so
**each LED can be a different color**, and you can change them many times a second to make
animations.

The most common kind in FRC is the **WS2812B** (sometimes sold as "NeoPixel"), but WPILib also
works with similar chips like the WS2811 and SK6812. They're sold by FRC vendors and on general
electronics sites, usually as "X LEDs per meter" (30, 60 and 144 per meter are common).

## 1.2 Wiring it to the roboRIO

![Diagram: roboRIO PWM port 9 sends data into LED 0, numbered left to right up to 59](images/diagram-strip-anatomy.svg)

A strip has three wires:

| Wire | Usually colored | Connects to |
|---|---|---|
| **Data** (DIN) | green or white | the **signal** pin of a roboRIO **PWM** port (we use port **9**) |
| **5V** | red | a 5 volt power supply big enough for your strip |
| **Ground** | black or white | the power supply ground **and** the PWM port ground |

Things to know:

- **Use a PWM port**, not a DIO or MXP pin. Only **one** addressable LED strip output is supported
  on the roboRIO. If you have several strips, chain them together (data out of the first into data in
  of the next) and treat them as one long strip.
- **Don't power the strip from the PWM port.** A long strip at full white can pull several amps.
  Ask a mentor to help you pick a 5V regulator.
- Strips have an **arrow** printed on them. Data must flow in the direction of the arrow. LED 0 is the
  one closest to where the data wire comes in.

> In the simulator you don't need any wiring. WPILib pretends the strip is connected.

## 1.3 Strip length: how many LEDs?

Your code must know **exactly how many LEDs** are on the strip. This is the **length**.

- Count them, or multiply: a **1 meter** strip at **60 LEDs/meter** has **60** LEDs.
- If you cut a strip, count again! You can only cut on the marked lines.
- Set the length **too short** and the LEDs at the end never light up.
  Set it **too long** and you just waste a little time sending data nobody uses.

We keep the length in `Constants.java` so there's only one place to change it:

```java
public static class LEDConstants {
    public static final int kPwmPort = 9;   // the roboRIO PWM port
    public static final int kLength = 60;   // how many LEDs are on the strip
}
```

## 1.4 LED numbers (indexes) start at 0

Every LED has a number called its **index**. Like most things in programming, counting starts at **0**:

| LED | Index |
|---|---|
| 1st LED (closest to the roboRIO) | `0` |
| 2nd LED | `1` |
| 11th LED | `10` |
| Last LED of a 60 LED strip | `59` (that's `length - 1`) |

If you ask for LED number `60` on a 60 LED strip, Java throws an `IndexOutOfBoundsException` and your
robot code crashes. Remember: **the last index is always length − 1**.

### Sections of a strip ("views")

Often one strip goes around several parts of the robot. WPILib lets you make a **view**: a piece of the
strip that acts like its own little strip. Inside a view, numbering starts at 0 again:

```text
Whole strip:  [0 1 2 ... 29][30 31 ... 59]
                left half      right half
left view:    [0 1 2 ... 29]
right view:                 [0 1 ... 29]     <- right view's LED 0 is really LED 30
```

We'll use views in [Chapter 2](02-First-Colors.md#26-light-up-part-of-the-strip-with-views).

## 1.5 Colors: red, green, blue

Each LED mixes **red**, **green** and **blue** light. Each one goes from `0` (off) to `255` (full
brightness). This is called **RGB**.

| Color | Red | Green | Blue | WPILib constant |
|---|---|---|---|---|
| Red | 255 | 0 | 0 | `Color.kRed` |
| Green | 0 | 255 | 0 | `Color.kLime` (note: `Color.kGreen` is a darker green, 0/128/0) |
| Blue | 0 | 0 | 255 | `Color.kBlue` |
| Yellow | 255 | 255 | 0 | `Color.kYellow` |
| White | 255 | 255 | 255 | `Color.kWhite` |
| Off | 0 | 0 | 0 | `Color.kBlack` |

WPILib has [dozens of named colors](https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/util/Color.html)
(`Color.kOrange`, `Color.kPurple`, `Color.kHotPink`...), or you can make your own with
`new Color(255, 100, 0)`.

> **Real-world note:** some strips expect the colors in a different order (for example GRB).
> If you ask for red and get green, use `m_led.setColorOrder(...)`. More in the
> [Chapter 6 troubleshooting table](06-Cheat-Sheet-and-Next-Steps.md#troubleshooting).

## 1.6 The three WPILib classes you need

![Diagram: LEDPattern paints the buffer, AddressableLED sends the buffer to the strip](images/diagram-buffer-flow.svg)

| Class | What it is | Think of it as |
|---|---|---|
| [`AddressableLED`](https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/AddressableLED.html) | The hardware output on a PWM port | The **cable** to the strip |
| [`AddressableLEDBuffer`](https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/AddressableLEDBuffer.html) | A list of colors, one per LED, in the roboRIO's memory | A **coloring page** |
| [`LEDPattern`](https://github.wpilib.org/allwpilib/docs/release/java/edu/wpi/first/wpilibj/LEDPattern.html) | A recipe that paints colors into a buffer (solid, rainbow, blink...) | A **paint brush** |

The basic recipe, which you'll write for real in Chapter 2:

```java
AddressableLED led = new AddressableLED(9);                  // cable on PWM port 9
AddressableLEDBuffer buffer = new AddressableLEDBuffer(60);  // coloring page with 60 slots
led.setLength(buffer.getLength());                           // tell the cable how long the strip is
led.start();                                                 // turn on the output

LEDPattern.solid(Color.kRed).applyTo(buffer);                // paint the page red
led.setData(buffer);                                         // send the page down the cable
```

## 1.7 Why we update every 20 milliseconds

Robot code runs in a **loop** that repeats every **20 milliseconds** (50 times per second).
Every loop we:

1. Ask a pattern to paint the buffer (`pattern.applyTo(buffer)`).
2. Send the buffer to the LEDs (`led.setData(buffer)`).

For a solid color that seems wasteful, but it's what makes **animations** work. A blinking pattern
looks at the clock each time it paints. Half a second it paints "on", half a second it paints "off".
If we only painted once, it would never change.

---

## Check your understanding

1. A strip has 144 LEDs. What is the index of the last LED? <details><summary>Answer</summary>143 (length − 1)</details>
2. You changed the buffer to blue but the LEDs are still red. What did you forget? <details><summary>Answer</summary>`led.setData(buffer)`. Changing the buffer doesn't change the LEDs until you send it</details>
3. Which roboRIO port type does the data wire go into? <details><summary>Answer</summary>A PWM port (we use 9)</details>
4. What RGB values make yellow? <details><summary>Answer</summary>Red 255, Green 255, Blue 0</details>

---

[← Back to LED Project home](README.md) · **Chapter 1** · [Chapter 2: Your first colors →](02-First-Colors.md)

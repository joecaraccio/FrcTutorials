// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter2;

import edu.wpi.first.wpilibj.AddressableLED;
import edu.wpi.first.wpilibj.AddressableLEDBuffer;
import edu.wpi.first.wpilibj.AddressableLEDBufferView;
import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.util.Color;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.LEDConstants;

/** CHAPTER 2 CHECKPOINT: an LED subsystem that can show solid colors. */
public class Chapter2LEDSubsystem extends SubsystemBase {
  private final AddressableLED m_led = new AddressableLED(LEDConstants.kPwmPort);
  private final AddressableLEDBuffer m_buffer = new AddressableLEDBuffer(LEDConstants.kLength);

  // "Views" let us treat part of the strip like its own little strip.
  // LEDs 0-29 are the left half, LEDs 30-59 are the right half.
  private final AddressableLEDBufferView m_leftHalf = m_buffer.createView(0, 29);
  private final AddressableLEDBufferView m_rightHalf = m_buffer.createView(30, 59);

  /** Creates the LED subsystem. */
  public Chapter2LEDSubsystem() {
    m_led.setLength(m_buffer.getLength());

    // Paint every LED red, the "long way", with a for loop.
    for (int i = 0; i < m_buffer.getLength(); i++) {
      m_buffer.setRGB(i, 255, 0, 0); // red = 255, green = 0, blue = 0
    }

    m_led.setData(m_buffer);
    m_led.start();
  }

  @Override
  public void periodic() {
    // Send the buffer to the LEDs every loop (every 20ms).
    m_led.setData(m_buffer);
  }

  /**
   * Shows one color on the whole strip for as long as the command runs.
   *
   * @param color the color to show
   * @return the command
   */
  public Command solidColor(Color color) {
    LEDPattern pattern = LEDPattern.solid(color);
    return run(() -> pattern.applyTo(m_buffer)).ignoringDisable(true).withName("Solid Color");
  }

  /**
   * Lights individual LEDs to show how indexes work: first LED green, last LED blue, LED 10
   * white, and everything else off.
   *
   * @return the command
   */
  public Command indexDemo() {
    return run(() -> {
          LEDPattern.kOff.applyTo(m_buffer); // start with everything off
          m_buffer.setLED(0, Color.kGreen); // the FIRST LED is number 0
          m_buffer.setLED(10, Color.kWhite); // the 11th LED is number 10
          m_buffer.setLED(m_buffer.getLength() - 1, Color.kBlue); // the LAST LED is length - 1
        })
        .ignoringDisable(true)
        .withName("Index Demo");
  }

  /**
   * Paints the two halves of the strip different colors using views.
   *
   * @param left color for LEDs 0-29
   * @param right color for LEDs 30-59
   * @return the command
   */
  public Command splitColors(Color left, Color right) {
    LEDPattern leftPattern = LEDPattern.solid(left);
    LEDPattern rightPattern = LEDPattern.solid(right);
    return run(() -> {
          leftPattern.applyTo(m_leftHalf);
          rightPattern.applyTo(m_rightHalf);
        })
        .ignoringDisable(true)
        .withName("Split Colors");
  }
}

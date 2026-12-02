// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter3;

import edu.wpi.first.wpilibj.AddressableLED;
import edu.wpi.first.wpilibj.AddressableLEDBuffer;
import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.util.Color;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.LEDConstants;
import java.util.function.Supplier;

/** CHAPTER 3 CHECKPOINT: an LED subsystem that can play animations. */
public class Chapter3LEDSubsystem extends SubsystemBase {
  private final AddressableLED m_led = new AddressableLED(LEDConstants.kPwmPort);
  private final AddressableLEDBuffer m_buffer = new AddressableLEDBuffer(LEDConstants.kLength);

  // Used by the hand-made chase animation: which LED is the "head" of the chase.
  private int m_chasePosition = 0;

  /** Creates the LED subsystem. */
  public Chapter3LEDSubsystem() {
    m_led.setLength(m_buffer.getLength());
    m_led.setData(m_buffer);
    m_led.start();
  }

  @Override
  public void periodic() {
    m_led.setData(m_buffer);
  }

  /**
   * Shows a pattern for as long as the command runs. Animated patterns move because we re-apply
   * them every 20ms and they look at the clock each time.
   *
   * @param pattern the pattern to show
   * @return the command
   */
  public Command runPattern(LEDPattern pattern) {
    return run(() -> pattern.applyTo(m_buffer)).ignoringDisable(true).withName("LED Pattern");
  }

  /**
   * Like {@link #runPattern(LEDPattern)}, but asks the supplier which pattern to show every loop.
   * We use this with the dashboard drop-down so changing the drop-down changes the LEDs instantly.
   *
   * @param patternSupplier gives the pattern to show right now
   * @return the command
   */
  public Command runPattern(Supplier<LEDPattern> patternSupplier) {
    return run(() -> patternSupplier.get().applyTo(m_buffer))
        .ignoringDisable(true)
        .withName("LED Pattern (from supplier)");
  }

  /**
   * An animation written by hand -- no LEDPattern helpers. Every loop, we move a 5 LED long "comet"
   * forward by one LED.
   *
   * @param color the comet color
   * @return the command
   */
  public Command manualChase(Color color) {
    return run(() -> {
          int length = m_buffer.getLength();
          for (int i = 0; i < length; i++) {
            // How far behind the head is LED i? (wraps around the end of the strip)
            int distanceBehindHead = Math.floorMod(m_chasePosition - i, length);
            if (distanceBehindHead < 5) {
              m_buffer.setLED(i, color);
            } else {
              m_buffer.setLED(i, Color.kBlack);
            }
          }
          // Move the head forward one LED. When it falls off the end, go back to 0.
          m_chasePosition = (m_chasePosition + 1) % length;
        })
        .ignoringDisable(true)
        .withName("Manual Chase");
  }
}

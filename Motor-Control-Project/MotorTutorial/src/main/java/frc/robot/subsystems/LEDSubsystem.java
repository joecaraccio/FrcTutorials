// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.subsystems;

import edu.wpi.first.wpilibj.AddressableLED;
import edu.wpi.first.wpilibj.AddressableLEDBuffer;
import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.LEDConstants;
import frc.robot.led.LEDState;
import frc.robot.led.LEDStateMachine;
import frc.robot.led.RobotSnapshot;
import java.util.function.Supplier;

/**
 * The LED subsystem owns the LED strip. Nobody else in the code talks to the hardware directly --
 * they ask this subsystem to do it.
 *
 * <p>How it works, every 20ms:
 *
 * <ol>
 *   <li>The state machine looks at the robot (enabled? alliance? match time? game piece?) and picks
 *       ONE {@link LEDState}.
 *   <li>That state's {@link LEDPattern} paints colors into {@link #m_buffer} (memory on the
 *       roboRIO).
 *   <li>{@link #periodic()} sends the buffer to the real LEDs with {@code m_led.setData(...)}.
 * </ol>
 */
public class LEDSubsystem extends SubsystemBase {
  // The hardware: the LED strip's data wire is plugged into a PWM port on the roboRIO.
  private final AddressableLED m_led = new AddressableLED(LEDConstants.kPwmPort);

  // The buffer: one color slot per LED. We change colors here, then send the whole thing at once.
  private final AddressableLEDBuffer m_buffer = new AddressableLEDBuffer(LEDConstants.kLength);

  // The "brain" that decides which state we should be in.
  private final LEDStateMachine m_stateMachine = new LEDStateMachine();

  /** Creates the LED subsystem and turns on the LED output. */
  public LEDSubsystem() {
    // Setting the length is slow, so we only do it once, here in the constructor.
    m_led.setLength(m_buffer.getLength());
    m_led.setData(m_buffer);
    m_led.start();
  }

  @Override
  public void periodic() {
    // Runs every 20ms, AFTER commands have painted the buffer. Push the colors to the strip.
    m_led.setData(m_buffer);

    // Show the current state on the dashboard -- very handy for debugging!
    SmartDashboard.putString("LED State", m_stateMachine.getCurrentState().name());
  }

  /**
   * Paints a pattern onto the strip one time. Call this every loop for animations to move.
   *
   * @param pattern the pattern to show
   */
  public void applyPattern(LEDPattern pattern) {
    pattern.applyTo(m_buffer);
  }

  /**
   * A command that shows a pattern for as long as the command runs.
   *
   * @param pattern the pattern to show
   * @return the command
   */
  public Command runPattern(LEDPattern pattern) {
    // run(...) repeats every 20ms while scheduled. ignoringDisable(true) lets the LEDs work while
    // the robot is DISABLED -- normally commands stop when disabled, but we want pretty lights!
    return run(() -> applyPattern(pattern)).ignoringDisable(true).withName("LED Pattern");
  }

  /**
   * Like {@link #runPattern(LEDPattern)}, but asks the supplier which pattern to show every loop.
   * Great for patterns that depend on a sensor.
   *
   * @param patternSupplier gives the pattern to show right now
   * @return the command
   */
  public Command runPattern(Supplier<LEDPattern> patternSupplier) {
    return run(() -> applyPattern(patternSupplier.get()))
        .ignoringDisable(true)
        .withName("LED Pattern (from supplier)");
  }

  /**
   * The command that normally runs on this subsystem (see RobotContainer#setDefaultCommand). Every
   * loop it grabs a fresh snapshot of the robot, lets the state machine pick a state, and shows that
   * state's pattern.
   *
   * @param snapshotSupplier gives us a fresh {@link RobotSnapshot} whenever we ask
   * @return the command
   */
  public Command runStateMachine(Supplier<RobotSnapshot> snapshotSupplier) {
    return run(() -> {
          LEDState state = m_stateMachine.update(snapshotSupplier.get());
          applyPattern(state.pattern);
        })
        .ignoringDisable(true)
        .withName("LED State Machine");
  }

  /**
   * @return the state the LEDs are showing right now
   */
  public LEDState getCurrentState() {
    return m_stateMachine.getCurrentState();
  }
}

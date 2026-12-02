// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter4;

import edu.wpi.first.wpilibj.AddressableLED;
import edu.wpi.first.wpilibj.AddressableLEDBuffer;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.LEDConstants;
import java.util.function.BooleanSupplier;

/** CHAPTER 4 CHECKPOINT: an LED subsystem driven by a state machine. */
public class Chapter4LEDSubsystem extends SubsystemBase {
  private final AddressableLED m_led = new AddressableLED(LEDConstants.kPwmPort);
  private final AddressableLEDBuffer m_buffer = new AddressableLEDBuffer(LEDConstants.kLength);
  private final Chapter4LEDStateMachine m_stateMachine = new Chapter4LEDStateMachine();

  /** Creates the LED subsystem. */
  public Chapter4LEDSubsystem() {
    m_led.setLength(m_buffer.getLength());
    m_led.setData(m_buffer);
    m_led.start();
  }

  @Override
  public void periodic() {
    m_led.setData(m_buffer);
    SmartDashboard.putString("LED State", m_stateMachine.getState().name());
  }

  /**
   * Runs the state machine every loop and shows the current state's pattern.
   *
   * @param intaking is the intake running?
   * @param hasGamePiece is there a game piece?
   * @param scoring are we scoring?
   * @return the command
   */
  public Command runStateMachine(
      BooleanSupplier intaking, BooleanSupplier hasGamePiece, BooleanSupplier scoring) {
    return run(() -> {
          Chapter4LEDState state =
              m_stateMachine.update(
                  intaking.getAsBoolean(), hasGamePiece.getAsBoolean(), scoring.getAsBoolean());
          state.pattern.applyTo(m_buffer);
        })
        .ignoringDisable(true)
        .withName("LED State Machine");
  }
}

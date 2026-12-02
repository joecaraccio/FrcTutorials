// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter4;

import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Constants.OperatorConstants;

/**
 * CHAPTER 4 CHECKPOINT. Hold A = intake, press B = toggle the pretend game piece sensor, hold X =
 * score.
 */
public class Chapter4RobotContainer {
  private final Chapter4LEDSubsystem m_leds = new Chapter4LEDSubsystem();
  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);

  // Pretend game piece sensor. On a real robot: a beam break, limit switch, distance sensor...
  private boolean m_hasGamePiece = false;

  /** Sets up the LEDs and buttons. */
  public Chapter4RobotContainer() {
    m_driverController.b().onTrue(Commands.runOnce(() -> m_hasGamePiece = !m_hasGamePiece));
    m_driverController.x().onFalse(Commands.runOnce(() -> m_hasGamePiece = false));

    m_leds.setDefaultCommand(
        m_leds.runStateMachine(
            m_driverController.a(), // Trigger objects are also BooleanSuppliers!
            () -> m_hasGamePiece,
            m_driverController.x()));

    SmartDashboard.putData("Toggle Game Piece", Commands.runOnce(() -> m_hasGamePiece = !m_hasGamePiece).ignoringDisable(true));
  }
}

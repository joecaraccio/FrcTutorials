// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter3;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Constants.OperatorConstants;
import frc.robot.Constants.DistanceSensorConstants;
import frc.robot.subsystems.DistanceSensorSubsystem;
import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.util.Color;
import frc.robot.led.RobotSnapshot;
import frc.robot.subsystems.LEDSubsystem;

/**
 * CHAPTER 3 CHECKPOINT: hold Y for the proximity light (green / yellow / red by distance). B still
 * toggles the pretend game piece. Uses the finished DistanceSensorSubsystem (which also has
 * getCloseness() from Chapter 4).
 */
public class Chapter3RobotContainer {
  private final LEDSubsystem m_leds = new LEDSubsystem();
  private final DistanceSensorSubsystem m_distanceSensor = new DistanceSensorSubsystem();


  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);

  // We don't have a real intake or sensor in this tutorial, so we fake one with a variable.
  // On a real robot this would be something like: m_beamBreak.get()
  private boolean m_hasGamePiece = false;

  /** The container for the robot. Contains subsystems, OI devices, and commands. */
  public Chapter3RobotContainer() {
    configureBindings();

    // The state machine runs whenever no other command is using the LEDs.
    m_leds.setDefaultCommand(m_leds.runStateMachine(this::takeSnapshot));
  }

  private void configureBindings() {
    // B: toggle our pretend game piece sensor.
    m_driverController.b().onTrue(Commands.runOnce(() -> m_hasGamePiece = !m_hasGamePiece));

    // X released after scoring: the game piece is gone.
    m_driverController.x().onFalse(Commands.runOnce(() -> m_hasGamePiece = false));

    // Y: proximity light. Green = game piece distance, yellow = close, red = far / nothing seen.
    m_driverController.y().whileTrue(m_leds.runPattern(this::proximityPattern));
  }

  private static final LEDPattern kGreen = LEDPattern.solid(Color.kLime);
  private static final LEDPattern kYellow = LEDPattern.solid(Color.kYellow);
  private static final LEDPattern kRed = LEDPattern.solid(Color.kRed);

  /** Picks a color based on how far away the object is. Called every 20ms while Y is held. */
  private LEDPattern proximityPattern() {
    if (m_distanceSensor.isObjectWithin(DistanceSensorConstants.kGamePieceThresholdMm)) {
      return kGreen;
    } else if (m_distanceSensor.isObjectWithin(DistanceSensorConstants.kCloseThresholdMm)) {
      return kYellow;
    } else {
      return kRed;
    }
  }

  /**
   * Gathers everything the LEDs care about into one {@link RobotSnapshot}. Called every 20ms by the
   * LED state machine command.
   */
  private RobotSnapshot takeSnapshot() {
    RobotSnapshot snapshot =
        RobotSnapshot.fromDriverStation(
            DriverStation.getMatchTime(),
            m_driverController.a().getAsBoolean(),
            m_hasGamePiece,
            m_driverController.x().getAsBoolean());

    // Put some values on the dashboard so we can see what the state machine sees.
    SmartDashboard.putNumber("Match Time", snapshot.matchTime());
    SmartDashboard.putBoolean("Has Game Piece", snapshot.hasGamePiece());
    return snapshot;
  }

}

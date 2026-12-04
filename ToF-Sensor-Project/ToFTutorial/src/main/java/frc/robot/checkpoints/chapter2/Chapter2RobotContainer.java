// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter2;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Constants.OperatorConstants;

import frc.robot.led.RobotSnapshot;
import frc.robot.subsystems.LEDSubsystem;

/**
 * CHAPTER 2 CHECKPOINT: Tutorial 1's finished RobotContainer, plus the Time of Flight sensor. The
 * sensor only shows its value on the dashboard so far. B still toggles the pretend game piece.
 */
public class Chapter2RobotContainer {
  private final LEDSubsystem m_leds = new LEDSubsystem();
  private final Chapter2DistanceSensorSubsystem m_distanceSensor =
      new Chapter2DistanceSensorSubsystem();


  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);

  // We don't have a real intake or sensor in this tutorial, so we fake one with a variable.
  // On a real robot this would be something like: m_beamBreak.get()
  private boolean m_hasGamePiece = false;

  /** The container for the robot. Contains subsystems, OI devices, and commands. */
  public Chapter2RobotContainer() {
    configureBindings();

    // The state machine runs whenever no other command is using the LEDs.
    m_leds.setDefaultCommand(m_leds.runStateMachine(this::takeSnapshot));
  }

  private void configureBindings() {
    // B: toggle our pretend game piece sensor.
    m_driverController.b().onTrue(Commands.runOnce(() -> m_hasGamePiece = !m_hasGamePiece));

    // X released after scoring: the game piece is gone.
    m_driverController.x().onFalse(Commands.runOnce(() -> m_hasGamePiece = false));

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

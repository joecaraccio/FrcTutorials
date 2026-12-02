// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Constants.OperatorConstants;
import frc.robot.led.RobotSnapshot;
import frc.robot.subsystems.LEDSubsystem;

/**
 * This class is where the bulk of the robot should be declared. Subsystems, controllers and button
 * bindings all live here.
 *
 * <p>Controls (Xbox controller in port 0, or "Keyboard 0" in the simulator):
 *
 * <ul>
 *   <li>A (hold) - run the "intake" (LEDs blink orange)
 *   <li>B (press) - pretend a game piece sensor changed (toggle has/doesn't have a piece)
 *   <li>X (hold) - "score" (LEDs show a scrolling comet and we drop the game piece)
 * </ul>
 */
public class RobotContainer {
  private final LEDSubsystem m_leds = new LEDSubsystem();

  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);

  // We don't have a real intake or sensor in this tutorial, so we fake one with a variable.
  // On a real robot this would be something like: m_beamBreak.get()
  private boolean m_hasGamePiece = false;

  /** The container for the robot. Contains subsystems, OI devices, and commands. */
  public RobotContainer() {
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

  /**
   * Use this to pass the autonomous command to the main {@link Robot} class.
   *
   * @return the command to run in autonomous
   */
  public Command getAutonomousCommand() {
    // This tutorial has no autonomous routine. The LEDs still show the AUTONOMOUS state!
    return Commands.none();
  }
}

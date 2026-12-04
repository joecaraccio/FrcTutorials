// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.LEDPattern.GradientType;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj.util.Color;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import edu.wpi.first.wpilibj2.command.button.Trigger;
import frc.robot.Constants.DistanceSensorConstants;
import frc.robot.Constants.OperatorConstants;
import frc.robot.led.RobotSnapshot;
import frc.robot.subsystems.DistanceSensorSubsystem;
import frc.robot.subsystems.LEDSubsystem;

/**
 * This class is where the bulk of the robot should be declared. Subsystems, controllers and button
 * bindings all live here.
 *
 * <p>Controls (Xbox controller in port 0, or "Keyboard 0" in the simulator):
 *
 * <ul>
 *   <li>A (hold) - run the "intake" (LEDs blink orange)
 *   <li>B (hold) - distance gauge: more LEDs light up the closer something is to the sensor
 *   <li>X (hold) - "score" (LEDs show a scrolling comet)
 *   <li>Y (hold) - proximity light: green / yellow / red depending on distance
 * </ul>
 *
 * <p>The game piece sensor is now the REAL Time of Flight sensor (Tutorial 2). In the simulator,
 * type a distance into "Other Devices" -> "TimeOfFlight[1]" -> "Range (mm)".
 */
public class RobotContainer {
  private final LEDSubsystem m_leds = new LEDSubsystem();
  private final DistanceSensorSubsystem m_distanceSensor = new DistanceSensorSubsystem();

  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);

  // TUTORIAL 2: the game piece "sensor" is now the Time of Flight sensor instead of a button.
  // debounce(0.1) means it must be true for 0.1 seconds in a row before we believe it. That stops
  // a single noisy reading from making the LEDs flicker.
  private final Trigger m_hasGamePiece =
      m_distanceSensor.objectWithin(DistanceSensorConstants.kGamePieceThresholdMm).debounce(0.1);

  /** The container for the robot. Contains subsystems, OI devices, and commands. */
  public RobotContainer() {
    configureBindings();

    // The state machine runs whenever no other command is using the LEDs.
    m_leds.setDefaultCommand(m_leds.runStateMachine(this::takeSnapshot));
  }

  private void configureBindings() {
    // Y: proximity light. Green = game piece distance, yellow = close, red = far / nothing seen.
    m_driverController.y().whileTrue(m_leds.runPattern(this::proximityPattern));

    // B: distance gauge. A green-to-red bar that grows as things get closer.
    LEDPattern gauge =
        LEDPattern.gradient(GradientType.kDiscontinuous, Color.kLime, Color.kYellow, Color.kRed)
            .mask(LEDPattern.progressMaskLayer(m_distanceSensor::getCloseness));
    m_driverController.b().whileTrue(m_leds.runPattern(gauge));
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
            m_hasGamePiece.getAsBoolean(),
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
    return Commands.none();
  }
}

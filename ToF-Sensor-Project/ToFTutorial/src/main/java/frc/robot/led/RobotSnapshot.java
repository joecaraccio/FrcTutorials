// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.led;

import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.DriverStation.Alliance;
import java.util.Optional;

/**
 * A "photo" of everything the LEDs care about, taken at one instant.
 *
 * <p>A {@code record} is a short way to write a class that just holds data. Java automatically
 * writes the constructor and the getter methods ({@code snapshot.enabled()}, {@code
 * snapshot.alliance()}, ...) for us.
 *
 * <p>Why bother? Because the state machine only reads this record, we can write unit tests that
 * hand it ANY situation ("red alliance, teleop, 3 seconds left") without a real robot.
 *
 * @param dsAttached is a Driver Station connected?
 * @param eStopped is the robot emergency stopped?
 * @param enabled is the robot enabled?
 * @param autonomous is the robot in autonomous mode?
 * @param alliance red, blue, or empty if unknown
 * @param matchTime seconds left in this period, or -1 if unknown
 * @param fmsAttached are we on a real competition field (FMS = Field Management System)?
 * @param intaking is the driver running the intake?
 * @param hasGamePiece is a game piece in the robot? (normally from a sensor)
 * @param scoring is the robot scoring right now?
 */
public record RobotSnapshot(
    boolean dsAttached,
    boolean eStopped,
    boolean enabled,
    boolean autonomous,
    Optional<Alliance> alliance,
    double matchTime,
    boolean fmsAttached,
    boolean intaking,
    boolean hasGamePiece,
    boolean scoring) {

  /**
   * Builds a snapshot from the real Driver Station plus our own robot information.
   *
   * @param matchTime seconds left in the period (see RobotContainer for where this comes from)
   * @param intaking is the intake running?
   * @param hasGamePiece do we have a game piece?
   * @param scoring are we scoring?
   * @return the snapshot
   */
  public static RobotSnapshot fromDriverStation(
      double matchTime, boolean intaking, boolean hasGamePiece, boolean scoring) {
    return new RobotSnapshot(
        DriverStation.isDSAttached(),
        DriverStation.isEStopped(),
        DriverStation.isEnabled(),
        DriverStation.isAutonomous(),
        DriverStation.getAlliance(),
        matchTime,
        DriverStation.isFMSAttached(),
        intaking,
        hasGamePiece,
        scoring);
  }
}

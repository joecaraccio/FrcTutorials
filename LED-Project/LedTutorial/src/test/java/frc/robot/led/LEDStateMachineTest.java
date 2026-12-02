// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.led;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.wpi.first.hal.HAL;
import edu.wpi.first.wpilibj.DriverStation.Alliance;
import java.util.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests check our logic WITHOUT a robot. Run them with the "WPILib: Test Robot Code" command
 * in VS Code (or "./gradlew test"). If a test fails, the build tells you which one and why.
 */
class LEDStateMachineTest {
  private LEDStateMachine m_stateMachine;

  @BeforeAll
  static void startHal() {
    // LEDPattern talks to the HAL, so start it once before any test.
    HAL.initialize(500, 0);
  }

  @BeforeEach
  void setup() {
    m_stateMachine = new LEDStateMachine();
  }

  /** A teleop-enabled, red-alliance snapshot with nothing special going on. */
  private static RobotSnapshot teleop(
      double matchTime, boolean intaking, boolean hasGamePiece, boolean scoring) {
    return new RobotSnapshot(
        true, false, true, false, Optional.of(Alliance.Red), matchTime, true, intaking,
        hasGamePiece, scoring);
  }

  @Test
  void estopBeatsEverything() {
    var snapshot =
        new RobotSnapshot(
            true, true, true, false, Optional.of(Alliance.Red), 3, true, true, true, true);
    assertEquals(LEDState.ESTOPPED, m_stateMachine.update(snapshot, 0));
  }

  @Test
  void noDriverStation() {
    var snapshot =
        new RobotSnapshot(false, false, false, false, Optional.empty(), -1, false, false, false,
            false);
    assertEquals(LEDState.NO_DRIVER_STATION, m_stateMachine.update(snapshot, 0));
  }

  @Test
  void disabledShowsAllianceColor() {
    var red =
        new RobotSnapshot(true, false, false, false, Optional.of(Alliance.Red), -1, false, false,
            false, false);
    var blue =
        new RobotSnapshot(true, false, false, false, Optional.of(Alliance.Blue), -1, false, false,
            false, false);
    var unknown =
        new RobotSnapshot(true, false, false, false, Optional.empty(), -1, false, false, false,
            false);
    assertEquals(LEDState.DISABLED_RED, m_stateMachine.update(red, 0));
    assertEquals(LEDState.DISABLED_BLUE, m_stateMachine.update(blue, 0));
    assertEquals(LEDState.DISABLED_NO_ALLIANCE, m_stateMachine.update(unknown, 0));
  }

  @Test
  void autonomous() {
    var snapshot =
        new RobotSnapshot(true, false, true, true, Optional.of(Alliance.Blue), 12, true, false,
            false, false);
    assertEquals(LEDState.AUTONOMOUS, m_stateMachine.update(snapshot, 0));
  }

  @Test
  void teleopIdleShowsAllianceColor() {
    assertEquals(LEDState.TELEOP_RED, m_stateMachine.update(teleop(100, false, false, false), 0));
  }

  @Test
  void unknownMatchTimeIsNotEndgame() {
    // -1 means "unknown". It is less than 20, but it must NOT trigger the endgame warning!
    assertEquals(LEDState.TELEOP_RED, m_stateMachine.update(teleop(-1, false, false, false), 0));
  }

  @Test
  void endgameAndFinalCountdown() {
    assertEquals(
        LEDState.ENDGAME_WARNING, m_stateMachine.update(teleop(19.5, false, false, false), 0));
    assertEquals(
        LEDState.FINAL_COUNTDOWN, m_stateMachine.update(teleop(4.0, false, false, false), 0));
  }

  @Test
  void fullGamePieceCycle() {
    // Start intaking
    assertEquals(LEDState.INTAKING, m_stateMachine.update(teleop(100, true, false, false), 0.0));
    // Sensor sees a game piece -> flash
    assertEquals(
        LEDState.GOT_GAME_PIECE, m_stateMachine.update(teleop(100, true, true, false), 0.1));
    // Still flashing half a second later
    assertEquals(
        LEDState.GOT_GAME_PIECE, m_stateMachine.update(teleop(100, false, true, false), 0.6));
    // After 1 second -> solid
    assertEquals(
        LEDState.HAS_GAME_PIECE, m_stateMachine.update(teleop(100, false, true, false), 1.2));
    // Score
    assertEquals(LEDState.SCORING, m_stateMachine.update(teleop(100, false, true, true), 2.0));
    // Release score button and the piece is gone -> back to idle (alliance color)
    assertEquals(
        LEDState.TELEOP_RED, m_stateMachine.update(teleop(100, false, false, false), 2.5));
  }

  @Test
  void gamePieceIsRememberedDuringEndgameWarning() {
    m_stateMachine.update(teleop(30, false, true, false), 0.0);
    // Endgame covers it up...
    assertEquals(
        LEDState.ENDGAME_WARNING, m_stateMachine.update(teleop(19, false, true, false), 5.0));
    // ...but layer 1 still knows we have a game piece.
    assertEquals(LEDState.HAS_GAME_PIECE, m_stateMachine.getGamePieceState());
  }
}

// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.led;

import edu.wpi.first.wpilibj.DriverStation.Alliance;
import edu.wpi.first.wpilibj.Timer;
import frc.robot.Constants.LEDConstants;

/**
 * Decides which {@link LEDState} the LEDs should be in. It works in two layers:
 *
 * <p><b>Layer 1 -- the game piece state machine</b> (from Chapter 4). It remembers which state it
 * is in and only moves to another state when a rule says so:
 *
 * <pre>
 *   IDLE ----(A held)----------------> INTAKING
 *   IDLE / INTAKING --(got piece)----> GOT_GAME_PIECE
 *   INTAKING --(A released)----------> IDLE
 *   GOT_GAME_PIECE --(after 1 sec)---> HAS_GAME_PIECE
 *   HAS_GAME_PIECE --(X held)--------> SCORING
 *   SCORING --(X released)-----------> IDLE
 *   any state --(piece disappears)---> IDLE
 * </pre>
 *
 * <p><b>Layer 2 -- robot status overrides</b> (from Chapter 5). Some things are more important
 * than the game piece, so they "cover up" layer 1. Checked from most to least important:
 *
 * <pre>
 *   1. E-Stopped                  -> ESTOPPED
 *   2. No Driver Station          -> NO_DRIVER_STATION
 *   3. Disabled                   -> DISABLED_RED / DISABLED_BLUE / DISABLED_NO_ALLIANCE
 *   4. Autonomous                 -> AUTONOMOUS
 *   5. Teleop, last 5 seconds     -> FINAL_COUNTDOWN
 *   6. Teleop, last 20 seconds    -> ENDGAME_WARNING
 *   7. Otherwise                  -> whatever layer 1 says
 *                                    (IDLE becomes TELEOP_RED / TELEOP_BLUE if we know our alliance)
 * </pre>
 */
public class LEDStateMachine {
  /** How long to flash after picking up a game piece. */
  public static final double kGotGamePieceFlashSeconds = 1.0;

  // Layer 1's memory: which game piece state are we in, and since when?
  private LEDState m_gamePieceState = LEDState.IDLE;
  private double m_stateStartTime = 0.0;

  // What the LEDs are actually showing (after layer 2).
  private LEDState m_currentState = LEDState.IDLE;

  /**
   * Looks at the robot and picks the state for this loop. Call this every 20ms.
   *
   * @param robot a snapshot of the robot right now
   * @return the chosen state
   */
  public LEDState update(RobotSnapshot robot) {
    return update(robot, Timer.getFPGATimestamp());
  }

  /**
   * Same as {@link #update(RobotSnapshot)}, but you tell it what time it is. Unit tests use this so
   * they can pretend time is passing without actually waiting.
   *
   * @param robot a snapshot of the robot right now
   * @param nowSeconds the current time in seconds
   * @return the chosen state
   */
  public LEDState update(RobotSnapshot robot, double nowSeconds) {
    // Always keep layer 1 up to date, even when layer 2 is covering it up. That way, if we pick
    // up a game piece during the endgame warning, we still remember we have it afterwards.
    updateGamePieceState(robot, nowSeconds);

    m_currentState = applyOverrides(robot);
    return m_currentState;
  }

  /**
   * @return the state picked by the most recent {@link #update} call
   */
  public LEDState getCurrentState() {
    return m_currentState;
  }

  /**
   * @return layer 1's state (useful for debugging and tests)
   */
  public LEDState getGamePieceState() {
    return m_gamePieceState;
  }

  // ---------------------------------------------------------------------------------------------
  // Layer 1: the game piece state machine
  // ---------------------------------------------------------------------------------------------

  private void updateGamePieceState(RobotSnapshot robot, double nowSeconds) {
    double timeInState = nowSeconds - m_stateStartTime;

    // A "switch" picks which block of code to run based on the current state.
    // Each block only answers ONE question: "from HERE, where should I go next?"
    LEDState next =
        switch (m_gamePieceState) {
          case IDLE -> {
            if (robot.hasGamePiece()) {
              yield LEDState.GOT_GAME_PIECE;
            } else if (robot.intaking()) {
              yield LEDState.INTAKING;
            }
            yield LEDState.IDLE;
          }
          case INTAKING -> {
            if (robot.hasGamePiece()) {
              yield LEDState.GOT_GAME_PIECE;
            } else if (!robot.intaking()) {
              yield LEDState.IDLE;
            }
            yield LEDState.INTAKING;
          }
          case GOT_GAME_PIECE -> {
            if (!robot.hasGamePiece()) {
              yield LEDState.IDLE;
            } else if (timeInState >= kGotGamePieceFlashSeconds) {
              yield LEDState.HAS_GAME_PIECE;
            }
            yield LEDState.GOT_GAME_PIECE;
          }
          case HAS_GAME_PIECE -> {
            if (!robot.hasGamePiece()) {
              yield LEDState.IDLE;
            } else if (robot.scoring()) {
              yield LEDState.SCORING;
            }
            yield LEDState.HAS_GAME_PIECE;
          }
          case SCORING -> {
            if (!robot.scoring() || !robot.hasGamePiece()) {
              yield LEDState.IDLE;
            }
            yield LEDState.SCORING;
          }
          // Layer 1 never uses the other states, but Java wants every case covered.
          default -> LEDState.IDLE;
        };

    // If the state changed, remember when it happened.
    if (next != m_gamePieceState) {
      m_gamePieceState = next;
      m_stateStartTime = nowSeconds;
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Layer 2: robot status overrides, most important first
  // ---------------------------------------------------------------------------------------------

  private LEDState applyOverrides(RobotSnapshot robot) {
    // 1. Safety first!
    if (robot.eStopped()) {
      return LEDState.ESTOPPED;
    }

    // 2. No Driver Station = no robot control at all. Tell the humans.
    if (!robot.dsAttached()) {
      return LEDState.NO_DRIVER_STATION;
    }

    // 3. Disabled: show our alliance color (or a rainbow if we don't know it).
    if (!robot.enabled()) {
      if (robot.alliance().isEmpty()) {
        return LEDState.DISABLED_NO_ALLIANCE;
      }
      return robot.alliance().get() == Alliance.Red
          ? LEDState.DISABLED_RED
          : LEDState.DISABLED_BLUE;
    }

    // 4. Autonomous: the drivers can't do anything, so just show we're in auto.
    if (robot.autonomous()) {
      return LEDState.AUTONOMOUS;
    }

    // 5 & 6. Match time. matchTime is -1 when unknown, so check it's >= 0 first!
    double timeLeft = robot.matchTime();
    if (timeLeft >= 0 && timeLeft <= LEDConstants.kFinalCountdownSeconds) {
      return LEDState.FINAL_COUNTDOWN;
    }
    if (timeLeft >= 0 && timeLeft <= LEDConstants.kEndgameWarningSeconds) {
      return LEDState.ENDGAME_WARNING;
    }

    // 7. Nothing more important is happening: show layer 1.
    if (m_gamePieceState == LEDState.IDLE && robot.alliance().isPresent()) {
      return robot.alliance().get() == Alliance.Red ? LEDState.TELEOP_RED : LEDState.TELEOP_BLUE;
    }
    return m_gamePieceState;
  }
}

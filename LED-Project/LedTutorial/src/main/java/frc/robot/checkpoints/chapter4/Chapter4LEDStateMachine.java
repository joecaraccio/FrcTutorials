// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter4;

import edu.wpi.first.wpilibj.Timer;

/**
 * CHAPTER 4 CHECKPOINT: a state machine. It remembers the current state, and every loop it checks
 * the rules for leaving that state.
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
 */
public class Chapter4LEDStateMachine {
  /** How long to flash after picking up a game piece. */
  public static final double kGotGamePieceFlashSeconds = 1.0;

  private Chapter4LEDState m_state = Chapter4LEDState.IDLE;
  private double m_stateStartTime = 0.0;

  /**
   * Checks the rules and moves to a new state if needed. Call every 20ms.
   *
   * @param intaking is the intake button held?
   * @param hasGamePiece is there a game piece in the robot?
   * @param scoring is the score button held?
   * @return the (possibly new) current state
   */
  public Chapter4LEDState update(boolean intaking, boolean hasGamePiece, boolean scoring) {
    double now = Timer.getFPGATimestamp();
    double timeInState = now - m_stateStartTime;

    Chapter4LEDState next =
        switch (m_state) {
          case IDLE -> {
            if (hasGamePiece) {
              yield Chapter4LEDState.GOT_GAME_PIECE;
            } else if (intaking) {
              yield Chapter4LEDState.INTAKING;
            }
            yield Chapter4LEDState.IDLE;
          }
          case INTAKING -> {
            if (hasGamePiece) {
              yield Chapter4LEDState.GOT_GAME_PIECE;
            } else if (!intaking) {
              yield Chapter4LEDState.IDLE;
            }
            yield Chapter4LEDState.INTAKING;
          }
          case GOT_GAME_PIECE -> {
            if (!hasGamePiece) {
              yield Chapter4LEDState.IDLE;
            } else if (timeInState >= kGotGamePieceFlashSeconds) {
              yield Chapter4LEDState.HAS_GAME_PIECE;
            }
            yield Chapter4LEDState.GOT_GAME_PIECE;
          }
          case HAS_GAME_PIECE -> {
            if (!hasGamePiece) {
              yield Chapter4LEDState.IDLE;
            } else if (scoring) {
              yield Chapter4LEDState.SCORING;
            }
            yield Chapter4LEDState.HAS_GAME_PIECE;
          }
          case SCORING -> {
            if (!scoring || !hasGamePiece) {
              yield Chapter4LEDState.IDLE;
            }
            yield Chapter4LEDState.SCORING;
          }
        };

    if (next != m_state) {
      System.out.println("LED state: " + m_state + " -> " + next);
      m_state = next;
      m_stateStartTime = now;
    }
    return m_state;
  }

  /**
   * @return the current state
   */
  public Chapter4LEDState getState() {
    return m_state;
  }
}

// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter4;

import static edu.wpi.first.units.Units.MetersPerSecond;
import static edu.wpi.first.units.Units.Percent;
import static edu.wpi.first.units.Units.Seconds;

import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.LEDPattern.GradientType;
import edu.wpi.first.wpilibj.util.Color;
import frc.robot.Constants.LEDConstants;

/** CHAPTER 4 CHECKPOINT: the states our LEDs can be in, and the pattern for each. */
public enum Chapter4LEDState {
  /** Nothing happening. Dim white. */
  IDLE(LEDPattern.solid(Color.kWhite).atBrightness(Percent.of(30))),

  /** The intake is running. Orange blink. */
  INTAKING(LEDPattern.solid(Color.kOrange).blink(Seconds.of(0.15))),

  /** We JUST got a game piece. Fast green flash. */
  GOT_GAME_PIECE(LEDPattern.solid(Color.kLime).blink(Seconds.of(0.05))),

  /** We are holding a game piece. Solid green. */
  HAS_GAME_PIECE(LEDPattern.solid(Color.kLime)),

  /** Scoring! A white "comet" scrolling down the strip. */
  SCORING(
      LEDPattern.gradient(GradientType.kDiscontinuous, Color.kWhite, Color.kBlack)
          .scrollAtAbsoluteSpeed(MetersPerSecond.of(2), LEDConstants.kLedSpacing));

  /** The pattern to show while in this state. */
  public final LEDPattern pattern;

  Chapter4LEDState(LEDPattern pattern) {
    this.pattern = pattern;
  }
}

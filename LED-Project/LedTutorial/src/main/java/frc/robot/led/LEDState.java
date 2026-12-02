// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.led;

import static edu.wpi.first.units.Units.MetersPerSecond;
import static edu.wpi.first.units.Units.Percent;
import static edu.wpi.first.units.Units.Seconds;

import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.LEDPattern.GradientType;
import edu.wpi.first.wpilibj.util.Color;
import frc.robot.Constants.LEDConstants;

/**
 * Every "mood" the LEDs can be in. Each state carries the {@link LEDPattern} it shows.
 *
 * <p>An enum is a fixed list of named values. You can't make a new LEDState at runtime -- only the
 * ones listed here exist. That makes it impossible to have a typo like "intakeing".
 */
public enum LEDState {
  // ----- Safety / connection states -----

  /** Emergency stopped. Fast red strobe so everyone notices. */
  ESTOPPED(LEDPattern.solid(Color.kRed).blink(Seconds.of(0.1))),

  /** No Driver Station connected. Slow orange blink = "check your laptop / radio". */
  NO_DRIVER_STATION(LEDPattern.solid(Color.kOrange).blink(Seconds.of(0.5))),

  // ----- Disabled states (robot is on but not moving) -----

  /** Disabled and we don't know our alliance yet. Show off a scrolling rainbow. */
  DISABLED_NO_ALLIANCE(
      LEDPattern.rainbow(255, 128)
          .scrollAtAbsoluteSpeed(MetersPerSecond.of(0.5), LEDConstants.kLedSpacing)),

  /** Disabled on the red alliance. Slow red "breathing". */
  DISABLED_RED(LEDPattern.solid(Color.kRed).breathe(Seconds.of(2))),

  /** Disabled on the blue alliance. Slow blue "breathing". */
  DISABLED_BLUE(LEDPattern.solid(Color.kBlue).breathe(Seconds.of(2))),

  // ----- Match timing states -----

  /** Autonomous is running. Purple and gold scrolling gradient. */
  AUTONOMOUS(
      LEDPattern.gradient(GradientType.kContinuous, Color.kPurple, Color.kGold)
          .scrollAtAbsoluteSpeed(MetersPerSecond.of(1), LEDConstants.kLedSpacing)),

  /** Teleop with little time left. Yellow blink = "get ready to climb / park!". */
  ENDGAME_WARNING(LEDPattern.solid(Color.kYellow).blink(Seconds.of(0.25))),

  /** The last few seconds of the match. Very fast white strobe. */
  FINAL_COUNTDOWN(LEDPattern.solid(Color.kWhite).blink(Seconds.of(0.05))),

  // ----- Game piece states (the Chapter 4 state machine) -----

  /** The intake is running. Orange blink so the driver knows it is on. */
  INTAKING(LEDPattern.solid(Color.kOrange).blink(Seconds.of(0.15))),

  /** We JUST got a game piece. Fast green flash for one second to catch the driver's eye. */
  GOT_GAME_PIECE(LEDPattern.solid(Color.kLime).blink(Seconds.of(0.05))),

  /** We are holding a game piece. Solid green. */
  HAS_GAME_PIECE(LEDPattern.solid(Color.kLime)),

  /** Scoring! A white "comet" scrolling down the strip. */
  SCORING(
      LEDPattern.gradient(GradientType.kDiscontinuous, Color.kWhite, Color.kBlack)
          .scrollAtAbsoluteSpeed(MetersPerSecond.of(2), LEDConstants.kLedSpacing)),

  // ----- Plain teleop states -----

  /** Teleop on the red alliance, nothing special happening. */
  TELEOP_RED(LEDPattern.solid(Color.kRed).atBrightness(Percent.of(50))),

  /** Teleop on the blue alliance, nothing special happening. */
  TELEOP_BLUE(LEDPattern.solid(Color.kBlue).atBrightness(Percent.of(50))),

  /** Teleop, nothing happening, and no alliance is set (common at home/practice). Dim white. */
  IDLE(LEDPattern.solid(Color.kWhite).atBrightness(Percent.of(30)));

  /** The pattern to show while in this state. */
  public final LEDPattern pattern;

  LEDState(LEDPattern pattern) {
    this.pattern = pattern;
  }
}

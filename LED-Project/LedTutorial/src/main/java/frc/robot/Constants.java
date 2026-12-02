// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import static edu.wpi.first.units.Units.Meters;

import edu.wpi.first.units.measure.Distance;

/**
 * The Constants class provides a convenient place for teams to hold robot-wide numerical or boolean
 * constants. This class should not be used for any other purpose. All constants should be declared
 * globally (i.e. public static). Do not put anything functional in this class.
 */
public final class Constants {
  public static class OperatorConstants {
    /** The USB port (in the Driver Station) of the driver's Xbox controller. */
    public static final int kDriverControllerPort = 0;
  }

  public static class LEDConstants {
    /** The roboRIO PWM port the LED strip's data wire is plugged into. Must be a PWM header. */
    public static final int kPwmPort = 9;

    /** How many LEDs (pixels) are on the strip. Count them, or check the product page! */
    public static final int kLength = 60;

    /** How far apart LEDs are. A "60 LEDs per meter" strip has 1/60 of a meter between LEDs. */
    public static final Distance kLedSpacing = Meters.of(1.0 / 60.0);

    /** When this many seconds (or fewer) remain in teleop, start the endgame warning. */
    public static final double kEndgameWarningSeconds = 20.0;

    /** When this many seconds (or fewer) remain, flash the "hurry up!" countdown. */
    public static final double kFinalCountdownSeconds = 5.0;
  }
}

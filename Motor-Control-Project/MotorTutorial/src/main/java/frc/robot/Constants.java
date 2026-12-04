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

    /** TUTORIAL 3: the operator's Xbox controller (port 1, or "Keyboard 1" in the simulator). */
    public static final int kOperatorControllerPort = 1;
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

  public static class DistanceSensorConstants {
    /** The CAN ID of the Playing With Fusion Time of Flight sensor. Set it on the PWF config page. */
    public static final int kCanId = 1;

    /** How long each measurement takes, in milliseconds (24 to 1000). Shorter = faster, noisier. */
    public static final double kSampleTimeMs = 24;

    /** Anything closer than this (millimeters) counts as "we have a game piece". 100mm = 10cm. */
    public static final double kGamePieceThresholdMm = 100;

    /** Proximity light: closer than this is "close" (yellow). */
    public static final double kCloseThresholdMm = 300;

    /** The distance gauge shows 0 to this many millimeters. Short mode can see about 1300mm. */
    public static final double kGaugeMaxMm = 1000;
  }

  public static class MotorConstants {
    /** The CAN ID of the Falcon 500's built-in Talon FX. Set it with Phoenix Tuner X. */
    public static final int kCanId = 2;

    /** "Slow" button speed: 10% of full power. Duty cycle goes from -1.0 to 1.0. */
    public static final double kSlowSpeed = 0.1;

    /** The joystick can ask for at most this much power (30%). Keep it low on a bare motor! */
    public static final double kJoystickMaxSpeed = 0.3;

    /** Joystick readings smaller than this are treated as 0 (sticks never rest exactly at 0). */
    public static final double kJoystickDeadband = 0.1;

    /** The position-control button moves the motor to this many rotations. */
    public static final double kTargetRotations = 10.0;

    /** "Close enough" for the position loop, in rotations. */
    public static final double kToleranceRotations = 0.1;

    /**
     * Never let the motor pull more than this many amps from the battery (protects the breaker and
     * the battery, and keeps a bare motor from jumping too hard).
     */
    public static final double kSupplyCurrentLimitAmps = 30;

    // ---- PID gains for position control (Slot 0). Units: volts per rotation of error. ----
    // Chapter 4 starts with kP = 1 and nothing else. Chapter 5 tunes them to these values.

    /** Proportional gain: volts of output for every rotation of error. */
    public static final double kP = 5.0;

    /** Integral gain: volts per (rotation x second) of accumulated error. Usually 0. */
    public static final double kI = 0.0;

    /** Derivative gain: volts per (rotation per second) of speed. Adds "braking". */
    public static final double kD = 0.15;

    /**
     * Simulator only: how hard the motor is to spin up (moment of inertia, kg*m^2). A bare motor's
     * spinning part (the rotor) is very light, so this is a small number.
     */
    public static final double kSimMomentOfInertia = 0.0001;
  }
}

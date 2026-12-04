// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.subsystems;

import com.playingwithfusion.TimeOfFlight;
import com.playingwithfusion.TimeOfFlight.RangingMode;
import edu.wpi.first.hal.SimBoolean;
import edu.wpi.first.hal.SimDevice;
import edu.wpi.first.hal.SimDevice.Direction;
import edu.wpi.first.hal.SimDouble;
import edu.wpi.first.math.MathUtil;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import edu.wpi.first.wpilibj2.command.button.Trigger;
import frc.robot.Constants.DistanceSensorConstants;

/**
 * A Playing With Fusion Time of Flight (ToF) distance sensor on the CAN bus.
 *
 * <p>It shines invisible infrared laser light and times how long the light takes to bounce back.
 * Light is fast, so the sensor can measure distance many times a second.
 *
 * <p>The PWF library doesn't simulate the sensor, so in the simulator we make a pretend sensor (a
 * "SimDevice") whose distance you can type into the simulator's "Other Devices" window.
 */
public class DistanceSensorSubsystem extends SubsystemBase {
  // The real sensor. The number is its CAN ID, so the code can find it on the CAN bus.
  private final TimeOfFlight m_sensor = new TimeOfFlight(DistanceSensorConstants.kCanId);

  // Simulator-only pretend sensor. On a real robot SimDevice.create(...) returns null.
  private final SimDevice m_simDevice = SimDevice.create("TimeOfFlight", DistanceSensorConstants.kCanId);
  private SimDouble m_simRangeMm;
  private SimBoolean m_simRangeValid;

  // The latest reading. We read the sensor ONCE per loop (in periodic) and save it here, so
  // everyone who asks during this loop gets the same answer.
  private double m_distanceMm = 0;
  private boolean m_rangeValid = false;

  /** Creates the subsystem and sets up the sensor. */
  public DistanceSensorSubsystem() {
    // Short mode: works up to about 1.3m and isn't bothered much by bright lights.
    m_sensor.setRangingMode(RangingMode.Short, DistanceSensorConstants.kSampleTimeMs);

    if (m_simDevice != null) {
      // kInput means "the simulator user types this in".
      m_simRangeMm = m_simDevice.createDouble("Range (mm)", Direction.kInput, 500.0);
      m_simRangeValid = m_simDevice.createBoolean("Range Valid", Direction.kInput, true);
    }
  }

  @Override
  public void periodic() {
    if (m_simDevice != null) {
      // Simulator: use the values typed into the "Other Devices" window.
      m_distanceMm = m_simRangeMm.get();
      m_rangeValid = m_simRangeValid.get();
    } else {
      // Real robot: ask the sensor.
      m_distanceMm = m_sensor.getRange();
      m_rangeValid = m_sensor.isRangeValid();
    }

    // Show the values on the dashboard so we can SEE what the sensor sees.
    SmartDashboard.putNumber("ToF/Distance (mm)", m_distanceMm);
    SmartDashboard.putBoolean("ToF/Range Valid", m_rangeValid);
    SmartDashboard.putBoolean(
        "ToF/Game Piece Close", isObjectWithin(DistanceSensorConstants.kGamePieceThresholdMm));
    if (m_simDevice == null) {
      SmartDashboard.putString("ToF/Status", m_sensor.getStatus().name());
    }
  }

  /**
   * @return the last measured distance in millimeters (only trust it if {@link #isRangeValid()})
   */
  public double getDistanceMm() {
    return m_distanceMm;
  }

  /**
   * @return true if the last measurement was good
   */
  public boolean isRangeValid() {
    return m_rangeValid;
  }

  /**
   * Is something closer than the given distance?
   *
   * @param thresholdMm the distance in millimeters
   * @return true if the reading is valid AND closer than (or equal to) the threshold
   */
  public boolean isObjectWithin(double thresholdMm) {
    return isWithin(m_distanceMm, m_rangeValid, thresholdMm);
  }

  /**
   * A {@link Trigger} that is true while something is closer than the given distance. Triggers can
   * start commands, just like buttons!
   *
   * @param thresholdMm the distance in millimeters
   * @return the trigger
   */
  public Trigger objectWithin(double thresholdMm) {
    return new Trigger(() -> isObjectWithin(thresholdMm));
  }

  /**
   * How close is the object, from 0.0 (at or beyond {@code kGaugeMaxMm}, or no valid reading) to
   * 1.0 (touching the sensor). Used by the LED distance gauge.
   *
   * @return closeness from 0.0 to 1.0
   */
  public double getCloseness() {
    return closeness(m_distanceMm, m_rangeValid, DistanceSensorConstants.kGaugeMaxMm);
  }

  // ---- Pure math, kept "static" so unit tests can check it without any hardware ----

  /**
   * @param distanceMm measured distance
   * @param valid was the measurement valid?
   * @param thresholdMm the threshold
   * @return true if valid and distance <= threshold
   */
  public static boolean isWithin(double distanceMm, boolean valid, double thresholdMm) {
    return valid && distanceMm <= thresholdMm;
  }

  /**
   * @param distanceMm measured distance
   * @param valid was the measurement valid?
   * @param maxMm the distance that counts as 0.0 closeness
   * @return 1.0 when touching, 0.0 at maxMm or farther (or when invalid)
   */
  public static double closeness(double distanceMm, boolean valid, double maxMm) {
    if (!valid) {
      return 0.0;
    }
    return MathUtil.clamp(1.0 - distanceMm / maxMm, 0.0, 1.0);
  }
}

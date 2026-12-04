// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter2;

import com.playingwithfusion.TimeOfFlight;
import com.playingwithfusion.TimeOfFlight.RangingMode;
import edu.wpi.first.hal.SimBoolean;
import edu.wpi.first.hal.SimDevice;
import edu.wpi.first.hal.SimDevice.Direction;
import edu.wpi.first.hal.SimDouble;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.DistanceSensorConstants;

/** CHAPTER 2 CHECKPOINT: read the Time of Flight sensor and show the value on the dashboard. */
public class Chapter2DistanceSensorSubsystem extends SubsystemBase {
  // The real sensor. The number is its CAN ID, so the code can find it on the CAN bus.
  private final TimeOfFlight m_sensor = new TimeOfFlight(DistanceSensorConstants.kCanId);

  // Simulator-only pretend sensor. On a real robot SimDevice.create(...) returns null.
  private final SimDevice m_simDevice =
      SimDevice.create("TimeOfFlight", DistanceSensorConstants.kCanId);
  private SimDouble m_simRangeMm;
  private SimBoolean m_simRangeValid;

  // The latest reading, updated once per loop in periodic().
  private double m_distanceMm = 0;
  private boolean m_rangeValid = false;

  /** Creates the subsystem and sets up the sensor. */
  public Chapter2DistanceSensorSubsystem() {
    m_sensor.setRangingMode(RangingMode.Short, DistanceSensorConstants.kSampleTimeMs);

    if (m_simDevice != null) {
      m_simRangeMm = m_simDevice.createDouble("Range (mm)", Direction.kInput, 500.0);
      m_simRangeValid = m_simDevice.createBoolean("Range Valid", Direction.kInput, true);
    }
  }

  @Override
  public void periodic() {
    if (m_simDevice != null) {
      m_distanceMm = m_simRangeMm.get();
      m_rangeValid = m_simRangeValid.get();
    } else {
      m_distanceMm = m_sensor.getRange();
      m_rangeValid = m_sensor.isRangeValid();
    }

    SmartDashboard.putNumber("ToF/Distance (mm)", m_distanceMm);
    SmartDashboard.putBoolean("ToF/Range Valid", m_rangeValid);
    if (m_simDevice == null) {
      SmartDashboard.putString("ToF/Status", m_sensor.getStatus().name());
    }
  }

  /**
   * @return the last measured distance in millimeters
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
}

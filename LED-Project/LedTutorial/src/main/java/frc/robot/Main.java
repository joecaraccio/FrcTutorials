// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import edu.wpi.first.wpilibj.RobotBase;

/**
 * Do NOT add any static variables to this class, or any initialization at all. Unless you know what
 * you are doing, do not modify this file except to change the parameter class to the startRobot
 * call.
 *
 * <p>TUTORIAL NOTE: this project contains "checkpoints" -- a finished copy of the code at the end of
 * each chapter. To run one in the simulator, comment out the normal line below and un-comment the
 * checkpoint you want. Only ONE startRobot line may be active at a time.
 */
public final class Main {
  private Main() {}

  /**
   * Main initialization function. Do not perform any initialization here.
   *
   * <p>If you change your main robot class, change the parameter type.
   */
  public static void main(String... args) {
    // The finished tutorial (Chapter 5: state machine + real match logic)
    RobotBase.startRobot(Robot::new);

    // Chapter 2 checkpoint: solid colors + a button that changes the color
    // RobotBase.startRobot(() -> new frc.robot.checkpoints.CheckpointRobot(
    //     frc.robot.checkpoints.chapter2.Chapter2RobotContainer::new));

    // Chapter 3 checkpoint: animations, picked from a dashboard drop-down
    // RobotBase.startRobot(() -> new frc.robot.checkpoints.CheckpointRobot(
    //     frc.robot.checkpoints.chapter3.Chapter3RobotContainer::new));

    // Chapter 4 checkpoint: a simple LED state machine driven by buttons
    // RobotBase.startRobot(() -> new frc.robot.checkpoints.CheckpointRobot(
    //     frc.robot.checkpoints.chapter4.Chapter4RobotContainer::new));
  }
}

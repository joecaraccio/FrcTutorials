// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints;

import edu.wpi.first.wpilibj.TimedRobot;
import edu.wpi.first.wpilibj2.command.CommandScheduler;
import java.util.function.Supplier;

/**
 * A tiny copy of the template's Robot.java used to run the chapter checkpoints. It just builds the
 * chapter's RobotContainer and runs the command scheduler -- exactly what your own Robot.java does.
 * See Main.java for how to pick a checkpoint.
 */
public class CheckpointRobot extends TimedRobot {
  @SuppressWarnings("unused") // We only need to keep it alive; it sets everything up itself.
  private final Object m_robotContainer;

  /**
   * Creates the robot.
   *
   * @param containerFactory makes the chapter's RobotContainer
   */
  public CheckpointRobot(Supplier<Object> containerFactory) {
    m_robotContainer = containerFactory.get();
  }

  @Override
  public void robotPeriodic() {
    CommandScheduler.getInstance().run();
  }
}

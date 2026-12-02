// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter2;

import edu.wpi.first.wpilibj.util.Color;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Constants.OperatorConstants;

/** CHAPTER 2 CHECKPOINT: red by default, other colors while buttons are held. */
public class Chapter2RobotContainer {
  private final Chapter2LEDSubsystem m_leds = new Chapter2LEDSubsystem();
  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);

  /** Sets up the LEDs and buttons. */
  public Chapter2RobotContainer() {
    // When no button is pressed, the strip is red.
    m_leds.setDefaultCommand(m_leds.solidColor(Color.kRed));

    // While B is held, the strip is blue. Let go and it goes back to red.
    m_driverController.b().whileTrue(m_leds.solidColor(Color.kBlue));

    // While A is held, show individual LEDs.
    m_driverController.a().whileTrue(m_leds.indexDemo());

    // While X is held, show red on the left half and blue on the right half.
    m_driverController.x().whileTrue(m_leds.splitColors(Color.kRed, Color.kBlue));
  }
}

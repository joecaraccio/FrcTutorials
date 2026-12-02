// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter3;

import static edu.wpi.first.units.Units.MetersPerSecond;
import static edu.wpi.first.units.Units.Percent;
import static edu.wpi.first.units.Units.Seconds;

import edu.wpi.first.wpilibj.LEDPattern;
import edu.wpi.first.wpilibj.LEDPattern.GradientType;
import edu.wpi.first.wpilibj.smartdashboard.SendableChooser;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj.util.Color;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Constants.LEDConstants;
import frc.robot.Constants.OperatorConstants;
import java.util.Map;

/**
 * CHAPTER 3 CHECKPOINT: pick an animation from a drop-down on the dashboard ("LED Animation").
 * Hold A for the hand-written chase. Hold B and move the LEFT trigger (keys E and R in the
 * simulator) for a progress bar.
 */
public class Chapter3RobotContainer {
  private final Chapter3LEDSubsystem m_leds = new Chapter3LEDSubsystem();
  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);

  // A drop-down menu that shows up on the dashboard.
  private final SendableChooser<LEDPattern> m_animationChooser = new SendableChooser<>();

  /** Sets up the LEDs, the drop-down and the buttons. */
  public Chapter3RobotContainer() {
    // ---- Building blocks ----
    LEDPattern red = LEDPattern.solid(Color.kRed);
    LEDPattern rainbow = LEDPattern.rainbow(255, 128);
    LEDPattern redToBlue = LEDPattern.gradient(GradientType.kContinuous, Color.kRed, Color.kBlue);

    // ---- Animations made from the building blocks ----
    m_animationChooser.setDefaultOption("Solid red", red);
    m_animationChooser.addOption("Blink red", red.blink(Seconds.of(0.5)));
    m_animationChooser.addOption("Breathe red", red.breathe(Seconds.of(2)));
    m_animationChooser.addOption("Dim red (25%)", red.atBrightness(Percent.of(25)));
    m_animationChooser.addOption("Rainbow", rainbow);
    m_animationChooser.addOption(
        "Scrolling rainbow",
        rainbow.scrollAtAbsoluteSpeed(MetersPerSecond.of(1), LEDConstants.kLedSpacing));
    m_animationChooser.addOption("Red to blue gradient", redToBlue);
    m_animationChooser.addOption(
        "Scrolling gradient",
        redToBlue.scrollAtAbsoluteSpeed(MetersPerSecond.of(0.5), LEDConstants.kLedSpacing));
    m_animationChooser.addOption(
        "Steps (half green, half off)", LEDPattern.steps(Map.of(0.0, Color.kGreen, 0.5, Color.kBlack)));
    m_animationChooser.addOption(
        "Blinking scrolling rainbow (combined!)",
        rainbow
            .scrollAtAbsoluteSpeed(MetersPerSecond.of(1), LEDConstants.kLedSpacing)
            .blink(Seconds.of(0.25)));
    SmartDashboard.putData("LED Animation", m_animationChooser);

    // Default: show whatever the drop-down says.
    m_leds.setDefaultCommand(m_leds.runPattern(m_animationChooser::getSelected));

    // Hold A: the hand-written chase animation.
    m_driverController.a().whileTrue(m_leds.manualChase(Color.kCyan));

    // Hold B: a progress bar controlled by the left trigger (0.0 = empty, 1.0 = full).
    LEDPattern progressBar =
        rainbow.mask(LEDPattern.progressMaskLayer(m_driverController::getLeftTriggerAxis));
    m_driverController.b().whileTrue(m_leds.runPattern(progressBar));
  }
}

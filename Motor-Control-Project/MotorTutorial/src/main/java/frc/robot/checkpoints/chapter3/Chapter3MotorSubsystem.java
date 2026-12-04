// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot.checkpoints.chapter3;

import com.ctre.phoenix6.BaseStatusSignal;
import com.ctre.phoenix6.StatusSignal;
import com.ctre.phoenix6.configs.TalonFXConfiguration;
import com.ctre.phoenix6.controls.DutyCycleOut;
import com.ctre.phoenix6.controls.NeutralOut;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.InvertedValue;
import com.ctre.phoenix6.signals.NeutralModeValue;
import com.ctre.phoenix6.sim.TalonFXSimState;
import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.system.plant.DCMotor;
import edu.wpi.first.math.system.plant.LinearSystemId;
import edu.wpi.first.units.measure.AngularVelocity;
import edu.wpi.first.units.measure.Angle;
import edu.wpi.first.units.measure.Current;
import edu.wpi.first.units.measure.Voltage;
import edu.wpi.first.wpilibj.Notifier;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.RobotController;
import edu.wpi.first.wpilibj.simulation.DCMotorSim;
import edu.wpi.first.wpilibj.smartdashboard.SmartDashboard;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import frc.robot.Constants.MotorConstants;
import java.util.function.DoubleSupplier;

/** CHAPTER 3 CHECKPOINT: buttons and the joystick (duty cycle only). */
public class Chapter3MotorSubsystem extends SubsystemBase {
  // The motor controller. The number is its CAN ID.
  private final TalonFX m_motor = new TalonFX(MotorConstants.kCanId);

  // "Control requests": the different ways we can ask the motor to move. We make each one ONCE
  // and reuse it (Java creates less garbage that way, which keeps the robot loop smooth).
  // withEnableFOC(false): FOC is an extra-power mode that needs a paid Phoenix Pro license.
  private final DutyCycleOut m_dutyCycleRequest = new DutyCycleOut(0).withEnableFOC(false);
  private final NeutralOut m_stopRequest = new NeutralOut();

  // "Status signals": values the motor sends back to us over CAN.
  private final StatusSignal<Angle> m_position = m_motor.getPosition();
  private final StatusSignal<AngularVelocity> m_velocity = m_motor.getVelocity();
  private final StatusSignal<Voltage> m_appliedVoltage = m_motor.getMotorVoltage();
  private final StatusSignal<Current> m_statorCurrent = m_motor.getStatorCurrent();

  /** Creates the subsystem and configures the motor. */
  public Chapter3MotorSubsystem() {
    TalonFXConfiguration config = new TalonFXConfiguration();

    // Brake mode: when we stop, the motor actively resists turning (instead of coasting).
    config.MotorOutput.NeutralMode = NeutralModeValue.Brake;
    // Which way is "forward"? Counter-clockwise when you look at the motor's shaft.
    config.MotorOutput.Inverted = InvertedValue.CounterClockwise_Positive;

    // Current limit: protects the motor, the breaker and the battery.
    config.CurrentLimits.SupplyCurrentLimit = MotorConstants.kSupplyCurrentLimitAmps;
    config.CurrentLimits.SupplyCurrentLimitEnable = true;

    // Send the whole configuration to the motor over CAN.
    m_motor.getConfigurator().apply(config);

    // Call wherever the motor is right now "0 rotations".
    m_motor.setPosition(0);

    if (RobotBase.isSimulation()) {
      startSimulation();
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Commands
  // ---------------------------------------------------------------------------------------------

  /**
   * Spins the motor at a fixed duty cycle while the command runs, then stops it.
   *
   * @param speed from -1.0 (full reverse) to 1.0 (full forward)
   * @return the command
   */
  public Command runAtSpeed(double speed) {
    // runEnd(whileRunning, whenEnded): the first part runs every 20ms, the second once at the end.
    return runEnd(() -> setSpeed(speed), this::stop).withName("Run at " + speed);
  }

  /**
   * Drives the motor from a joystick axis.
   *
   * @param joystick gives the stick position, from -1.0 to 1.0
   * @return the command
   */
  public Command driveWithJoystick(DoubleSupplier joystick) {
    return runEnd(
            () -> {
              // Ignore tiny stick movements, then scale down so full stick = kJoystickMaxSpeed.
              double stick =
                  MathUtil.applyDeadband(joystick.getAsDouble(), MotorConstants.kJoystickDeadband);
              setSpeed(stick * MotorConstants.kJoystickMaxSpeed);
            },
            this::stop)
        .withName("Joystick drive");
  }

  /**
   * Says "wherever the motor is now is 0 rotations".
   *
   * @return the command
   */
  public Command zeroPosition() {
    return runOnce(() -> m_motor.setPosition(0)).ignoringDisable(true).withName("Zero position");
  }

  /**
   * Stops the motor. Used as the default command, so the motor stops when nothing else is using
   * it.
   *
   * @return the command
   */
  public Command stopCommand() {
    return run(this::stop).withName("Stopped");
  }

  // ---------------------------------------------------------------------------------------------
  // Simple methods the commands use
  // ---------------------------------------------------------------------------------------------

  /**
   * @param speed duty cycle, -1.0 to 1.0
   */
  private void setSpeed(double speed) {
    m_motor.setControl(m_dutyCycleRequest.withOutput(speed));
  }

  /** Stop the motor (brake mode, because of our configuration). */
  private void stop() {
    m_motor.setControl(m_stopRequest);
  }

  /**
   * @return the motor's position in rotations
   */
  public double getPositionRotations() {
    return m_position.getValueAsDouble();
  }

  /**
   * @return the motor's speed in rotations per second
   */
  public double getVelocityRps() {
    return m_velocity.getValueAsDouble();
  }

  @Override
  public void periodic() {
    // Get the latest values the motor sent over CAN (all at once, which is faster).
    BaseStatusSignal.refreshAll(
        m_position,
        m_velocity,
        m_appliedVoltage,
        m_statorCurrent);

    SmartDashboard.putNumber("Motor/Position (rotations)", getPositionRotations());
    SmartDashboard.putNumber("Motor/Velocity (rotations per sec)", getVelocityRps());
    SmartDashboard.putNumber("Motor/Applied Voltage", m_appliedVoltage.getValueAsDouble());
    SmartDashboard.putNumber("Motor/Current (amps)", m_statorCurrent.getValueAsDouble());
    SmartDashboard.putString(
        "Motor/Command", getCurrentCommand() == null ? "none" : getCurrentCommand().getName());
  }

  // ---------------------------------------------------------------------------------------------
  // Simulation
  // ---------------------------------------------------------------------------------------------

  // A physics model of a Falcon 500 spinning freely (no gearbox: gear ratio 1).
  private final DCMotorSim m_motorSim =
      new DCMotorSim(
          LinearSystemId.createDCMotorSystem(
              DCMotor.getFalcon500(1), MotorConstants.kSimMomentOfInertia, 1.0),
          DCMotor.getFalcon500(1));

  private static final double kSimLoopPeriodSeconds = 0.005; // 5ms: faster than the robot loop
  private double m_lastSimTime;
  private Notifier m_simNotifier;

  /**
   * In the simulator there's no real motor, so every 5ms we: ask the simulated Talon FX what
   * voltage it's applying, feed that to a physics model, and tell the Talon FX where the
   * (pretend) motor ended up. The Talon FX's own PID loop then reacts, just like on a real robot.
   */
  private void startSimulation() {
    m_lastSimTime = RobotController.getFPGATime() / 1e6;
    m_simNotifier =
        new Notifier(
            () -> {
              double now = RobotController.getFPGATime() / 1e6;
              double dt = now - m_lastSimTime;
              m_lastSimTime = now;

              TalonFXSimState simState = m_motor.getSimState();
              simState.setSupplyVoltage(RobotController.getBatteryVoltage());

              m_motorSim.setInputVoltage(simState.getMotorVoltage());
              m_motorSim.update(dt);

              simState.setRawRotorPosition(m_motorSim.getAngularPositionRotations());
              simState.setRotorVelocity(m_motorSim.getAngularVelocityRPM() / 60.0);
            });
    m_simNotifier.setName("Motor sim");
    m_simNotifier.startPeriodic(kSimLoopPeriodSeconds);
  }
}

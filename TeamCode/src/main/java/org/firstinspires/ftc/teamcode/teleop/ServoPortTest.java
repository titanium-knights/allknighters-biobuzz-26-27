package org.firstinspires.ftc.teamcode.teleop;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.ServoController;
import com.qualcomm.robotcore.hardware.ServoControllerEx;
import com.qualcomm.robotcore.hardware.configuration.LynxConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * Spins the continuous servo plugged into Expansion Hub servo port 0. Hold A = forward, B = reverse.
 * It drives the port directly, so the servo doesn't need a name in the robot config
 * (the Expansion Hub itself does). Use it to tell a dead servo from a code or config problem.
 */
@TeleOp(name = "Servo Port 0 Test", group = "test")
public class ServoPortTest extends OpMode {
    private static final int PORT = 0;
    // A continuous servo reads position as speed: 0 = full reverse, 0.5 = stop, 1 = full forward.
    private static final double REVERSE = 0.0;
    private static final double STOP = 0.5;
    private static final double FORWARD = 1.0;

    private final List<ServoControllerEx> expansionHubs = new ArrayList<>();

    @Override
    public void init() {
        String controlHub = "module " + LynxConstants.CH_EMBEDDED_MODULE_ADDRESS;
        for (ServoController hub : hardwareMap.servoController) {
            if (hub instanceof ServoControllerEx && !hub.getConnectionInfo().endsWith(controlHub)) {
                expansionHubs.add((ServoControllerEx) hub);
            }
        }
        telemetry.addLine(expansionHubs.isEmpty()
                ? "NO EXPANSION HUB FOUND: check its cables and the robot config"
                : "Expansion Hub found. Press Play, then hold A or B.");
    }

    @Override
    public void loop() {
        double command = gamepad1.a ? FORWARD : gamepad1.b ? REVERSE : STOP;
        for (ServoControllerEx hub : expansionHubs) {
            hub.setServoPosition(PORT, command);
            hub.setServoPwmEnable(PORT);
        }
        telemetry.addData("Expansion Hubs found", expansionHubs.size());
        telemetry.addData("Sending to port 0", command == FORWARD ? "FORWARD" : command == REVERSE ? "REVERSE" : "stop (hold A or B)");
    }

    @Override
    public void stop() {
        for (ServoControllerEx hub : expansionHubs) hub.setServoPosition(PORT, STOP);
    }
}

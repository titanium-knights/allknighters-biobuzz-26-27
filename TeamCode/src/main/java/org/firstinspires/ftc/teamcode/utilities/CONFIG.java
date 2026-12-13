package org.firstinspires.ftc.teamcode.utilities;

import com.qualcomm.hardware.limelightvision.LLFieldMap;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

public class CONFIG {
  public static final String LIMELIGHT = "limelight";
  public static final String IMU = "imu"; // the Control Hub's built-in IMU (default config name)
  public static final String PINPOINT = "pinpoint"; // goBILDA Pinpoint, on a Control Hub I2C port

  public static final String FRONT_LEFT = "fl";
  public static final DcMotorSimple.Direction FL_DIRECTION = DcMotorSimple.Direction.REVERSE;

  public static final String FRONT_RIGHT = "fr";
  public static final DcMotorSimple.Direction FR_DIRECTION = DcMotorSimple.Direction.FORWARD;

  public static final String BACK_LEFT = "bl";
  public static final DcMotorSimple.Direction BL_DIRECTION = DcMotorSimple.Direction.REVERSE;

  public static final String BACK_RIGHT = "br";
  public static final DcMotorSimple.Direction BR_DIRECTION = DcMotorSimple.Direction.FORWARD;

  // Placeholder hardware names for the two-turret robot; rename to match the robot config.
  public static final String POLLEN_FLYWHEEL = "shootMotor";
  public static final String POLLEN_AIM_SERVO = "PollenAimServo";
  public static final String NECTAR_FLYWHEEL = "NectarFlywheel";
  public static final String NECTAR_AIM_SERVO = "NectarAimServo";

  //Apriltag IDS. The position is based on looking at the field if the red is on the left
    public static final int backRedRightTagID = 34;
    public static final int backBlueLeftTagID = 45;
    public static final int FrontRedRightTagID = 30;
    public static final int FrontBlueLeftTagID = 41;
    public static final int[] ValidIDs = {backRedRightTagID, backBlueLeftTagID, FrontRedRightTagID, FrontBlueLeftTagID};

    // First ID of each alliance's tag groups, from the SDK's BIOBUZZ tag library. A group is 4 tags in a row (30-33, 34-37, ...).
    public static final int TAGS_PER_GROUP = 4;
    public static final double[] TAG_OFFSETS_INCHES = {-6.5, -2.75, 2.75, 6.5}; // each tag's distance from the middle of its group, in ID order
    public static final int[] RED_TAG_GROUPS = {30, 34};
    public static final int[] BLUE_TAG_GROUPS = {38, 42};
}

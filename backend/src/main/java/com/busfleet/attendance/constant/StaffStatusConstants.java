package com.busfleet.attendance.constant;

import java.util.Arrays;
import java.util.List;

public class StaffStatusConstants {

    public static final String ACTIVE = "ACTIVE";

    public static final String RESIGNED = "RESIGNED";

    public static final String TRANSFERRED = "TRANSFERRED";

    public static final List<String> ALL_STATUS = Arrays.asList(ACTIVE, RESIGNED, TRANSFERRED);

    public static final List<String> ATTENDABLE_STATUS = Arrays.asList(ACTIVE, TRANSFERRED);

    public static boolean isValidStatus(String status) {
        return status != null && ALL_STATUS.contains(status);
    }

    public static boolean isAttendable(String status) {
        return status != null && ATTENDABLE_STATUS.contains(status);
    }
}

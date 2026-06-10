package com.busfleet.attendance.constant;

import java.util.Arrays;
import java.util.List;

public class RouteConstants {

    public static final List<String> ROUTE_LIST = Arrays.asList(
            "54路", "57路", "72路", "121路", "158路", "519路",
            "855路", "855路区间", "867路", "1207路", "1217路",
            "新泾1路", "新泾1路区间", "上嘉线"
    );

    public static final List<String> SHIFT_TYPES = Arrays.asList(
            "普通", "做一休一", "加车"
    );

    public static final List<String> MODULE_NAMES = Arrays.asList(
            "daily_attendance", "monthly_summary", "schedule_import",
            "staff_management", "account_management"
    );

    public static boolean isValidRoute(String route) {
        return ROUTE_LIST.contains(route);
    }

    public static boolean isValidShiftType(String shiftType) {
        return SHIFT_TYPES.contains(shiftType);
    }
}

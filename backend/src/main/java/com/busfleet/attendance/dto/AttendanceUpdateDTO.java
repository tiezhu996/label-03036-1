package com.busfleet.attendance.dto;

import lombok.Data;
import java.time.LocalTime;

@Data
public class AttendanceUpdateDTO {
    private LocalTime stopTime;
    private LocalTime departureTime;
    private LocalTime arrivalTime;
    private Integer mealTime;
    private Integer maintenanceTime;
    private Integer otherTime;
}

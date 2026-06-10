package com.busfleet.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AttendanceCreateDTO {
    
    @NotNull(message = "考勤日期不能为空")
    private LocalDate attendanceDate;

    @NotBlank(message = "线路不能为空")
    private String route;

    private String vehicleNumber;

    private String routeSign;

    @NotBlank(message = "职号不能为空")
    private String staffNumber;

    private String shiftType = "普通";

    @NotNull(message = "报到时间不能为空")
    private LocalTime reportTime;

    private LocalTime stopTime;
    private LocalTime departureTime;
    private LocalTime arrivalTime;
    private Integer mealTime;
    private Integer maintenanceTime;
    private Integer otherTime;
}

package com.busfleet.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ScheduleCreateDTO {

    @NotNull(message = "排班日期不能为空")
    private LocalDate scheduleDate;

    @NotBlank(message = "线路不能为空")
    private String route;

    private String routeSign;

    @NotBlank(message = "职号不能为空")
    private String staffNumber;

    private LocalTime reportTime;
}

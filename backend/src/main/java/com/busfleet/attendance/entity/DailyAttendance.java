package com.busfleet.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.busfleet.attendance.config.LocalDateConverter;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("daily_attendance")
public class DailyAttendance {

    @TableId(type = IdType.AUTO)
    @ExcelIgnore
    private Long id;

    @ExcelProperty(value = "考勤日期", converter = LocalDateConverter.class)
    private LocalDate attendanceDate;

    @ExcelProperty("线路")
    private String route;

    @ExcelProperty("车号")
    private String vehicleNumber;

    @ExcelProperty("路牌")
    private String routeSign;

    @ExcelProperty("职号")
    private String staffNumber;

    @TableField(exist = false)
    @ExcelIgnore
    private String staffName;

    @ExcelProperty("班式")
    private String shiftType;

    @ExcelIgnore
    private LocalTime reportTime;

    @ExcelIgnore
    private LocalTime scheduledReportTime;

    @ExcelIgnore
    private LocalTime stopTime;

    @ExcelIgnore
    private LocalTime departureTime;

    @ExcelIgnore
    private LocalTime arrivalTime;

    @ExcelProperty("吃饭时间(分钟)")
    private Integer mealTime;

    @ExcelProperty("例保时间(分钟)")
    private Integer maintenanceTime;

    @ExcelProperty("其他(分钟)")
    private Integer otherTime;

    @ExcelProperty("当天工时")
    private BigDecimal dailyWorkHours;

    @ExcelIgnore
    private Boolean isLate;

    @ExcelIgnore
    private Boolean isEarlyLeave;

    @TableField(fill = FieldFill.INSERT)
    @ExcelIgnore
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ExcelIgnore
    private LocalDateTime updatedAt;
    
    // Excel导出用的字符串格式字段
    @TableField(exist = false)
    @ExcelProperty("姓名")
    private String staffNameExcel;
    
    @TableField(exist = false)
    @ExcelProperty("报到时间")
    private String reportTimeExcel;
    
    @TableField(exist = false)
    @ExcelProperty("计划报到时间")
    private String scheduledReportTimeExcel;
    
    @TableField(exist = false)
    @ExcelProperty("停驶时间")
    private String stopTimeExcel;
    
    @TableField(exist = false)
    @ExcelProperty("进场开出时间")
    private String departureTimeExcel;
    
    @TableField(exist = false)
    @ExcelProperty("进场到达时间")
    private String arrivalTimeExcel;
    
    public String getStaffNameExcel() {
        return staffName;
    }
    
    public String getReportTimeExcel() {
        return reportTime != null ? reportTime.toString() : "";
    }
    
    public String getScheduledReportTimeExcel() {
        return scheduledReportTime != null ? scheduledReportTime.toString() : "";
    }
    
    public String getStopTimeExcel() {
        return stopTime != null ? stopTime.toString() : "";
    }
    
    public String getDepartureTimeExcel() {
        return departureTime != null ? departureTime.toString() : "";
    }
    
    public String getArrivalTimeExcel() {
        return arrivalTime != null ? arrivalTime.toString() : "";
    }
}

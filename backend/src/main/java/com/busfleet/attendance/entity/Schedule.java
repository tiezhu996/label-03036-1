package com.busfleet.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import com.busfleet.attendance.config.LocalDateConverter;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@TableName("schedule")
public class Schedule {

    @TableId(type = IdType.AUTO)
    @ExcelIgnore
    private Long id;

    @ExcelProperty(value = "排班日期", converter = LocalDateConverter.class)
    private LocalDate scheduleDate;

    @ExcelProperty("线路")
    private String route;

    @ExcelProperty("路牌")
    private String routeSign;

    @ExcelProperty("职号")
    private String staffNumber;

    @TableField(exist = false)
    @ExcelIgnore
    private String staffName;

    @ExcelIgnore
    private LocalTime reportTime;

    @TableField(fill = FieldFill.INSERT)
    @ExcelIgnore
    private LocalDateTime createdAt;
    
    // Excel导出用的字符串格式时间字段
    @TableField(exist = false)
    @ExcelProperty("姓名")
    private String staffNameExcel;
    
    @TableField(exist = false)
    @ExcelProperty("报到时间")
    private String reportTimeExcel;
    
    public String getStaffNameExcel() {
        return staffName;
    }
    
    public String getReportTimeExcel() {
        return reportTime != null ? reportTime.toString() : "";
    }
}

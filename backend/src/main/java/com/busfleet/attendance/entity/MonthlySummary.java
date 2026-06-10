package com.busfleet.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("monthly_summary")
public class MonthlySummary {

    @TableId(type = IdType.AUTO)
    @ExcelIgnore
    private Long id;

    @ExcelProperty("职号")
    private String staffNumber;

    @TableField(exist = false)
    @ExcelIgnore
    private String staffName;

    @ExcelProperty("年份")
    private Integer year;

    @ExcelProperty("月份")
    private Integer month;

    @ExcelProperty("总工时")
    private BigDecimal totalWorkHours;

    @ExcelProperty("出勤天数")
    private Integer workDays;

    @ExcelProperty("迟到次数")
    private Integer lateCount;

    @ExcelProperty("早退次数")
    private Integer earlyLeaveCount;

    @ExcelProperty("旷工次数")
    private Integer absenceCount;

    @ExcelProperty("考勤符号")
    private String attendanceSymbols;

    @TableField(fill = FieldFill.INSERT)
    @ExcelIgnore
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ExcelIgnore
    private LocalDateTime updatedAt;
    
    // Excel导出用
    @TableField(exist = false)
    @ExcelProperty("姓名")
    private String staffNameExcel;
    
    public String getStaffNameExcel() {
        return staffName;
    }
}

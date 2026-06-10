package com.busfleet.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.ExcelIgnore;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("staff")
public class Staff {

    @TableId(type = IdType.AUTO)
    @ExcelIgnore
    private Long id;

    @ExcelProperty("姓名")
    private String name;

    @ExcelProperty("职号")
    private String staffNumber;

    @ExcelProperty("员工号")
    private String employeeId;

    @ExcelProperty("所属线路")
    private String assignedRoute;

    /**
     * 在职状态：在职 / 离职 / 调线
     */
    @ExcelProperty("在职状态")
    private String employmentStatus;

    @TableField(fill = FieldFill.INSERT)
    @ExcelIgnore
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ExcelIgnore
    private LocalDateTime updatedAt;
}

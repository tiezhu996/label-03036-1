package com.busfleet.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("module_permission")
public class ModulePermission {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long accountId;

    private String moduleName;

    private Boolean canView;

    private Boolean canEdit;

    private Boolean canDelete;
}

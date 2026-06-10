package com.busfleet.attendance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("route_permission")
public class RoutePermission {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long accountId;

    private String routeName;
}

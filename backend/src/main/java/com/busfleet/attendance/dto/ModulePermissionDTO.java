package com.busfleet.attendance.dto;

import lombok.Data;

@Data
public class ModulePermissionDTO {
    private String moduleName;
    private Boolean canView;
    private Boolean canEdit;
    private Boolean canDelete;
}

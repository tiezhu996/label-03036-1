package com.busfleet.attendance.vo;

import com.busfleet.attendance.dto.ModulePermissionDTO;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class AccountVO {
    private Long id;
    private String username;
    private String role;
    private Boolean isAdmin;
    private List<ModulePermissionDTO> modulePermissions;
    private List<String> routePermissions;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.busfleet.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.List;

@Data
public class AccountDTO {
    private Long id;

    @NotBlank(message = "用户名不能为空")
    private String username;

    private String password;

    private String role;

    private Boolean isAdmin;

    private List<ModulePermissionDTO> modulePermissions;

    private List<String> routePermissions;
}

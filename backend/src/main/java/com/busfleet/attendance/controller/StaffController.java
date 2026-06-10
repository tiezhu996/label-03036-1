package com.busfleet.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.common.PageResult;
import com.busfleet.attendance.common.Result;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.service.PermissionService;
import com.busfleet.attendance.service.StaffService;
import com.busfleet.attendance.util.SessionUtil;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffService staffService;
    private final PermissionService permissionService;

    @GetMapping
    public Result<PageResult<Staff>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String assignedRoute,
            @RequestParam(required = false) String employmentStatus,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        Page<Staff> result = staffService.list(page, size, keyword, routes, assignedRoute, employmentStatus);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/{id}")
    public Result<Staff> getById(@PathVariable Long id, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "view");
        
        return Result.success(staffService.getById(id));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody Staff staff, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "edit");
        
        staffService.create(staff);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody Staff staff, 
                               HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "edit");
        
        staffService.update(id, staff);
        return Result.success();
    }

    @PutMapping("/{id}/employment-status")
    public Result<Void> updateEmploymentStatus(
            @PathVariable Long id,
            @RequestParam String employmentStatus,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "edit");
        
        staffService.updateEmploymentStatus(id, employmentStatus);
        return Result.success();
    }

    @GetMapping("/employment-statuses")
    public Result<List<String>> getEmploymentStatuses() {
        return Result.success(java.util.Arrays.asList("active", "resigned", "transferred"));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "delete");
        
        staffService.delete(id);
        return Result.success();
    }

    @PostMapping("/import")
    public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                              HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "edit");
        
        return Result.success(staffService.importExcel(file));
    }

    @GetMapping("/export")
    public void exportExcel(@RequestParam(required = false) String keyword,
                            HttpServletRequest request, HttpServletResponse response) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        staffService.exportExcel(response, keyword, routes);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        staffService.downloadTemplate(response);
    }
}

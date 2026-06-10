package com.busfleet.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.common.PageResult;
import com.busfleet.attendance.common.Result;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.exception.ForbiddenException;
import com.busfleet.attendance.service.PermissionService;
import com.busfleet.attendance.service.StaffService;
import com.busfleet.attendance.util.SessionUtil;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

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
            @RequestParam(required = false) String employmentStatus,
            @RequestParam(required = false) String assignedRoute,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());

        if (StringUtils.hasText(assignedRoute) && routes != null && !routes.contains(assignedRoute)) {
            throw new ForbiddenException("无权限查看该线路的人员");
        }

        List<String> filterRoutes = StringUtils.hasText(assignedRoute)
                ? Collections.singletonList(assignedRoute)
                : routes;
        
        Page<Staff> result = staffService.list(page, size, keyword, employmentStatus, filterRoutes);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/attendable")
    public Result<List<Staff>> listAttendable(
            @RequestParam(required = false) String route,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "view");

        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ?
                null : permissionService.getRoutePermissions(currentUser.getId());

        if (StringUtils.hasText(route) && routes != null && !routes.contains(route)) {
            throw new ForbiddenException("无权限查看该线路的人员");
        }

        String filterRoute = StringUtils.hasText(route) ? route : null;
        List<Staff> result = staffService.listAttendable(filterRoute);

        if (routes != null && !routes.isEmpty()) {
            result = result.stream()
                    .filter(s -> s.getAssignedRoute() == null || routes.contains(s.getAssignedRoute()))
                    .collect(Collectors.toList());
        }

        return Result.success(result);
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
                            @RequestParam(required = false) String employmentStatus,
                            @RequestParam(required = false) String assignedRoute,
                            HttpServletRequest request, HttpServletResponse response) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());

        if (StringUtils.hasText(assignedRoute) && routes != null && !routes.contains(assignedRoute)) {
            throw new ForbiddenException("无权限导出该线路的人员");
        }

        List<String> filterRoutes = StringUtils.hasText(assignedRoute)
                ? Collections.singletonList(assignedRoute)
                : routes;
        
        staffService.exportExcel(response, keyword, employmentStatus, filterRoutes);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        staffService.downloadTemplate(response);
    }
}

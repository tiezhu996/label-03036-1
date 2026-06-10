package com.busfleet.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.common.PageResult;
import com.busfleet.attendance.common.Result;
import com.busfleet.attendance.constant.RouteConstants;
import com.busfleet.attendance.dto.AttendanceCreateDTO;
import com.busfleet.attendance.dto.AttendanceUpdateDTO;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.entity.DailyAttendance;
import com.busfleet.attendance.service.DailyAttendanceService;
import com.busfleet.attendance.service.PermissionService;
import com.busfleet.attendance.util.SessionUtil;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/daily-attendance")
@RequiredArgsConstructor
public class DailyAttendanceController {

    private final DailyAttendanceService attendanceService;
    private final PermissionService permissionService;

    @GetMapping
    public Result<PageResult<DailyAttendance>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date,
            @RequestParam(required = false) String route,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        Page<DailyAttendance> result = attendanceService.list(page, size, date, route, routes, sortField, sortOrder);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/{id}")
    public Result<DailyAttendance> getById(@PathVariable Long id, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "view");
        
        return Result.success(attendanceService.getById(id));
    }

    @PostMapping
    public Result<DailyAttendance> create(@Valid @RequestBody AttendanceCreateDTO dto,
                                          HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "edit");

        // 检查线路权限
        if (!Boolean.TRUE.equals(currentUser.getIsAdmin())) {
            permissionService.checkRoutePermission(currentUser, dto.getRoute());
        }

        boolean isAdmin = Boolean.TRUE.equals(currentUser.getIsAdmin());
        DailyAttendance created = attendanceService.create(dto, isAdmin);
        return Result.success(created);
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody AttendanceUpdateDTO dto,
                               HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "edit");
        
        // 检查线路权限
        DailyAttendance attendance = attendanceService.getById(id);
        if (!Boolean.TRUE.equals(currentUser.getIsAdmin())) {
            permissionService.checkRoutePermission(currentUser, attendance.getRoute());
        }
        
        boolean isAdmin = Boolean.TRUE.equals(currentUser.getIsAdmin());
        attendanceService.update(id, dto, isAdmin);
        return Result.success();
    }

    @PostMapping("/import")
    public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                              HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "edit");
        
        // 获取用户有权限的线路列表，用于导入时验证
        List<String> allowedRoutes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        return Result.success(attendanceService.importExcel(file, allowedRoutes));
    }

    @GetMapping("/export")
    public void exportExcel(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date,
            @RequestParam(required = false) String route,
            HttpServletRequest request, HttpServletResponse response) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        attendanceService.exportExcel(response, date, route, routes);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        attendanceService.downloadTemplate(response);
    }

    @GetMapping("/routes")
    public Result<List<String>> getRoutes() {
        return Result.success(RouteConstants.ROUTE_LIST);
    }
}

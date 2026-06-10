package com.busfleet.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.common.PageResult;
import com.busfleet.attendance.common.Result;
import com.busfleet.attendance.dto.ScheduleCreateDTO;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.entity.Schedule;
import com.busfleet.attendance.service.PermissionService;
import com.busfleet.attendance.service.ScheduleService;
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
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final PermissionService permissionService;

    @GetMapping
    public Result<PageResult<Schedule>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date,
            @RequestParam(required = false) String route,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "schedule_import", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        Page<Schedule> result = scheduleService.list(page, size, date, route, routes);
        return Result.success(PageResult.of(result));
    }

    @PostMapping
    public Result<Schedule> create(@Valid @RequestBody ScheduleCreateDTO dto,
                                   HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "schedule_import", "edit");

        // 检查线路权限
        if (!Boolean.TRUE.equals(currentUser.getIsAdmin())) {
            permissionService.checkRoutePermission(currentUser, dto.getRoute());
        }

        Schedule created = scheduleService.create(dto);
        return Result.success(created);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "schedule_import", "delete");
        
        // 检查线路权限
        Schedule schedule = scheduleService.getById(id);
        if (!Boolean.TRUE.equals(currentUser.getIsAdmin())) {
            permissionService.checkRoutePermission(currentUser, schedule.getRoute());
        }
        
        scheduleService.delete(id);
        return Result.success();
    }

    @PostMapping("/import")
    public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                              HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "schedule_import", "edit");
        
        // 获取用户有权限的线路列表
        List<String> allowedRoutes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        return Result.success(scheduleService.importExcel(file, allowedRoutes));
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        scheduleService.downloadTemplate(response);
    }
}

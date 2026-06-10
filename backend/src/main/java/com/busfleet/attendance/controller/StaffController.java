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
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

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
            @RequestParam(required = false) String route,
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "view");
        
        List<String> permissionRoutes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        List<String> queryRoutes = permissionRoutes;
        if (StringUtils.hasText(route)) {
            if (permissionRoutes == null) {
                queryRoutes = List.of(route);
            } else if (permissionRoutes.contains(route)) {
                queryRoutes = List.of(route);
            }
        }
        
        Page<Staff> result = staffService.list(page, size, keyword, queryRoutes, status);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/available")
    public Result<List<Staff>> listAvailableForAttendance(HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "daily_attendance", "view");
        
        List<String> routes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        return Result.success(staffService.listAvailableForAttendance(routes));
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

    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body,
                                     HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "edit");
        
        staffService.updateStatus(id, body.get("status"));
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
                            @RequestParam(required = false) String route,
                            @RequestParam(required = false) String status,
                            HttpServletRequest request, HttpServletResponse response) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "staff_management", "view");
        
        List<String> permissionRoutes = Boolean.TRUE.equals(currentUser.getIsAdmin()) ? 
                null : permissionService.getRoutePermissions(currentUser.getId());
        
        List<String> queryRoutes = permissionRoutes;
        if (StringUtils.hasText(route)) {
            if (permissionRoutes == null) {
                queryRoutes = List.of(route);
            } else if (permissionRoutes.contains(route)) {
                queryRoutes = List.of(route);
            }
        }
        
        staffService.exportExcel(response, keyword, queryRoutes, status);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        staffService.downloadTemplate(response);
    }
}

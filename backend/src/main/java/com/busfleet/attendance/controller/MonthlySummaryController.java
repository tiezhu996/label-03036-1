package com.busfleet.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.common.PageResult;
import com.busfleet.attendance.common.Result;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.entity.MonthlySummary;
import com.busfleet.attendance.service.MonthlySummaryService;
import com.busfleet.attendance.service.PermissionService;
import com.busfleet.attendance.util.SessionUtil;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/monthly-summary")
@RequiredArgsConstructor
public class MonthlySummaryController {

    private final MonthlySummaryService summaryService;
    private final PermissionService permissionService;

    @GetMapping
    public Result<PageResult<MonthlySummary>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String staffNumber,
            @RequestParam(required = false) String assignedRoute,
            @RequestParam(required = false) String employmentStatus,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "monthly_summary", "view");

        Page<MonthlySummary> result = summaryService.list(page, size, year, month, staffNumber,
                assignedRoute, employmentStatus);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String assignedRoute,
            @RequestParam(required = false) String employmentStatus,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "monthly_summary", "view");

        return Result.success(summaryService.getStatistics(year, month, assignedRoute, employmentStatus));
    }

    @PostMapping("/import")
    public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file,
                                              HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "monthly_summary", "edit");
        
        return Result.success(summaryService.importExcel(file));
    }

    @GetMapping("/export")
    public void exportExcel(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) String assignedRoute,
            @RequestParam(required = false) String employmentStatus,
            HttpServletRequest request, HttpServletResponse response) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "monthly_summary", "view");

        summaryService.exportExcel(response, year, month, assignedRoute, employmentStatus);
    }

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) {
        summaryService.downloadTemplate(response);
    }

    @PostMapping("/aggregate")
    public Result<Void> aggregate(
            @RequestParam Integer year,
            @RequestParam Integer month,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "monthly_summary", "edit");
        
        summaryService.aggregateFromDaily(year, month);
        return Result.success();
    }
}

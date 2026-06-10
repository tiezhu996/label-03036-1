package com.busfleet.attendance.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.constant.StaffStatusConstants;
import com.busfleet.attendance.entity.DailyAttendance;
import com.busfleet.attendance.entity.MonthlySummary;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.exception.ValidationException;
import com.busfleet.attendance.mapper.DailyAttendanceMapper;
import com.busfleet.attendance.mapper.MonthlySummaryMapper;
import com.busfleet.attendance.mapper.StaffMapper;
import com.busfleet.attendance.service.MonthlySummaryService;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MonthlySummaryServiceImpl implements MonthlySummaryService {

    private final MonthlySummaryMapper summaryMapper;
    private final DailyAttendanceMapper attendanceMapper;
    private final StaffMapper staffMapper;

    // 可配置的工时阈值常量
    private static final BigDecimal STANDARD_WORK_HOURS = BigDecimal.valueOf(8); // 标准工时（小时）
    private static final BigDecimal EARLY_LEAVE_THRESHOLD = BigDecimal.valueOf(6); // 早退阈值（小时）

    @Override
    public Page<MonthlySummary> list(int page, int size, Integer year, Integer month,
                                      String staffNumber, String route, String employmentStatus,
                                      List<String> allowedRoutes) {
        Page<MonthlySummary> summaryPage = new Page<>(page, size);
        LambdaQueryWrapper<MonthlySummary> wrapper = new LambdaQueryWrapper<>();

        if (year != null) {
            wrapper.eq(MonthlySummary::getYear, year);
        }
        if (month != null) {
            wrapper.eq(MonthlySummary::getMonth, month);
        }
        if (StringUtils.hasText(staffNumber)) {
            wrapper.like(MonthlySummary::getStaffNumber, staffNumber);
        }

        // 根据线路和人员状态过滤职号
        Set<String> filteredStaffNumbers = getFilteredStaffNumbers(route, employmentStatus, allowedRoutes);
        if (filteredStaffNumbers != null && filteredStaffNumbers.isEmpty()) {
            // 没有符合条件的人员，直接返回空
            return summaryPage;
        }
        if (filteredStaffNumbers != null) {
            wrapper.in(MonthlySummary::getStaffNumber, filteredStaffNumbers);
        }

        wrapper.orderByDesc(MonthlySummary::getYear, MonthlySummary::getMonth);
        Page<MonthlySummary> result = summaryMapper.selectPage(summaryPage, wrapper);
        
        // 关联查询姓名
        fillStaffNames(result.getRecords());
        
        return result;
    }
    
    private void fillStaffNames(List<MonthlySummary> summaries) {
        if (summaries == null || summaries.isEmpty()) return;
        
        List<String> staffNumbers = summaries.stream()
                .map(MonthlySummary::getStaffNumber)
                .distinct()
                .collect(Collectors.toList());
        
        List<Staff> staffList = staffMapper.selectList(
                new LambdaQueryWrapper<Staff>()
                        .in(Staff::getStaffNumber, staffNumbers)
        );
        
        Map<String, String> staffNameMap = staffList.stream()
                .collect(Collectors.toMap(Staff::getStaffNumber, Staff::getName, (a, b) -> a));
        
        summaries.forEach(s -> s.setStaffName(staffNameMap.get(s.getStaffNumber())));
    }

    private Set<String> getFilteredStaffNumbers(String route, String employmentStatus,
                                                 List<String> allowedRoutes) {
        LambdaQueryWrapper<Staff> wrapper = new LambdaQueryWrapper<>();

        // 人员状态过滤：默认排除离职，传了就按传的来
        if (StringUtils.hasText(employmentStatus)) {
            wrapper.eq(Staff::getEmploymentStatus, employmentStatus);
        } else {
            wrapper.in(Staff::getEmploymentStatus, StaffStatusConstants.ATTENDABLE_STATUS);
        }

        // 线路过滤
        if (StringUtils.hasText(route)) {
            wrapper.eq(Staff::getAssignedRoute, route);
        }

        // 权限线路过滤
        if (allowedRoutes != null && !allowedRoutes.isEmpty()) {
            wrapper.in(Staff::getAssignedRoute, allowedRoutes);
        }

        List<Staff> staffList = staffMapper.selectList(wrapper);
        if (staffList.isEmpty()) {
            return Collections.emptySet();
        }

        return staffList.stream()
                .map(Staff::getStaffNumber)
                .collect(Collectors.toSet());
    }

    /**
     * 判断是否为休息日（周六、周日）
     */
    private boolean isRestDay(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    @Override
    public Map<String, Object> getStatistics(Integer year, Integer month, String route,
                                             String employmentStatus, List<String> allowedRoutes) {
        Map<String, Object> result = new HashMap<>();

        LambdaQueryWrapper<MonthlySummary> wrapper = new LambdaQueryWrapper<>();
        if (year != null) {
            wrapper.eq(MonthlySummary::getYear, year);
        }
        if (month != null) {
            wrapper.eq(MonthlySummary::getMonth, month);
        }

        // 根据线路和人员状态过滤职号
        Set<String> filteredStaffNumbers = getFilteredStaffNumbers(route, employmentStatus, allowedRoutes);
        if (filteredStaffNumbers != null && filteredStaffNumbers.isEmpty()) {
            result.put("totalStaff", 0);
            result.put("totalWorkHours", BigDecimal.ZERO);
            result.put("totalLate", 0);
            result.put("totalEarlyLeave", 0);
            result.put("totalAbsence", 0);
            result.put("workHoursRanking", new ArrayList<>());
            return result;
        }
        if (filteredStaffNumbers != null) {
            wrapper.in(MonthlySummary::getStaffNumber, filteredStaffNumbers);
        }

        List<MonthlySummary> summaries = summaryMapper.selectList(wrapper);

        // 统计数据
        int totalStaff = summaries.size();
        BigDecimal totalWorkHours = summaries.stream()
                .map(MonthlySummary::getTotalWorkHours)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int totalLate = summaries.stream()
                .mapToInt(s -> s.getLateCount() != null ? s.getLateCount() : 0)
                .sum();
        int totalEarlyLeave = summaries.stream()
                .mapToInt(s -> s.getEarlyLeaveCount() != null ? s.getEarlyLeaveCount() : 0)
                .sum();
        int totalAbsence = summaries.stream()
                .mapToInt(s -> s.getAbsenceCount() != null ? s.getAbsenceCount() : 0)
                .sum();

        result.put("totalStaff", totalStaff);
        result.put("totalWorkHours", totalWorkHours);
        result.put("totalLate", totalLate);
        result.put("totalEarlyLeave", totalEarlyLeave);
        result.put("totalAbsence", totalAbsence);

        // 图表数据 - 按人员工时排名
        List<Map<String, Object>> workHoursRanking = summaries.stream()
                .sorted((a, b) -> {
                    BigDecimal hoursA = a.getTotalWorkHours() != null ? a.getTotalWorkHours() : BigDecimal.ZERO;
                    BigDecimal hoursB = b.getTotalWorkHours() != null ? b.getTotalWorkHours() : BigDecimal.ZERO;
                    return hoursB.compareTo(hoursA);
                })
                .limit(10)
                .map(s -> {
                    Map<String, Object> item = new HashMap<>();
                    item.put("staffNumber", s.getStaffNumber());
                    item.put("totalWorkHours", s.getTotalWorkHours());
                    return item;
                })
                .collect(Collectors.toList());
        result.put("workHoursRanking", workHoursRanking);

        return result;
    }

    @Override
    public ImportResultVO importExcel(MultipartFile file) {
        ImportResultVO result = new ImportResultVO();
        try {
            List<MonthlySummary> summaryList = new ArrayList<>();
            EasyExcel.read(file.getInputStream(), MonthlySummary.class, new ReadListener<MonthlySummary>() {
                private int rowNumber = 1;

                @Override
                public void invoke(MonthlySummary summary, AnalysisContext context) {
                    rowNumber++;
                    try {
                        if (!StringUtils.hasText(summary.getStaffNumber())) {
                            result.addError(rowNumber, "职号", "职号不能为空");
                            return;
                        }
                        if (summary.getYear() == null) {
                            result.addError(rowNumber, "年份", "年份不能为空");
                            return;
                        }
                        if (summary.getMonth() == null) {
                            result.addError(rowNumber, "月份", "月份不能为空");
                            return;
                        }
                        summaryList.add(summary);
                    } catch (Exception e) {
                        result.addError(rowNumber, "数据", e.getMessage());
                    }
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();

            for (MonthlySummary summary : summaryList) {
                try {
                    MonthlySummary existing = summaryMapper.selectOne(
                            new LambdaQueryWrapper<MonthlySummary>()
                                    .eq(MonthlySummary::getStaffNumber, summary.getStaffNumber())
                                    .eq(MonthlySummary::getYear, summary.getYear())
                                    .eq(MonthlySummary::getMonth, summary.getMonth())
                    );
                    if (existing != null) {
                        summary.setId(existing.getId());
                        summaryMapper.updateById(summary);
                        result.incrementUpdate();
                    } else {
                        summaryMapper.insert(summary);
                        result.incrementInsert();
                    }
                } catch (Exception e) {
                    result.addError(0, "保存", e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new ValidationException("文件读取失败: " + e.getMessage());
        }
        log.info("导入月度汇总完成: 新增{}条, 更新{}条, 失败{}条", result.getInsertCount(), result.getUpdateCount(), result.getFailCount());
        return result;
    }

    @Override
    public void exportExcel(HttpServletResponse response, Integer year, Integer month,
                            String route, String employmentStatus, List<String> allowedRoutes) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("月度考勤汇总", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            LambdaQueryWrapper<MonthlySummary> wrapper = new LambdaQueryWrapper<>();
            if (year != null) {
                wrapper.eq(MonthlySummary::getYear, year);
            }
            if (month != null) {
                wrapper.eq(MonthlySummary::getMonth, month);
            }

            // 根据线路和人员状态过滤职号
            Set<String> filteredStaffNumbers = getFilteredStaffNumbers(route, employmentStatus, allowedRoutes);
            if (filteredStaffNumbers != null && filteredStaffNumbers.isEmpty()) {
                EasyExcel.write(response.getOutputStream(), MonthlySummary.class)
                        .sheet("月度考勤汇总")
                        .doWrite(new ArrayList<>());
                return;
            }
            if (filteredStaffNumbers != null) {
                wrapper.in(MonthlySummary::getStaffNumber, filteredStaffNumbers);
            }

            List<MonthlySummary> list = summaryMapper.selectList(wrapper);
            log.info("导出月度汇总: year={}, month={}, 数据条数={}", year, month, list.size());
            
            // 关联查询姓名
            fillStaffNames(list);

            EasyExcel.write(response.getOutputStream(), MonthlySummary.class)
                    .sheet("月度考勤汇总")
                    .doWrite(list);
        } catch (IOException e) {
            log.error("导出失败", e);
            throw new ValidationException("导出失败: " + e.getMessage());
        }
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("月度考勤汇总模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), MonthlySummary.class)
                    .sheet("月度考勤汇总")
                    .doWrite(new ArrayList<>());
        } catch (IOException e) {
            throw new ValidationException("下载模板失败: " + e.getMessage());
        }
    }

    @Override
    public void aggregateFromDaily(Integer year, Integer month) {
        // 获取指定月份的所有日考勤数据
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.plusMonths(1).minusDays(1);
        int daysInMonth = endDate.getDayOfMonth();

        // 获取可考勤的人员职号列表（排除离职人员）
        List<Staff> attendableStaffList = staffMapper.selectList(
                new LambdaQueryWrapper<Staff>()
                        .in(Staff::getEmploymentStatus, StaffStatusConstants.ATTENDABLE_STATUS)
        );
        Set<String> attendableStaffNumbers = attendableStaffList.stream()
                .map(Staff::getStaffNumber)
                .collect(Collectors.toSet());

        List<DailyAttendance> dailyList = attendanceMapper.selectList(
                new LambdaQueryWrapper<DailyAttendance>()
                        .between(DailyAttendance::getAttendanceDate, startDate, endDate)
        );

        // 按职号分组汇总，仅包含可考勤人员
        Map<String, List<DailyAttendance>> groupedByStaff = dailyList.stream()
                .filter(a -> attendableStaffNumbers.contains(a.getStaffNumber()))
                .collect(Collectors.groupingBy(DailyAttendance::getStaffNumber));

        for (Map.Entry<String, List<DailyAttendance>> entry : groupedByStaff.entrySet()) {
            String staffNumber = entry.getKey();
            List<DailyAttendance> records = entry.getValue();

            // 计算总工时
            BigDecimal totalWorkHours = records.stream()
                    .map(DailyAttendance::getDailyWorkHours)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // 计算迟到、早退、旷工次数
            int lateCount = 0;
            int earlyLeaveCount = 0;
            int absenceCount = 0;
            int workDays = 0;
            
            // 按日期分组，用于生成考勤符号
            Map<LocalDate, List<DailyAttendance>> byDate = records.stream()
                    .collect(Collectors.groupingBy(DailyAttendance::getAttendanceDate));
            
            // 生成考勤符号（JSON格式，每天一个对象）
            List<Map<String, Object>> symbolsList = new ArrayList<>();
            
            for (int day = 1; day <= daysInMonth; day++) {
                LocalDate date = LocalDate.of(year, month, day);
                List<DailyAttendance> dayRecords = byDate.get(date);
                
                Map<String, Object> daySymbol = new HashMap<>();
                daySymbol.put("day", day);
                daySymbol.put("date", date.toString());
                
                if (dayRecords == null || dayRecords.isEmpty()) {
                    // 无记录，检查是否为休息日
                    if (isRestDay(date)) {
                        daySymbol.put("symbol", "休");
                        daySymbol.put("status", "rest");
                        daySymbol.put("workHours", 0);
                    } else {
                        // 工作日无记录，标记为旷工
                        daySymbol.put("symbol", "×");
                        daySymbol.put("status", "absence");
                        daySymbol.put("workHours", 0);
                        absenceCount++;
                    }
                } else {
                    DailyAttendance record = dayRecords.get(0);
                    String symbol = "√"; // 默认正常
                    String status = "normal";
                    boolean isLate = false;
                    boolean isEarly = false;
                    
                    // 检查迟到：对比实际报道时间与计划报道时间
                    if (record.getReportTime() != null && record.getScheduledReportTime() != null) {
                        long lateMinutes = java.time.temporal.ChronoUnit.MINUTES.between(
                            record.getScheduledReportTime(), record.getReportTime());
                        if (lateMinutes > 0) {
                            isLate = true;
                            lateCount++;
                            daySymbol.put("lateMinutes", lateMinutes);
                        }
                    } else if (Boolean.TRUE.equals(record.getIsLate())) {
                        isLate = true;
                        lateCount++;
                    }
                    
                    // 检查早退：工时不足标准工时阈值且有停驶时间
                    if (record.getDailyWorkHours() != null && record.getStopTime() != null) {
                        if (record.getDailyWorkHours().compareTo(EARLY_LEAVE_THRESHOLD) < 0) {
                            isEarly = true;
                            earlyLeaveCount++;
                        }
                    } else if (Boolean.TRUE.equals(record.getIsEarlyLeave())) {
                        isEarly = true;
                        earlyLeaveCount++;
                    }
                    
                    // 根据工时和状态确定符号
                    if (record.getDailyWorkHours() != null) {
                        if (record.getDailyWorkHours().compareTo(BigDecimal.ZERO) <= 0) {
                            symbol = "×";
                            status = "absence";
                            absenceCount++;
                        } else {
                            workDays++;
                            if (isLate && isEarly) {
                                symbol = "迟早";
                                status = "late_early";
                            } else if (isLate) {
                                symbol = "迟";
                                status = "late";
                            } else if (isEarly) {
                                symbol = "早";
                                status = "early";
                            } else if (record.getDailyWorkHours().compareTo(STANDARD_WORK_HOURS) >= 0) {
                                symbol = "√";
                                status = "normal";
                            } else {
                                // 工时不足标准工时，显示实际工时
                                symbol = record.getDailyWorkHours().setScale(1, BigDecimal.ROUND_HALF_UP).toString();
                                status = "partial";
                            }
                        }
                    }
                    
                    daySymbol.put("symbol", symbol);
                    daySymbol.put("status", status);
                    daySymbol.put("workHours", record.getDailyWorkHours());
                    daySymbol.put("isLate", isLate);
                    daySymbol.put("isEarlyLeave", isEarly);
                }
                
                symbolsList.add(daySymbol);
            }
            
            // 将符号列表转为JSON字符串
            String symbolsJson;
            try {
                symbolsJson = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(symbolsList);
            } catch (Exception e) {
                // 降级为简单格式
                symbolsJson = symbolsList.stream()
                    .map(m -> m.get("symbol").toString())
                    .collect(Collectors.joining(","));
            }

            MonthlySummary existing = summaryMapper.selectOne(
                    new LambdaQueryWrapper<MonthlySummary>()
                            .eq(MonthlySummary::getStaffNumber, staffNumber)
                            .eq(MonthlySummary::getYear, year)
                            .eq(MonthlySummary::getMonth, month)
            );

            if (existing != null) {
                existing.setTotalWorkHours(totalWorkHours);
                existing.setWorkDays(workDays);
                existing.setLateCount(lateCount);
                existing.setEarlyLeaveCount(earlyLeaveCount);
                existing.setAbsenceCount(absenceCount);
                existing.setAttendanceSymbols(symbolsJson);
                summaryMapper.updateById(existing);
            } else {
                MonthlySummary summary = new MonthlySummary();
                summary.setStaffNumber(staffNumber);
                summary.setYear(year);
                summary.setMonth(month);
                summary.setTotalWorkHours(totalWorkHours);
                summary.setWorkDays(workDays);
                summary.setLateCount(lateCount);
                summary.setEarlyLeaveCount(earlyLeaveCount);
                summary.setAbsenceCount(absenceCount);
                summary.setAttendanceSymbols(symbolsJson);
                summaryMapper.insert(summary);
            }
        }
        log.info("月度汇总聚合完成: {}年{}月, 共{}人", year, month, groupedByStaff.size());
    }
}

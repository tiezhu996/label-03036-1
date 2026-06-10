package com.busfleet.attendance.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.constant.RouteConstants;
import com.busfleet.attendance.dto.AttendanceCreateDTO;
import com.busfleet.attendance.dto.AttendanceUpdateDTO;
import com.busfleet.attendance.entity.DailyAttendance;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.exception.ForbiddenException;
import com.busfleet.attendance.exception.NotFoundException;
import com.busfleet.attendance.exception.ValidationException;
import com.busfleet.attendance.mapper.DailyAttendanceMapper;
import com.busfleet.attendance.mapper.StaffMapper;
import com.busfleet.attendance.service.DailyAttendanceService;
import com.busfleet.attendance.service.MergeCalculationService;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DailyAttendanceServiceImpl implements DailyAttendanceService {

    private final DailyAttendanceMapper attendanceMapper;
    private final StaffMapper staffMapper;
    private final MergeCalculationService mergeCalculationService;

    // 可配置的工时阈值常量
    private static final BigDecimal STANDARD_WORK_HOURS = BigDecimal.valueOf(8);
    private static final BigDecimal EARLY_LEAVE_RATIO = BigDecimal.valueOf(0.75);
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    @Override
    public DailyAttendance create(AttendanceCreateDTO dto, boolean isAdmin) {
        // 时间限制检查
        if (!isAdmin) {
            LocalDateTime deadline = dto.getAttendanceDate()
                    .plusDays(1)
                    .atTime(2, 0);
            if (LocalDateTime.now().isAfter(deadline)) {
                throw new ForbiddenException("已超过修改时间限制（隔天02:00），无法新增");
            }
        }

        // 验证线路
        if (!RouteConstants.isValidRoute(dto.getRoute())) {
            throw new ValidationException("无效的线路: " + dto.getRoute());
        }

        // 验证职号是否存在
        LambdaQueryWrapper<Staff> staffWrapper = new LambdaQueryWrapper<>();
        staffWrapper.eq(Staff::getStaffNumber, dto.getStaffNumber());
        Staff staff = staffMapper.selectOne(staffWrapper);
        if (staff == null) {
            throw new ValidationException("职号不存在: " + dto.getStaffNumber() + "，请先在人员信息中添加该职号");
        }

        // 验证人员状态：离职人员不能新增考勤
        if (Staff.STATUS_RESIGNED.equals(staff.getStatus())) {
            throw new ValidationException("该人员已离职，不能新增考勤: " + staff.getName() + "(" + dto.getStaffNumber() + ")");
        }

        // 创建实体
        DailyAttendance attendance = new DailyAttendance();
        attendance.setAttendanceDate(dto.getAttendanceDate());
        attendance.setRoute(dto.getRoute());
        attendance.setVehicleNumber(dto.getVehicleNumber());
        attendance.setRouteSign(dto.getRouteSign());
        attendance.setStaffNumber(dto.getStaffNumber());
        attendance.setShiftType(dto.getShiftType() != null ? dto.getShiftType() : "普通");
        attendance.setReportTime(dto.getReportTime());
        attendance.setStopTime(dto.getStopTime());
        attendance.setDepartureTime(dto.getDepartureTime());
        attendance.setArrivalTime(dto.getArrivalTime());
        attendance.setMealTime(dto.getMealTime());
        attendance.setMaintenanceTime(dto.getMaintenanceTime());
        attendance.setOtherTime(dto.getOtherTime());

        // 验证进场时间
        if (attendance.getDepartureTime() != null && attendance.getArrivalTime() != null) {
            if (!attendance.getArrivalTime().isAfter(attendance.getDepartureTime())) {
                throw new ValidationException("进场到达时间必须晚于进场开出时间");
            }
        }

        // 先计算单条工时并保存
        calculateWorkHours(attendance);
        attendanceMapper.insert(attendance);

        // 如果是特殊班式且有路牌，触发合并计算
        if (mergeCalculationService.isSpecialShift(attendance.getShiftType())
                && StringUtils.hasText(attendance.getRouteSign())) {
            List<DailyAttendance> mergedRecords = mergeCalculationService
                    .triggerMergeCalculation(attendance.getAttendanceDate(), attendance.getRouteSign());
            if (!mergedRecords.isEmpty()) {
                // 合并成功，重新获取更新后的记录
                attendance = attendanceMapper.selectById(attendance.getId());
            }
        }

        log.info("新增考勤记录成功: id={}, date={}, route={}, staffNumber={}",
                attendance.getId(), attendance.getAttendanceDate(),
                attendance.getRoute(), attendance.getStaffNumber());
        return attendance;
    }

    @Override
    public Page<DailyAttendance> list(int page, int size, LocalDate date, String route,
                                       List<String> routes, String sortField, String sortOrder) {
        Page<DailyAttendance> attendancePage = new Page<>(page, size);
        LambdaQueryWrapper<DailyAttendance> wrapper = new LambdaQueryWrapper<>();

        // 如果指定了日期则按日期过滤，否则查询所有数据
        if (date != null) {
            wrapper.eq(DailyAttendance::getAttendanceDate, date);
        }

        if (StringUtils.hasText(route)) {
            wrapper.eq(DailyAttendance::getRoute, route);
        }

        if (routes != null && !routes.isEmpty()) {
            wrapper.in(DailyAttendance::getRoute, routes);
        }


        if (StringUtils.hasText(sortField) && StringUtils.hasText(sortOrder)) {
            boolean isAsc = "asc".equalsIgnoreCase(sortOrder);
            switch (sortField) {
                case "route" -> wrapper.orderBy(true, isAsc, DailyAttendance::getRoute);
                case "staffNumber" -> wrapper.orderBy(true, isAsc, DailyAttendance::getStaffNumber);
                case "reportTime" -> wrapper.orderBy(true, isAsc, DailyAttendance::getReportTime);
                case "dailyWorkHours" -> wrapper.orderBy(true, isAsc, DailyAttendance::getDailyWorkHours);
                default -> wrapper.orderByDesc(DailyAttendance::getCreatedAt);
            }
        } else {
            wrapper.orderByDesc(DailyAttendance::getCreatedAt);
        }

        Page<DailyAttendance> result = attendanceMapper.selectPage(attendancePage, wrapper);
        fillStaffNames(result.getRecords());
        return result;
    }

    private void fillStaffNames(List<DailyAttendance> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        
        List<String> staffNumbers = records.stream()
                .map(DailyAttendance::getStaffNumber)
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList());
        
        if (staffNumbers.isEmpty()) {
            return;
        }
        
        LambdaQueryWrapper<Staff> staffWrapper = new LambdaQueryWrapper<>();
        staffWrapper.in(Staff::getStaffNumber, staffNumbers);
        List<Staff> staffList = staffMapper.selectList(staffWrapper);
        
        Map<String, String> staffNameMap = staffList.stream()
                .collect(Collectors.toMap(Staff::getStaffNumber, Staff::getName, (a, b) -> a));
        
        for (DailyAttendance record : records) {
            if (StringUtils.hasText(record.getStaffNumber())) {
                record.setStaffName(staffNameMap.get(record.getStaffNumber()));
            }
        }
    }

    @Override
    public DailyAttendance getById(Long id) {
        DailyAttendance attendance = attendanceMapper.selectById(id);
        if (attendance == null) {
            throw new NotFoundException("考勤记录不存在");
        }
        return attendance;
    }


    @Override
    public void update(Long id, AttendanceUpdateDTO dto, boolean isAdmin) {
        DailyAttendance attendance = attendanceMapper.selectById(id);
        if (attendance == null) {
            throw new NotFoundException("考勤记录不存在");
        }

        if (!isAdmin) {
            LocalDateTime deadline = attendance.getAttendanceDate()
                    .plusDays(1)
                    .atTime(2, 0);
            if (LocalDateTime.now().isAfter(deadline)) {
                throw new ForbiddenException("已超过修改时间限制（隔天02:00），无法修改");
            }
        }

        if (dto.getStopTime() != null) {
            attendance.setStopTime(dto.getStopTime());
        }
        if (dto.getDepartureTime() != null) {
            attendance.setDepartureTime(dto.getDepartureTime());
        }
        if (dto.getArrivalTime() != null) {
            attendance.setArrivalTime(dto.getArrivalTime());
        }
        if (dto.getMealTime() != null) {
            attendance.setMealTime(dto.getMealTime());
        }
        if (dto.getMaintenanceTime() != null) {
            attendance.setMaintenanceTime(dto.getMaintenanceTime());
        }
        if (dto.getOtherTime() != null) {
            attendance.setOtherTime(dto.getOtherTime());
        }

        validateDepartureArrivalTimes(attendance);
        
        // 关键修复：根据班式类型选择计算方式
        if (mergeCalculationService.isSpecialShift(attendance.getShiftType())
                && StringUtils.hasText(attendance.getRouteSign())) {
            // 特殊班式：先更新当前记录，再触发合并计算
            attendanceMapper.updateById(attendance);
            
            List<DailyAttendance> mergedRecords = mergeCalculationService
                    .triggerMergeCalculation(attendance.getAttendanceDate(), attendance.getRouteSign());

            if (mergedRecords.isEmpty()) {
                // 降级为单条计算
                log.warn("合并计算失败，降级为单条计算，id={}", id);
                calculateWorkHours(attendance);
                attendanceMapper.updateById(attendance);
            }
            // 如果合并成功，triggerMergeCalculation已经更新了数据库
        } else {
            // 普通班式：单条计算
            calculateWorkHours(attendance);
            attendanceMapper.updateById(attendance);
        }
        
        checkLateAndEarlyLeave(attendance);
        log.info("更新考勤记录成功: id={}", id);
    }

    private void validateDepartureArrivalTimes(DailyAttendance attendance) {
        if (attendance.getDepartureTime() != null && attendance.getArrivalTime() != null) {
            if (!attendance.getArrivalTime().isAfter(attendance.getDepartureTime())) {
                throw new ValidationException("进场到达时间必须晚于进场开出时间");
            }
        }
        if ((attendance.getDepartureTime() != null && attendance.getArrivalTime() == null) ||
            (attendance.getDepartureTime() == null && attendance.getArrivalTime() != null)) {
            log.warn("考勤记录id={}的进场开出时间和进场到达时间不完整，工时计算可能不准确", attendance.getId());
        }
    }

    private void validateTimeFields(DailyAttendance attendance, int rowNumber, ImportResultVO result) {
        if (attendance.getReportTime() != null && attendance.getStopTime() != null) {
            if (!attendance.getStopTime().isAfter(attendance.getReportTime())) {
                result.addError(rowNumber, "时间", "停驶时间必须晚于报到时间");
            }
        }
        
        if (attendance.getDepartureTime() != null && attendance.getArrivalTime() != null) {
            if (!attendance.getArrivalTime().isAfter(attendance.getDepartureTime())) {
                result.addError(rowNumber, "时间", "进场到达时间必须晚于进场开出时间");
            }
        }
        
        if (attendance.getMealTime() != null && attendance.getMealTime() < 0) {
            result.addError(rowNumber, "吃饭时间", "吃饭时间不能为负数");
        }
        if (attendance.getMaintenanceTime() != null && attendance.getMaintenanceTime() < 0) {
            result.addError(rowNumber, "例保时间", "例保时间不能为负数");
        }
        if (attendance.getOtherTime() != null && attendance.getOtherTime() < 0) {
            result.addError(rowNumber, "其他时间", "其他时间不能为负数");
        }
    }

    private void checkLateAndEarlyLeave(DailyAttendance attendance) {
        if (attendance.getReportTime() != null && attendance.getScheduledReportTime() != null) {
            long lateMinutes = ChronoUnit.MINUTES.between(
                attendance.getScheduledReportTime(), attendance.getReportTime());
            attendance.setIsLate(lateMinutes > 0);
        }
        
        if (attendance.getDailyWorkHours() != null) {
            BigDecimal threshold = STANDARD_WORK_HOURS.multiply(EARLY_LEAVE_RATIO);
            attendance.setIsEarlyLeave(attendance.getDailyWorkHours().compareTo(threshold) < 0);
        }
    }


    @Override
    public ImportResultVO importExcel(MultipartFile file) {
        return importExcel(file, null);
    }

    @Override
    public ImportResultVO importExcel(MultipartFile file, List<String> allowedRoutes) {
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ValidationException("文件大小不能超过10MB");
        }
        
        ImportResultVO result = new ImportResultVO();
        try {
            List<DailyAttendance> attendanceList = new ArrayList<>();
            EasyExcel.read(file.getInputStream(), DailyAttendance.class, new ReadListener<DailyAttendance>() {
                private int rowNumber = 1;

                @Override
                public void invoke(DailyAttendance attendance, AnalysisContext context) {
                    rowNumber++;
                    try {
                        if (attendance.getAttendanceDate() == null) {
                            result.addError(rowNumber, "考勤日期", "考勤日期不能为空");
                            return;
                        }
                        if (!StringUtils.hasText(attendance.getRoute())) {
                            result.addError(rowNumber, "线路", "线路不能为空");
                            return;
                        }
                        if (!RouteConstants.isValidRoute(attendance.getRoute())) {
                            result.addError(rowNumber, "线路", "无效的线路: " + attendance.getRoute());
                            return;
                        }
                        if (allowedRoutes != null && !allowedRoutes.contains(attendance.getRoute())) {
                            result.addError(rowNumber, "线路", "无权限操作该线路: " + attendance.getRoute());
                            return;
                        }
                        if (!StringUtils.hasText(attendance.getStaffNumber())) {
                            result.addError(rowNumber, "职号", "职号不能为空");
                            return;
                        }
                        validateTimeFields(attendance, rowNumber, result);
                        attendanceList.add(attendance);
                    } catch (Exception e) {
                        result.addError(rowNumber, "数据", e.getMessage());
                    }
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();

            // 预加载所有涉及到的人员信息，用于校验状态
            List<String> importStaffNumbers = attendanceList.stream()
                    .map(DailyAttendance::getStaffNumber)
                    .distinct()
                    .collect(Collectors.toList());
            Map<String, Staff> staffMap = new java.util.HashMap<>();
            if (!importStaffNumbers.isEmpty()) {
                List<Staff> staffList = staffMapper.selectList(
                        new LambdaQueryWrapper<Staff>().in(Staff::getStaffNumber, importStaffNumbers));
                staffMap = staffList.stream()
                        .collect(Collectors.toMap(Staff::getStaffNumber, s -> s, (a, b) -> a));
            }

            for (DailyAttendance attendance : attendanceList) {
                try {
                    // 校验人员是否存在
                    Staff staff = staffMap.get(attendance.getStaffNumber());
                    if (staff == null) {
                        result.addError(0, "职号", "职号不存在: " + attendance.getStaffNumber());
                        continue;
                    }
                    // 校验人员状态：离职人员禁止导入
                    if (Staff.STATUS_RESIGNED.equals(staff.getStatus())) {
                        result.addError(0, "职号", "该人员已离职，不能导入考勤: " + staff.getName() + "(" + attendance.getStaffNumber() + ")");
                        continue;
                    }

                    if (attendance.getShiftType() == null) {
                        attendance.setShiftType("普通");
                    }
                    calculateWorkHours(attendance);
                    
                    LambdaQueryWrapper<DailyAttendance> wrapper = new LambdaQueryWrapper<>();
                    wrapper.eq(DailyAttendance::getAttendanceDate, attendance.getAttendanceDate())
                           .eq(DailyAttendance::getRoute, attendance.getRoute())
                           .eq(DailyAttendance::getStaffNumber, attendance.getStaffNumber());
                    if (StringUtils.hasText(attendance.getRouteSign())) {
                        wrapper.eq(DailyAttendance::getRouteSign, attendance.getRouteSign());
                    }
                    
                    DailyAttendance existing = attendanceMapper.selectOne(wrapper);
                    if (existing != null) {
                        attendance.setId(existing.getId());
                        attendanceMapper.updateById(attendance);
                        result.incrementUpdate();
                    } else {
                        attendanceMapper.insert(attendance);
                        result.incrementInsert();
                    }
                } catch (Exception e) {
                    result.addError(0, "保存", e.getMessage());
                }
            }

            processSpecialShiftWorkHours(attendanceList);

        } catch (IOException e) {
            throw new ValidationException("文件读取失败: " + e.getMessage());
        }
        log.info("导入考勤完成: 成功{}条, 失败{}条", result.getSuccessCount(), result.getFailCount());
        return result;
    }


    @Override
    public void exportExcel(HttpServletResponse response, LocalDate date, String route, List<String> routes) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("今日考勤", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            LambdaQueryWrapper<DailyAttendance> wrapper = new LambdaQueryWrapper<>();
            if (date != null) {
                wrapper.eq(DailyAttendance::getAttendanceDate, date);
            }
            if (StringUtils.hasText(route)) {
                wrapper.eq(DailyAttendance::getRoute, route);
            }
            if (routes != null && !routes.isEmpty()) {
                wrapper.in(DailyAttendance::getRoute, routes);
            }
            List<DailyAttendance> list = attendanceMapper.selectList(wrapper);
            log.info("导出今日考勤: date={}, route={}, 数据条数={}", date, route, list.size());
            
            fillStaffNames(list);

            EasyExcel.write(response.getOutputStream(), DailyAttendance.class)
                    .sheet("今日考勤")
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
            String fileName = URLEncoder.encode("今日考勤模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), DailyAttendance.class)
                    .sheet("今日考勤")
                    .doWrite(new ArrayList<>());
        } catch (IOException e) {
            throw new ValidationException("下载模板失败: " + e.getMessage());
        }
    }

    private void calculateWorkHours(DailyAttendance attendance) {
        if (attendance.getReportTime() == null || attendance.getStopTime() == null) {
            return;
        }

        long minutes = 0;

        if (attendance.getStopTime().isAfter(attendance.getReportTime())) {
            minutes += ChronoUnit.MINUTES.between(attendance.getReportTime(), attendance.getStopTime());
        } else {
            minutes = 0;
        }

        if (attendance.getArrivalTime() != null && attendance.getDepartureTime() != null) {
            if (attendance.getArrivalTime().isAfter(attendance.getDepartureTime())) {
                minutes += ChronoUnit.MINUTES.between(attendance.getDepartureTime(), attendance.getArrivalTime());
            }
        }

        if (attendance.getMealTime() != null) {
            minutes -= attendance.getMealTime();
        }

        if (attendance.getMaintenanceTime() != null) {
            minutes += attendance.getMaintenanceTime();
        }

        if (attendance.getOtherTime() != null) {
            minutes += attendance.getOtherTime();
        }

        if (minutes < 0) {
            minutes = 0;
        }

        BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, BigDecimal.ROUND_HALF_UP);
        attendance.setDailyWorkHours(hours);
    }


    private void processSpecialShiftWorkHours(List<DailyAttendance> attendanceList) {
        Map<String, List<DailyAttendance>> groupedByRouteSign = attendanceList.stream()
                .filter(a -> ("做一休一".equals(a.getShiftType()) || "加车".equals(a.getShiftType()) 
                        || "加车同路牌".equals(a.getShiftType()))
                        && StringUtils.hasText(a.getRouteSign()))
                .collect(Collectors.groupingBy(a -> a.getAttendanceDate() + "_" + a.getRouteSign()));

        for (List<DailyAttendance> group : groupedByRouteSign.values()) {
            if (group.size() == 2) {
                group.sort((a, b) -> {
                    if (a.getReportTime() == null) return 1;
                    if (b.getReportTime() == null) return -1;
                    return a.getReportTime().compareTo(b.getReportTime());
                });
                
                DailyAttendance first = group.get(0);
                DailyAttendance second = group.get(1);

                // 按规范计算合并工时：
                // 当天工时 = 第一行(停驶时间-报道时间+进场到达时间-进场开出时间-吃饭时间+例保时间+其他)
                //          + 第二行(停驶时间-报道时间+进场到达时间-进场开出时间-吃饭时间+例保时间+其他)
                long totalMinutes = 0;
                totalMinutes += calculateFirstRowMinutes(first);
                totalMinutes += calculateSecondRowMinutes(second);

                BigDecimal totalHours = BigDecimal.valueOf(totalMinutes)
                        .divide(BigDecimal.valueOf(60), 2, BigDecimal.ROUND_HALF_UP);

                first.setDailyWorkHours(totalHours);
                second.setDailyWorkHours(totalHours);
                attendanceMapper.updateById(first);
                attendanceMapper.updateById(second);
            }
        }
    }

    /**
     * 计算第一行考勤的工时分钟数
     * 公式：停驶时间-报道时间+进场到达时间-进场开出时间-吃饭时间+例保时间+其他
     */
    private long calculateFirstRowMinutes(DailyAttendance attendance) {
        long minutes = 0;
        
        if (attendance.getReportTime() != null && attendance.getStopTime() != null) {
            if (attendance.getStopTime().isAfter(attendance.getReportTime())) {
                minutes += ChronoUnit.MINUTES.between(attendance.getReportTime(), attendance.getStopTime());
            }
        }
        
        if (attendance.getArrivalTime() != null && attendance.getDepartureTime() != null) {
            if (attendance.getArrivalTime().isAfter(attendance.getDepartureTime())) {
                minutes += ChronoUnit.MINUTES.between(attendance.getDepartureTime(), attendance.getArrivalTime());
            }
        }
        
        if (attendance.getMealTime() != null) {
            minutes -= attendance.getMealTime();
        }
        
        if (attendance.getMaintenanceTime() != null) {
            minutes += attendance.getMaintenanceTime();
        }
        
        if (attendance.getOtherTime() != null) {
            minutes += attendance.getOtherTime();
        }
        
        return Math.max(0, minutes);
    }

    /**
     * 计算第二行考勤的工时分钟数（特殊班式：做一休一、加车同路牌）
     * 公式：停驶时间-报道时间+进场到达时间-进场开出时间-吃饭时间+例保时间+其他
     * 注：第二行与第一行采用相同的计算方式
     */
    private long calculateSecondRowMinutes(DailyAttendance attendance) {
        long minutes = 0;
        
        // 停驶时间 - 报道时间
        if (attendance.getReportTime() != null && attendance.getStopTime() != null) {
            if (attendance.getStopTime().isAfter(attendance.getReportTime())) {
                minutes += ChronoUnit.MINUTES.between(attendance.getReportTime(), attendance.getStopTime());
            }
        }
        
        // + 进场到达时间 - 进场开出时间
        if (attendance.getArrivalTime() != null && attendance.getDepartureTime() != null) {
            if (attendance.getArrivalTime().isAfter(attendance.getDepartureTime())) {
                minutes += ChronoUnit.MINUTES.between(attendance.getDepartureTime(), attendance.getArrivalTime());
            }
        }
        
        // - 吃饭时间
        if (attendance.getMealTime() != null) {
            minutes -= attendance.getMealTime();
        }
        
        // + 例保时间
        if (attendance.getMaintenanceTime() != null) {
            minutes += attendance.getMaintenanceTime();
        }
        
        // + 其他
        if (attendance.getOtherTime() != null) {
            minutes += attendance.getOtherTime();
        }
        
        return Math.max(0, minutes);
    }
}

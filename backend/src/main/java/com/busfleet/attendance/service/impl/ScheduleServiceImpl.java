package com.busfleet.attendance.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.constant.RouteConstants;
import com.busfleet.attendance.dto.ScheduleCreateDTO;
import com.busfleet.attendance.entity.DailyAttendance;
import com.busfleet.attendance.entity.Schedule;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.exception.NotFoundException;
import com.busfleet.attendance.exception.ValidationException;
import com.busfleet.attendance.mapper.DailyAttendanceMapper;
import com.busfleet.attendance.mapper.ScheduleMapper;
import com.busfleet.attendance.mapper.StaffMapper;
import com.busfleet.attendance.service.ScheduleService;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl implements ScheduleService {

    private final ScheduleMapper scheduleMapper;
    private final DailyAttendanceMapper attendanceMapper;
    private final StaffMapper staffMapper;
    
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 最大文件大小10MB

    @Override
    public Schedule create(ScheduleCreateDTO dto) {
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

        // 创建实体
        Schedule schedule = new Schedule();
        schedule.setScheduleDate(dto.getScheduleDate());
        schedule.setRoute(dto.getRoute());
        schedule.setRouteSign(dto.getRouteSign());
        schedule.setStaffNumber(dto.getStaffNumber());
        schedule.setReportTime(dto.getReportTime());

        // 检查排班冲突
        if (checkScheduleConflict(schedule)) {
            throw new ValidationException(String.format("职号%s在%s已有排班记录",
                    schedule.getStaffNumber(), schedule.getScheduleDate()));
        }

        // 保存排班记录
        scheduleMapper.insert(schedule);

        // 自动创建对应的今日考勤记录
        createDailyAttendanceFromSchedule(schedule);

        log.info("新增排班记录成功: id={}, date={}, route={}, staffNumber={}",
                schedule.getId(), schedule.getScheduleDate(),
                schedule.getRoute(), schedule.getStaffNumber());
        return schedule;
    }

    @Override
    public Page<Schedule> list(int page, int size, LocalDate date, String route, List<String> routes) {
        Page<Schedule> schedulePage = new Page<>(page, size);
        LambdaQueryWrapper<Schedule> wrapper = new LambdaQueryWrapper<>();

        // 如果指定了日期则按日期过滤，否则查询所有数据
        if (date != null) {
            wrapper.eq(Schedule::getScheduleDate, date);
        }

        if (StringUtils.hasText(route)) {
            wrapper.eq(Schedule::getRoute, route);
        }

        if (routes != null && !routes.isEmpty()) {
            wrapper.in(Schedule::getRoute, routes);
        }

        wrapper.orderByAsc(Schedule::getReportTime);
        Page<Schedule> result = scheduleMapper.selectPage(schedulePage, wrapper);
        
        // 关联查询姓名
        fillStaffNames(result.getRecords());
        
        return result;
    }
    
    private void fillStaffNames(List<Schedule> schedules) {
        if (schedules == null || schedules.isEmpty()) return;
        
        List<String> staffNumbers = schedules.stream()
                .map(Schedule::getStaffNumber)
                .distinct()
                .collect(Collectors.toList());
        
        List<Staff> staffList = staffMapper.selectList(
                new LambdaQueryWrapper<Staff>()
                        .in(Staff::getStaffNumber, staffNumbers)
        );
        
        Map<String, String> staffNameMap = staffList.stream()
                .collect(Collectors.toMap(Staff::getStaffNumber, Staff::getName, (a, b) -> a));
        
        schedules.forEach(s -> s.setStaffName(staffNameMap.get(s.getStaffNumber())));
    }

    @Override
    public Schedule getById(Long id) {
        Schedule schedule = scheduleMapper.selectById(id);
        if (schedule == null) {
            throw new NotFoundException("排班记录不存在");
        }
        return schedule;
    }

    @Override
    public void delete(Long id) {
        Schedule schedule = scheduleMapper.selectById(id);
        if (schedule == null) {
            throw new NotFoundException("排班记录不存在");
        }
        scheduleMapper.deleteById(id);
        log.info("删除排班记录成功: id={}", id);
    }

    @Override
    public ImportResultVO importExcel(MultipartFile file) {
        return importExcel(file, null);
    }

    @Override
    public ImportResultVO importExcel(MultipartFile file, List<String> allowedRoutes) {
        // 验证文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ValidationException("文件大小不能超过10MB");
        }
        
        ImportResultVO result = new ImportResultVO();
        try {
            List<Schedule> scheduleList = new ArrayList<>();
            EasyExcel.read(file.getInputStream(), Schedule.class, new ReadListener<Schedule>() {
                private int rowNumber = 1;

                @Override
                public void invoke(Schedule schedule, AnalysisContext context) {
                    rowNumber++;
                    try {
                        if (schedule.getScheduleDate() == null) {
                            result.addError(rowNumber, "排班日期", "排班日期不能为空");
                            return;
                        }
                        if (!StringUtils.hasText(schedule.getRoute())) {
                            result.addError(rowNumber, "线路", "线路不能为空");
                            return;
                        }
                        if (!RouteConstants.isValidRoute(schedule.getRoute())) {
                            result.addError(rowNumber, "线路", "无效的线路: " + schedule.getRoute());
                            return;
                        }
                        // 检查线路权限
                        if (allowedRoutes != null && !allowedRoutes.contains(schedule.getRoute())) {
                            result.addError(rowNumber, "线路", "无权限操作该线路: " + schedule.getRoute());
                            return;
                        }
                        if (!StringUtils.hasText(schedule.getStaffNumber())) {
                            result.addError(rowNumber, "职号", "职号不能为空");
                            return;
                        }
                        
                        // 检查排班冲突
                        if (checkScheduleConflict(schedule)) {
                            result.addError(rowNumber, "排班冲突", 
                                String.format("职号%s在%s已有排班记录", 
                                    schedule.getStaffNumber(), schedule.getScheduleDate()));
                            return;
                        }
                        
                        scheduleList.add(schedule);
                    } catch (Exception e) {
                        result.addError(rowNumber, "数据", e.getMessage());
                    }
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();

            for (Schedule schedule : scheduleList) {
                try {
                    scheduleMapper.insert(schedule);
                    
                    // 自动创建对应的今日考勤记录
                    createDailyAttendanceFromSchedule(schedule);
                    
                    result.incrementInsert();
                } catch (Exception e) {
                    result.addError(0, "保存", e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new ValidationException("文件读取失败: " + e.getMessage());
        }
        log.info("导入排班完成: 新增{}条, 失败{}条", result.getInsertCount(), result.getFailCount());
        return result;
    }

    /**
     * 检查排班冲突
     */
    private boolean checkScheduleConflict(Schedule schedule) {
        LambdaQueryWrapper<Schedule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Schedule::getScheduleDate, schedule.getScheduleDate())
               .eq(Schedule::getStaffNumber, schedule.getStaffNumber())
               .eq(Schedule::getRoute, schedule.getRoute());
        
        if (StringUtils.hasText(schedule.getRouteSign())) {
            wrapper.eq(Schedule::getRouteSign, schedule.getRouteSign());
        }
        
        return scheduleMapper.selectCount(wrapper) > 0;
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("隔天班头模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), Schedule.class)
                    .sheet("隔天班头")
                    .doWrite(new ArrayList<>());
        } catch (IOException e) {
            throw new ValidationException("下载模板失败: " + e.getMessage());
        }
    }

    /**
     * 根据排班数据自动创建今日考勤记录
     */
    private void createDailyAttendanceFromSchedule(Schedule schedule) {
        // 检查是否已存在对应的考勤记录
        LambdaQueryWrapper<DailyAttendance> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DailyAttendance::getAttendanceDate, schedule.getScheduleDate())
               .eq(DailyAttendance::getRoute, schedule.getRoute())
               .eq(DailyAttendance::getStaffNumber, schedule.getStaffNumber());
        
        if (StringUtils.hasText(schedule.getRouteSign())) {
            wrapper.eq(DailyAttendance::getRouteSign, schedule.getRouteSign());
        }
        
        DailyAttendance existing = attendanceMapper.selectOne(wrapper);
        if (existing != null) {
            // 已存在则更新计划报道时间
            existing.setScheduledReportTime(schedule.getReportTime());
            attendanceMapper.updateById(existing);
            log.info("更新考勤记录计划报道时间: staffNumber={}, date={}", schedule.getStaffNumber(), schedule.getScheduleDate());
        } else {
            // 不存在则创建新记录
            DailyAttendance attendance = new DailyAttendance();
            attendance.setAttendanceDate(schedule.getScheduleDate());
            attendance.setRoute(schedule.getRoute());
            attendance.setRouteSign(schedule.getRouteSign());
            attendance.setStaffNumber(schedule.getStaffNumber());
            attendance.setScheduledReportTime(schedule.getReportTime());
            attendance.setShiftType("普通");
            attendance.setIsLate(false);
            attendance.setIsEarlyLeave(false);
            attendanceMapper.insert(attendance);
            log.info("创建考勤记录: staffNumber={}, date={}", schedule.getStaffNumber(), schedule.getScheduleDate());
        }
    }
}

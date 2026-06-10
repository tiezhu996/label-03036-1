package com.busfleet.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.busfleet.attendance.entity.DailyAttendance;
import com.busfleet.attendance.mapper.DailyAttendanceMapper;
import com.busfleet.attendance.service.MergeCalculationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * 合并计算服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MergeCalculationServiceImpl implements MergeCalculationService {

    private final DailyAttendanceMapper attendanceMapper;

    private static final Set<String> SPECIAL_SHIFT_TYPES = Set.of("做一休一", "加车", "加车同路牌");

    @Override
    public boolean isSpecialShift(String shiftType) {
        return shiftType != null && SPECIAL_SHIFT_TYPES.contains(shiftType);
    }

    @Override
    @Transactional
    public List<DailyAttendance> triggerMergeCalculation(LocalDate attendanceDate, String routeSign) {
        if (routeSign == null || routeSign.isBlank()) {
            log.warn("路牌编号为空，无法进行合并计算");
            return Collections.emptyList();
        }

        // 查询同日期同路牌的特殊班式记录
        List<DailyAttendance> records = attendanceMapper.selectList(
            new LambdaQueryWrapper<DailyAttendance>()
                .eq(DailyAttendance::getAttendanceDate, attendanceDate)
                .eq(DailyAttendance::getRouteSign, routeSign)
                .in(DailyAttendance::getShiftType, SPECIAL_SHIFT_TYPES)
        );

        if (records.size() != 2) {
            log.warn("合并计算需要恰好2条记录，当前找到{}条，日期={}，路牌={}",
                     records.size(), attendanceDate, routeSign);
            return Collections.emptyList();
        }

        // 按报到时间排序
        records.sort(Comparator.comparing(
            DailyAttendance::getReportTime,
            Comparator.nullsLast(Comparator.naturalOrder())
        ));

        // 计算合并工时
        long totalMinutes = records.stream()
            .mapToLong(this::calculateSingleRecordMinutes)
            .sum();

        BigDecimal totalHours = BigDecimal.valueOf(totalMinutes)
            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);

        // 更新两条记录的工时
        for (DailyAttendance record : records) {
            record.setDailyWorkHours(totalHours);
            attendanceMapper.updateById(record);
        }

        log.info("合并计算完成，日期={}，路牌={}，合并工时={}",
                 attendanceDate, routeSign, totalHours);
        return records;
    }

    @Override
    public long calculateSingleRecordMinutes(DailyAttendance attendance) {
        long minutes = 0;

        // 停驶时间 - 报到时间
        if (attendance.getReportTime() != null && attendance.getStopTime() != null) {
            if (attendance.getStopTime().isAfter(attendance.getReportTime())) {
                minutes += ChronoUnit.MINUTES.between(
                    attendance.getReportTime(), attendance.getStopTime());
            }
        }

        // + 进场到达时间 - 进场开出时间
        if (attendance.getDepartureTime() != null && attendance.getArrivalTime() != null) {
            if (attendance.getArrivalTime().isAfter(attendance.getDepartureTime())) {
                minutes += ChronoUnit.MINUTES.between(
                    attendance.getDepartureTime(), attendance.getArrivalTime());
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

        // + 其他时间
        if (attendance.getOtherTime() != null) {
            minutes += attendance.getOtherTime();
        }

        return Math.max(0, minutes);
    }
}

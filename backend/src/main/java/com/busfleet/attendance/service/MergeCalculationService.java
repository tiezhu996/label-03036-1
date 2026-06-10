package com.busfleet.attendance.service;

import com.busfleet.attendance.entity.DailyAttendance;
import java.time.LocalDate;
import java.util.List;

/**
 * 合并计算服务接口
 * 用于处理特殊班式（做一休一、加车、加车同路牌）的工时合并计算
 */
public interface MergeCalculationService {

    /**
     * 判断是否为特殊班式（需要合并计算）
     * @param shiftType 班式类型
     * @return true if 做一休一/加车/加车同路牌
     */
    boolean isSpecialShift(String shiftType);

    /**
     * 触发合并计算
     * @param attendanceDate 考勤日期
     * @param routeSign 路牌编号
     * @return 受影响的记录列表，如果无法合并则返回空列表
     */
    List<DailyAttendance> triggerMergeCalculation(LocalDate attendanceDate, String routeSign);

    /**
     * 计算单条记录的工时分钟数
     * @param attendance 考勤记录
     * @return 工时分钟数
     */
    long calculateSingleRecordMinutes(DailyAttendance attendance);
}

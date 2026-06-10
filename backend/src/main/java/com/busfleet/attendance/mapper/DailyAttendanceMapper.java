package com.busfleet.attendance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.busfleet.attendance.entity.DailyAttendance;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DailyAttendanceMapper extends BaseMapper<DailyAttendance> {
}

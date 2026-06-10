package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.dto.AttendanceCreateDTO;
import com.busfleet.attendance.dto.AttendanceUpdateDTO;
import com.busfleet.attendance.entity.DailyAttendance;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface DailyAttendanceService {

    DailyAttendance create(AttendanceCreateDTO dto, boolean isAdmin);

    Page<DailyAttendance> list(int page, int size, LocalDate date, String route, 
                               List<String> routes, String sortField, String sortOrder);

    DailyAttendance getById(Long id);

    void update(Long id, AttendanceUpdateDTO dto, boolean isAdmin);

    ImportResultVO importExcel(MultipartFile file);
    
    ImportResultVO importExcel(MultipartFile file, List<String> allowedRoutes);

    void exportExcel(HttpServletResponse response, LocalDate date, String route, List<String> routes);

    void downloadTemplate(HttpServletResponse response);
}

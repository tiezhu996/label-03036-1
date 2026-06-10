package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.dto.ScheduleCreateDTO;
import com.busfleet.attendance.entity.Schedule;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface ScheduleService {

    Schedule create(ScheduleCreateDTO dto);

    Page<Schedule> list(int page, int size, LocalDate date, String route, List<String> routes);

    void delete(Long id);

    ImportResultVO importExcel(MultipartFile file);
    
    ImportResultVO importExcel(MultipartFile file, List<String> allowedRoutes);

    void downloadTemplate(HttpServletResponse response);
    
    Schedule getById(Long id);
}

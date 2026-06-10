package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.entity.MonthlySummary;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface MonthlySummaryService {

    Page<MonthlySummary> list(int page, int size, Integer year, Integer month,
                              String staffNumber, String route, String employmentStatus,
                              List<String> allowedRoutes);

    Map<String, Object> getStatistics(Integer year, Integer month, String route,
                                       String employmentStatus, List<String> allowedRoutes);

    ImportResultVO importExcel(MultipartFile file);

    void exportExcel(HttpServletResponse response, Integer year, Integer month,
                     String route, String employmentStatus, List<String> allowedRoutes);

    void downloadTemplate(HttpServletResponse response);

    void aggregateFromDaily(Integer year, Integer month);
}

package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.vo.ImportResultVO;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

public interface StaffService {

    Page<Staff> list(int page, int size, String keyword, List<String> routes, String assignedRoute, String employmentStatus);

    Staff getById(Long id);

    void create(Staff staff);

    void update(Long id, Staff staff);

    void updateEmploymentStatus(Long id, String employmentStatus);

    void delete(Long id);

    ImportResultVO importExcel(MultipartFile file);

    void exportExcel(HttpServletResponse response, String keyword, List<String> routes);

    void downloadTemplate(HttpServletResponse response);
}

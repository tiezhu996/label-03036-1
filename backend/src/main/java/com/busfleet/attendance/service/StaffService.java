package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.vo.ImportResultVO;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

public interface StaffService {

    Page<Staff> list(int page, int size, String keyword, List<String> routes, String status);

    Staff getById(Long id);

    List<Staff> listAvailableForAttendance(List<String> routes);

    void create(Staff staff);

    void update(Long id, Staff staff);

    void delete(Long id);

    void updateStatus(Long id, String status);

    ImportResultVO importExcel(MultipartFile file);

    void exportExcel(HttpServletResponse response, String keyword, List<String> routes, String status);

    void downloadTemplate(HttpServletResponse response);
}

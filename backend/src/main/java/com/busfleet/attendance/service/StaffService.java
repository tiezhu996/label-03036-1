package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.vo.ImportResultVO;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

public interface StaffService {

    Page<Staff> list(int page, int size, String keyword, String employmentStatus, List<String> routes);

    Staff getById(Long id);

    void create(Staff staff);

    void update(Long id, Staff staff);

    void delete(Long id);

    List<Staff> listAttendable(String route);

    ImportResultVO importExcel(MultipartFile file);

    void exportExcel(HttpServletResponse response, String keyword, String employmentStatus, List<String> routes);

    void downloadTemplate(HttpServletResponse response);
}

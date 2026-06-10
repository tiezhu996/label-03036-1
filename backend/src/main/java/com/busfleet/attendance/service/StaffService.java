package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.vo.ImportResultVO;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

public interface StaffService {

    /**
     * 分页查询人员列表
     *
     * @param page              页码
     * @param size              每页条数
     * @param keyword           关键字（姓名/职号/员工号）
     * @param routes            可访问线路（null 表示无限制）
     * @param assignedRoute     指定所属线路过滤（null/空表示不过滤）
     * @param employmentStatus  在职状态（在职/离职/调线，null 表示不筛选）
     * @return 分页结果
     */
    Page<Staff> list(int page, int size, String keyword, List<String> routes,
                     String assignedRoute, String employmentStatus);

    Staff getById(Long id);

    void create(Staff staff);

    void update(Long id, Staff staff);

    void delete(Long id);

    ImportResultVO importExcel(MultipartFile file);

    /**
     * 导出人员信息
     *
     * @param response          响应对象
     * @param keyword           关键字
     * @param routes            可访问线路（权限范围）
     * @param assignedRoute     指定所属线路过滤
     * @param employmentStatus  在职状态
     */
    void exportExcel(HttpServletResponse response, String keyword, List<String> routes,
                     String assignedRoute, String employmentStatus);

    void downloadTemplate(HttpServletResponse response);
}

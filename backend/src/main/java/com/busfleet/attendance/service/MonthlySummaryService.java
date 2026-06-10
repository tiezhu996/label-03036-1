package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.entity.MonthlySummary;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface MonthlySummaryService {

    /**
     * 月度汇总分页查询。
     *
     * @param page             当前页码（从 1 起）
     * @param size             每页大小
     * @param year             年份（可选）
     * @param month            月份（可选）
     * @param staffNumber      职号模糊匹配（可选）
     * @param assignedRoute    所属线路过滤（可选）
     * @param employmentStatus 在职状态过滤（可选）；为空时默认排除"离职"
     * @return MyBatis-Plus 分页对象
     */
    Page<MonthlySummary> list(int page, int size, Integer year, Integer month, String staffNumber,
                              String assignedRoute, String employmentStatus);

    /**
     * 月度汇总统计指标。
     *
     * @param year             年份（可选）
     * @param month            月份（可选）
     * @param assignedRoute    所属线路过滤（可选）
     * @param employmentStatus 在职状态过滤（可选）；为空时默认排除"离职"
     */
    Map<String, Object> getStatistics(Integer year, Integer month, String assignedRoute, String employmentStatus);

    ImportResultVO importExcel(MultipartFile file);

    /**
     * 导出月度汇总。
     *
     * @param assignedRoute    所属线路过滤（可选）
     * @param employmentStatus 在职状态过滤（可选）；为空时默认排除"离职"
     */
    void exportExcel(HttpServletResponse response, Integer year, Integer month,
                     String assignedRoute, String employmentStatus);

    void downloadTemplate(HttpServletResponse response);

    void aggregateFromDaily(Integer year, Integer month);
}

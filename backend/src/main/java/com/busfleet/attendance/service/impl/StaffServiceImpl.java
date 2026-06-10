package com.busfleet.attendance.service.impl;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.read.listener.ReadListener;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.constant.RouteConstants;
import com.busfleet.attendance.entity.Staff;
import com.busfleet.attendance.exception.NotFoundException;
import com.busfleet.attendance.exception.ValidationException;
import com.busfleet.attendance.mapper.StaffMapper;
import com.busfleet.attendance.service.StaffService;
import com.busfleet.attendance.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StaffServiceImpl implements StaffService {

    private final StaffMapper staffMapper;

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 最大文件大小10MB

    /** 在职状态：在职 */
    public static final String STATUS_ACTIVE = "在职";
    /** 在职状态：离职 */
    public static final String STATUS_RESIGNED = "离职";
    /** 在职状态：调线 */
    public static final String STATUS_TRANSFERRED = "调线";

    private static final List<String> VALID_STATUSES = List.of(STATUS_ACTIVE, STATUS_RESIGNED, STATUS_TRANSFERRED);

    @Override
    public Page<Staff> list(int page, int size, String keyword, List<String> routes,
            String assignedRoute, String employmentStatus) {
        Page<Staff> staffPage = new Page<>(page, size);
        LambdaQueryWrapper<Staff> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(Staff::getName, keyword)
                    .or().like(Staff::getStaffNumber, keyword)
                    .or().like(Staff::getEmployeeId, keyword));
        }

        if (routes != null && !routes.isEmpty()) {
            wrapper.in(Staff::getAssignedRoute, routes);
        }

        if (StringUtils.hasText(assignedRoute)) {
            wrapper.eq(Staff::getAssignedRoute, assignedRoute);
        }

        if (StringUtils.hasText(employmentStatus)) {
            wrapper.eq(Staff::getEmploymentStatus, employmentStatus);
        }

        wrapper.orderByDesc(Staff::getCreatedAt);
        return staffMapper.selectPage(staffPage, wrapper);
    }

    @Override
    public Staff getById(Long id) {
        Staff staff = staffMapper.selectById(id);
        if (staff == null) {
            throw new NotFoundException("人员不存在");
        }
        return staff;
    }

    @Override
    public void create(Staff staff) {
        validateStaff(staff, null);
        if (!StringUtils.hasText(staff.getEmploymentStatus())) {
            staff.setEmploymentStatus(STATUS_ACTIVE);
        }
        staffMapper.insert(staff);
        log.info("创建人员成功: {}", staff.getName());
    }

    @Override
    public void update(Long id, Staff staff) {
        Staff existing = staffMapper.selectById(id);
        if (existing == null) {
            throw new NotFoundException("人员不存在");
        }
        validateStaff(staff, id);
        staff.setId(id);
        staffMapper.updateById(staff);
        log.info("更新人员成功: {}", staff.getName());
    }

    @Override
    public void delete(Long id) {
        Staff staff = staffMapper.selectById(id);
        if (staff == null) {
            throw new NotFoundException("人员不存在");
        }
        staffMapper.deleteById(id);
        log.info("删除人员成功: {}", staff.getName());
    }

    @Override
    public ImportResultVO importExcel(MultipartFile file) {
        // 验证文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ValidationException("文件大小不能超过10MB");
        }

        ImportResultVO result = new ImportResultVO();
        try {
            List<Staff> staffList = new ArrayList<>();
            EasyExcel.read(file.getInputStream(), Staff.class, new ReadListener<Staff>() {
                private int rowNumber = 1;

                @Override
                public void invoke(Staff staff, AnalysisContext context) {
                    rowNumber++;
                    try {
                        if (!StringUtils.hasText(staff.getName())) {
                            result.addError(rowNumber, "姓名", "姓名不能为空");
                            return;
                        }
                        if (!StringUtils.hasText(staff.getStaffNumber())) {
                            result.addError(rowNumber, "职号", "职号不能为空");
                            return;
                        }
                        if (!StringUtils.hasText(staff.getEmployeeId())) {
                            result.addError(rowNumber, "员工号", "员工号不能为空");
                            return;
                        }
                        // 验证所属线路
                        if (StringUtils.hasText(staff.getAssignedRoute())
                                && !RouteConstants.isValidRoute(staff.getAssignedRoute())) {
                            result.addError(rowNumber, "所属线路", "无效的线路: " + staff.getAssignedRoute());
                            return;
                        }
                        // 验证在职状态
                        if (StringUtils.hasText(staff.getEmploymentStatus())
                                && !VALID_STATUSES.contains(staff.getEmploymentStatus())) {
                            result.addError(rowNumber, "在职状态",
                                    "无效的在职状态: " + staff.getEmploymentStatus() + "，仅支持：在职/离职/调线");
                            return;
                        }
                        if (!StringUtils.hasText(staff.getEmploymentStatus())) {
                            staff.setEmploymentStatus(STATUS_ACTIVE);
                        }
                        staffList.add(staff);
                    } catch (Exception e) {
                        result.addError(rowNumber, "数据", e.getMessage());
                    }
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                }
            }).sheet().doRead();

            for (Staff staff : staffList) {
                try {
                    Staff existing = staffMapper.selectOne(
                            new LambdaQueryWrapper<Staff>()
                                    .eq(Staff::getStaffNumber, staff.getStaffNumber()));
                    if (existing != null) {
                        staff.setId(existing.getId());
                        staffMapper.updateById(staff);
                        result.incrementUpdate();
                    } else {
                        staffMapper.insert(staff);
                        result.incrementInsert();
                    }
                } catch (Exception e) {
                    result.addError(0, "保存", e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new ValidationException("文件读取失败: " + e.getMessage());
        }
        log.info("导入人员完成: 新增{}条, 更新{}条, 失败{}条", result.getInsertCount(), result.getUpdateCount(),
                result.getFailCount());
        return result;
    }

    @Override
    public void exportExcel(HttpServletResponse response, String keyword, List<String> routes,
            String assignedRoute, String employmentStatus) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("人员信息", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            LambdaQueryWrapper<Staff> wrapper = new LambdaQueryWrapper<>();
            if (StringUtils.hasText(keyword)) {
                wrapper.and(w -> w
                        .like(Staff::getName, keyword)
                        .or().like(Staff::getStaffNumber, keyword)
                        .or().like(Staff::getEmployeeId, keyword));
            }
            if (routes != null && !routes.isEmpty()) {
                wrapper.in(Staff::getAssignedRoute, routes);
            }
            if (StringUtils.hasText(assignedRoute)) {
                wrapper.eq(Staff::getAssignedRoute, assignedRoute);
            }
            if (StringUtils.hasText(employmentStatus)) {
                wrapper.eq(Staff::getEmploymentStatus, employmentStatus);
            }
            List<Staff> list = staffMapper.selectList(wrapper);
            log.info("导出人员信息: 数据条数={}", list.size());

            EasyExcel.write(response.getOutputStream(), Staff.class)
                    .sheet("人员信息")
                    .doWrite(list);
        } catch (IOException e) {
            log.error("导出失败", e);
            throw new ValidationException("导出失败: " + e.getMessage());
        }
    }

    @Override
    public void downloadTemplate(HttpServletResponse response) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            String fileName = URLEncoder.encode("人员信息模板", StandardCharsets.UTF_8).replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName + ".xlsx");

            EasyExcel.write(response.getOutputStream(), Staff.class)
                    .sheet("人员信息")
                    .doWrite(new ArrayList<>());
        } catch (IOException e) {
            throw new ValidationException("下载模板失败: " + e.getMessage());
        }
    }

    private void validateStaff(Staff staff, Long excludeId) {
        if (!StringUtils.hasText(staff.getName())) {
            throw new ValidationException("姓名不能为空");
        }
        if (!StringUtils.hasText(staff.getStaffNumber())) {
            throw new ValidationException("职号不能为空");
        }
        if (!StringUtils.hasText(staff.getEmployeeId())) {
            throw new ValidationException("员工号不能为空");
        }

        // 验证所属线路是否有效
        if (StringUtils.hasText(staff.getAssignedRoute())
                && !RouteConstants.isValidRoute(staff.getAssignedRoute())) {
            throw new ValidationException("无效的线路: " + staff.getAssignedRoute());
        }

        // 验证在职状态是否有效
        if (StringUtils.hasText(staff.getEmploymentStatus())
                && !VALID_STATUSES.contains(staff.getEmploymentStatus())) {
            throw new ValidationException("无效的在职状态: " + staff.getEmploymentStatus()
                    + "，仅支持：在职/离职/调线");
        }

        LambdaQueryWrapper<Staff> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Staff::getStaffNumber, staff.getStaffNumber());
        if (excludeId != null) {
            wrapper.ne(Staff::getId, excludeId);
        }
        if (staffMapper.selectCount(wrapper) > 0) {
            throw new ValidationException("职号已存在");
        }

        wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Staff::getEmployeeId, staff.getEmployeeId());
        if (excludeId != null) {
            wrapper.ne(Staff::getId, excludeId);
        }
        if (staffMapper.selectCount(wrapper) > 0) {
            throw new ValidationException("员工号已存在");
        }
    }
}

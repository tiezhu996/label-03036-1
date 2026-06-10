package com.busfleet.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.entity.ModulePermission;
import com.busfleet.attendance.entity.RoutePermission;
import com.busfleet.attendance.exception.ForbiddenException;
import com.busfleet.attendance.mapper.ModulePermissionMapper;
import com.busfleet.attendance.mapper.RoutePermissionMapper;
import com.busfleet.attendance.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private final ModulePermissionMapper modulePermissionMapper;
    private final RoutePermissionMapper routePermissionMapper;

    @Override
    public boolean hasModulePermission(Long accountId, String moduleName, String action) {
        ModulePermission permission = modulePermissionMapper.selectOne(
                new LambdaQueryWrapper<ModulePermission>()
                        .eq(ModulePermission::getAccountId, accountId)
                        .eq(ModulePermission::getModuleName, moduleName)
        );

        if (permission == null) {
            return false;
        }

        return switch (action) {
            case "view" -> Boolean.TRUE.equals(permission.getCanView());
            case "edit" -> Boolean.TRUE.equals(permission.getCanEdit());
            case "delete" -> Boolean.TRUE.equals(permission.getCanDelete());
            default -> false;
        };
    }

    @Override
    public List<String> getRoutePermissions(Long accountId) {
        List<RoutePermission> permissions = routePermissionMapper.selectList(
                new LambdaQueryWrapper<RoutePermission>()
                        .eq(RoutePermission::getAccountId, accountId)
        );
        return permissions.stream()
                .map(RoutePermission::getRouteName)
                .collect(Collectors.toList());
    }

    @Override
    public void checkModulePermission(Account account, String moduleName, String action) {
        if (Boolean.TRUE.equals(account.getIsAdmin())) {
            return;
        }

        if (!hasModulePermission(account.getId(), moduleName, action)) {
            throw new ForbiddenException("无权限访问该模块");
        }
    }

    @Override
    public void checkRoutePermission(Account account, String route) {
        if (Boolean.TRUE.equals(account.getIsAdmin())) {
            return;
        }

        if (!hasRoutePermission(account.getId(), route)) {
            throw new ForbiddenException("无权限操作该线路: " + route);
        }
    }

    @Override
    public boolean hasRoutePermission(Long accountId, String route) {
        Long count = routePermissionMapper.selectCount(
                new LambdaQueryWrapper<RoutePermission>()
                        .eq(RoutePermission::getAccountId, accountId)
                        .eq(RoutePermission::getRouteName, route)
        );
        return count > 0;
    }
}

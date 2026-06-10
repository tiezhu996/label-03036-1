package com.busfleet.attendance.service;

import com.busfleet.attendance.entity.Account;
import java.util.List;

public interface PermissionService {

    boolean hasModulePermission(Long accountId, String moduleName, String action);

    List<String> getRoutePermissions(Long accountId);

    void checkModulePermission(Account account, String moduleName, String action);
    
    void checkRoutePermission(Account account, String route);
    
    boolean hasRoutePermission(Long accountId, String route);
}

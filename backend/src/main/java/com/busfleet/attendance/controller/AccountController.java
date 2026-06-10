package com.busfleet.attendance.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.common.PageResult;
import com.busfleet.attendance.common.Result;
import com.busfleet.attendance.dto.AccountDTO;
import com.busfleet.attendance.dto.PasswordDTO;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.service.AccountService;
import com.busfleet.attendance.service.PermissionService;
import com.busfleet.attendance.util.SessionUtil;
import com.busfleet.attendance.vo.AccountVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final PermissionService permissionService;

    @GetMapping
    public Result<PageResult<AccountVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "account_management", "view");
        
        Page<AccountVO> result = accountService.list(page, size, keyword);
        return Result.success(PageResult.of(result));
    }

    @GetMapping("/{id}")
    public Result<AccountVO> getById(@PathVariable Long id, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "account_management", "view");
        
        return Result.success(accountService.getById(id));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody AccountDTO accountDTO, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "account_management", "edit");
        
        accountService.create(accountDTO);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AccountDTO accountDTO, 
                               HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "account_management", "edit");
        
        accountService.update(id, accountDTO);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "account_management", "delete");
        
        accountService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/password")
    public Result<Void> changePassword(@PathVariable Long id, @Valid @RequestBody PasswordDTO passwordDTO,
                                       HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        // 只能修改自己的密码，或者管理员可以修改任何人的密码
        if (!currentUser.getId().equals(id) && !Boolean.TRUE.equals(currentUser.getIsAdmin())) {
            permissionService.checkModulePermission(currentUser, "account_management", "edit");
        }
        
        accountService.changePassword(id, passwordDTO);
        return Result.success();
    }

    @PutMapping("/{id}/permissions")
    public Result<Void> updatePermissions(@PathVariable Long id, @RequestBody AccountDTO accountDTO,
                                          HttpServletRequest request) {
        Account currentUser = SessionUtil.getCurrentUser(request);
        permissionService.checkModulePermission(currentUser, "account_management", "edit");
        
        accountService.updatePermissions(id, accountDTO);
        return Result.success();
    }
}

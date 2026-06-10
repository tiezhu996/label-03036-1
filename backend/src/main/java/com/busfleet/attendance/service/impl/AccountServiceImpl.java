package com.busfleet.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.dto.AccountDTO;
import com.busfleet.attendance.dto.LoginDTO;
import com.busfleet.attendance.dto.ModulePermissionDTO;
import com.busfleet.attendance.dto.PasswordDTO;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.entity.ModulePermission;
import com.busfleet.attendance.entity.RoutePermission;
import com.busfleet.attendance.exception.NotFoundException;
import com.busfleet.attendance.exception.ValidationException;
import com.busfleet.attendance.mapper.AccountMapper;
import com.busfleet.attendance.mapper.ModulePermissionMapper;
import com.busfleet.attendance.mapper.RoutePermissionMapper;
import com.busfleet.attendance.service.AccountService;
import com.busfleet.attendance.util.PasswordUtil;
import com.busfleet.attendance.vo.AccountVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountMapper accountMapper;
    private final ModulePermissionMapper modulePermissionMapper;
    private final RoutePermissionMapper routePermissionMapper;
    private final PasswordUtil passwordUtil;
    
    // 登录失败次数限制
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 15;
    private final Map<String, LoginAttempt> loginAttempts = new ConcurrentHashMap<>();
    
    /**
     * 登录尝试记录
     */
    private static class LoginAttempt {
        int failCount;
        LocalDateTime lastAttempt;
        LocalDateTime lockoutUntil;
        
        LoginAttempt() {
            this.failCount = 0;
            this.lastAttempt = LocalDateTime.now();
            this.lockoutUntil = null;
        }
    }

    @Override
    public Account login(LoginDTO loginDTO) {
        String username = loginDTO.getUsername();
        
        // 检查是否被锁定
        LoginAttempt attempt = loginAttempts.get(username);
        if (attempt != null && attempt.lockoutUntil != null 
                && LocalDateTime.now().isBefore(attempt.lockoutUntil)) {
            long remainingMinutes = java.time.Duration.between(
                    LocalDateTime.now(), attempt.lockoutUntil).toMinutes() + 1;
            throw new ValidationException("账号已被锁定，请" + remainingMinutes + "分钟后重试");
        }
        
        Account account = accountMapper.selectOne(
                new LambdaQueryWrapper<Account>()
                        .eq(Account::getUsername, username)
        );
        
        if (account == null || !passwordUtil.matches(loginDTO.getPassword(), account.getPassword())) {
            // 记录登录失败
            recordLoginFailure(username);
            throw new ValidationException("用户名或密码错误");
        }
        
        // 如果密码是明文存储的，自动升级为BCrypt哈希
        if (account.getPassword() != null && !account.getPassword().startsWith("$2a$")) {
            account.setPassword(passwordUtil.encode(loginDTO.getPassword()));
            accountMapper.updateById(account);
            log.info("已将用户 {} 的密码升级为BCrypt哈希", username);
        }
        
        // 登录成功，清除失败记录
        loginAttempts.remove(username);
        log.info("用户登录成功: {}", username);
        return account;
    }
    
    /**
     * 记录登录失败
     */
    private void recordLoginFailure(String username) {
        LoginAttempt attempt = loginAttempts.computeIfAbsent(username, k -> new LoginAttempt());
        attempt.failCount++;
        attempt.lastAttempt = LocalDateTime.now();
        
        if (attempt.failCount >= MAX_LOGIN_ATTEMPTS) {
            attempt.lockoutUntil = LocalDateTime.now().plusMinutes(LOCKOUT_MINUTES);
            log.warn("用户 {} 登录失败次数过多，已锁定{}分钟", username, LOCKOUT_MINUTES);
        } else {
            log.warn("用户 {} 登录失败，剩余尝试次数: {}", username, MAX_LOGIN_ATTEMPTS - attempt.failCount);
        }
    }

    @Override
    public Page<AccountVO> list(int page, int size, String keyword) {
        Page<Account> accountPage = new Page<>(page, size);
        LambdaQueryWrapper<Account> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Account::getUsername, keyword);
        }
        wrapper.orderByDesc(Account::getCreatedAt);
        accountMapper.selectPage(accountPage, wrapper);

        Page<AccountVO> result = new Page<>(page, size, accountPage.getTotal());
        result.setRecords(accountPage.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList()));
        return result;
    }

    @Override
    public AccountVO getById(Long id) {
        Account account = accountMapper.selectById(id);
        if (account == null) {
            throw new NotFoundException("账号不存在");
        }
        return convertToVO(account);
    }

    @Override
    @Transactional
    public void create(AccountDTO accountDTO) {
        Account existing = accountMapper.selectOne(
                new LambdaQueryWrapper<Account>()
                        .eq(Account::getUsername, accountDTO.getUsername())
        );
        if (existing != null) {
            throw new ValidationException("用户名已存在");
        }

        // 验证密码强度
        if (!passwordUtil.isValidPassword(accountDTO.getPassword())) {
            throw new ValidationException(passwordUtil.getPasswordRequirement());
        }

        Account account = new Account();
        account.setUsername(accountDTO.getUsername());
        account.setPassword(passwordUtil.encode(accountDTO.getPassword()));
        account.setRole(accountDTO.getRole() != null ? accountDTO.getRole() : "user");
        account.setIsAdmin(accountDTO.getIsAdmin() != null ? accountDTO.getIsAdmin() : false);
        accountMapper.insert(account);

        savePermissions(account.getId(), accountDTO);
        log.info("创建账号成功: {}", accountDTO.getUsername());
    }

    @Override
    @Transactional
    public void update(Long id, AccountDTO accountDTO) {
        Account account = accountMapper.selectById(id);
        if (account == null) {
            throw new NotFoundException("账号不存在");
        }

        if (!account.getUsername().equals(accountDTO.getUsername())) {
            Account existing = accountMapper.selectOne(
                    new LambdaQueryWrapper<Account>()
                            .eq(Account::getUsername, accountDTO.getUsername())
            );
            if (existing != null) {
                throw new ValidationException("用户名已存在");
            }
            account.setUsername(accountDTO.getUsername());
        }

        if (StringUtils.hasText(accountDTO.getPassword())) {
            // 验证密码强度
            if (!passwordUtil.isValidPassword(accountDTO.getPassword())) {
                throw new ValidationException(passwordUtil.getPasswordRequirement());
            }
            account.setPassword(passwordUtil.encode(accountDTO.getPassword()));
        }
        account.setRole(accountDTO.getRole());
        account.setIsAdmin(accountDTO.getIsAdmin());
        accountMapper.updateById(account);

        savePermissions(id, accountDTO);
        log.info("更新账号成功: {}", accountDTO.getUsername());
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Account account = accountMapper.selectById(id);
        if (account == null) {
            throw new NotFoundException("账号不存在");
        }
        accountMapper.deleteById(id);
        log.info("删除账号成功: {}", account.getUsername());
    }

    @Override
    public void changePassword(Long id, PasswordDTO passwordDTO) {
        Account account = accountMapper.selectById(id);
        if (account == null) {
            throw new NotFoundException("账号不存在");
        }
        if (!passwordUtil.matches(passwordDTO.getOldPassword(), account.getPassword())) {
            throw new ValidationException("旧密码错误");
        }
        // 验证新密码强度
        if (!passwordUtil.isValidPassword(passwordDTO.getNewPassword())) {
            throw new ValidationException(passwordUtil.getPasswordRequirement());
        }
        account.setPassword(passwordUtil.encode(passwordDTO.getNewPassword()));
        accountMapper.updateById(account);
        log.info("修改密码成功: {}", account.getUsername());
    }

    @Override
    @Transactional
    public void updatePermissions(Long id, AccountDTO accountDTO) {
        Account account = accountMapper.selectById(id);
        if (account == null) {
            throw new NotFoundException("账号不存在");
        }
        savePermissions(id, accountDTO);
        log.info("更新权限成功: {}", account.getUsername());
    }

    private void savePermissions(Long accountId, AccountDTO accountDTO) {
        // 删除旧权限
        modulePermissionMapper.delete(
                new LambdaQueryWrapper<ModulePermission>()
                        .eq(ModulePermission::getAccountId, accountId)
        );
        routePermissionMapper.delete(
                new LambdaQueryWrapper<RoutePermission>()
                        .eq(RoutePermission::getAccountId, accountId)
        );

        // 保存模块权限（仅保存至少有一项权限为true的模块）
        if (accountDTO.getModulePermissions() != null) {
            for (ModulePermissionDTO dto : accountDTO.getModulePermissions()) {
                boolean canView = dto.getCanView() != null && dto.getCanView();
                boolean canEdit = dto.getCanEdit() != null && dto.getCanEdit();
                boolean canDelete = dto.getCanDelete() != null && dto.getCanDelete();
                if (!canView && !canEdit && !canDelete) {
                    continue;
                }
                ModulePermission mp = new ModulePermission();
                mp.setAccountId(accountId);
                mp.setModuleName(dto.getModuleName());
                mp.setCanView(canView);
                mp.setCanEdit(canEdit);
                mp.setCanDelete(canDelete);
                modulePermissionMapper.insert(mp);
            }
        }

        // 保存线路权限
        if (accountDTO.getRoutePermissions() != null) {
            for (String routeName : accountDTO.getRoutePermissions()) {
                RoutePermission rp = new RoutePermission();
                rp.setAccountId(accountId);
                rp.setRouteName(routeName);
                routePermissionMapper.insert(rp);
            }
        }
    }

    private AccountVO convertToVO(Account account) {
        AccountVO vo = new AccountVO();
        vo.setId(account.getId());
        vo.setUsername(account.getUsername());
        vo.setRole(account.getRole());
        vo.setIsAdmin(account.getIsAdmin());
        vo.setCreatedAt(account.getCreatedAt());
        vo.setUpdatedAt(account.getUpdatedAt());

        // 获取模块权限
        List<ModulePermission> modulePermissions = modulePermissionMapper.selectList(
                new LambdaQueryWrapper<ModulePermission>()
                        .eq(ModulePermission::getAccountId, account.getId())
        );
        vo.setModulePermissions(modulePermissions.stream().map(mp -> {
            ModulePermissionDTO dto = new ModulePermissionDTO();
            dto.setModuleName(mp.getModuleName());
            dto.setCanView(mp.getCanView());
            dto.setCanEdit(mp.getCanEdit());
            dto.setCanDelete(mp.getCanDelete());
            return dto;
        }).collect(Collectors.toList()));

        // 获取线路权限
        List<RoutePermission> routePermissions = routePermissionMapper.selectList(
                new LambdaQueryWrapper<RoutePermission>()
                        .eq(RoutePermission::getAccountId, account.getId())
        );
        vo.setRoutePermissions(routePermissions.stream()
                .map(RoutePermission::getRouteName)
                .collect(Collectors.toList()));

        return vo;
    }
}

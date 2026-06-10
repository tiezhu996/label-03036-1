package com.busfleet.attendance.controller;

import com.busfleet.attendance.common.Result;
import com.busfleet.attendance.dto.LoginDTO;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.service.AccountService;
import com.busfleet.attendance.util.SessionUtil;
import com.busfleet.attendance.vo.AccountVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AccountService accountService;

    @PostMapping("/login")
    public Result<AccountVO> login(@Valid @RequestBody LoginDTO loginDTO, HttpServletRequest request) {
        Account account = accountService.login(loginDTO);
        SessionUtil.setCurrentUser(request, account);
        AccountVO vo = accountService.getById(account.getId());
        return Result.success(vo);
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        SessionUtil.removeCurrentUser(request);
        return Result.success();
    }

    @GetMapping("/current")
    public Result<AccountVO> getCurrentUser(HttpServletRequest request) {
        Account account = SessionUtil.getCurrentUser(request);
        if (account == null) {
            return Result.fail(401, "未登录");
        }
        AccountVO vo = accountService.getById(account.getId());
        return Result.success(vo);
    }
}

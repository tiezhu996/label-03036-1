package com.busfleet.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.busfleet.attendance.dto.AccountDTO;
import com.busfleet.attendance.dto.LoginDTO;
import com.busfleet.attendance.dto.PasswordDTO;
import com.busfleet.attendance.entity.Account;
import com.busfleet.attendance.vo.AccountVO;

public interface AccountService {

    Account login(LoginDTO loginDTO);

    Page<AccountVO> list(int page, int size, String keyword);

    AccountVO getById(Long id);

    void create(AccountDTO accountDTO);

    void update(Long id, AccountDTO accountDTO);

    void delete(Long id);

    void changePassword(Long id, PasswordDTO passwordDTO);

    void updatePermissions(Long id, AccountDTO accountDTO);
}

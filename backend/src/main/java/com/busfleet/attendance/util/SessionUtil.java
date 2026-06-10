package com.busfleet.attendance.util;

import com.busfleet.attendance.entity.Account;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

public class SessionUtil {

    private static final String USER_SESSION_KEY = "CURRENT_USER";

    public static void setCurrentUser(HttpServletRequest request, Account account) {
        HttpSession session = request.getSession();
        session.setAttribute(USER_SESSION_KEY, account);
    }

    public static Account getCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        return (Account) session.getAttribute(USER_SESSION_KEY);
    }

    public static void removeCurrentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(USER_SESSION_KEY);
            session.invalidate();
        }
    }

    public static boolean isAdmin(HttpServletRequest request) {
        Account account = getCurrentUser(request);
        return account != null && Boolean.TRUE.equals(account.getIsAdmin());
    }
}

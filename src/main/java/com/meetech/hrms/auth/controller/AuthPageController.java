package com.meetech.hrms.auth.controller;

import com.meetech.hrms.common.web.PageRoutes;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Sign-in related pages. The pages call the JSON API ({@code AuthController}) from JavaScript;
 * this controller only renders them. Login, forgot and reset are public; change-password needs a session.
 */
@Controller
public class AuthPageController {

    @GetMapping(PageRoutes.LOGIN)
    public String login(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Sign in");
        return "auth/login";
    }

    @GetMapping(PageRoutes.FORGOT_PASSWORD)
    public String forgotPassword(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Forgot password");
        return "auth/forgot-password";
    }

    /**
     * Opened from the emailed link. {@code ?welcome=1} marks a new employee's invitation
     * (same page, welcome texts). The token itself is read and sent by reset-password.js.
     */
    @GetMapping(PageRoutes.RESET_PASSWORD)
    public String resetPassword(@RequestParam(name = "welcome", required = false) String welcome, Model model) {
        boolean isWelcome = welcome != null;
        model.addAttribute("welcome", isWelcome);
        model.addAttribute(PageRoutes.PAGE_TITLE, isWelcome ? "Set your password" : "Reset password");
        return "auth/reset-password";
    }

    @GetMapping(PageRoutes.CHANGE_PASSWORD)
    public String changePassword(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Change password");
        return "auth/change-password";
    }
}

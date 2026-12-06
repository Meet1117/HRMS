package com.meetech.hrms.common.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** The site root goes to the dashboard (which sends visitors without a session to the login page). */
@Controller
public class HomeController {

    @GetMapping(PageRoutes.HOME)
    public String home() {
        return "redirect:" + PageRoutes.DASHBOARD;
    }
}

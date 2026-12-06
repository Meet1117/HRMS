package com.meetech.hrms.dashboard.controller;

import com.meetech.hrms.common.web.PageRoutes;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** The home page after sign-in. Needs a session. */
@Controller
public class DashboardPageController {

    @GetMapping(PageRoutes.DASHBOARD)
    public String dashboard(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Dashboard");
        return "dashboard/dashboard";
    }
}

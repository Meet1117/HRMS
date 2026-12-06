package com.meetech.hrms.auth.controller;

import com.meetech.hrms.common.web.PageRoutes;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Admin → Roles &amp; Permissions page. Data and permission checks come from {@code RoleController}
 * ({@code role.view} / {@code role.manage}); users without access see the page's "no access" state.
 */
@Controller
public class RolePageController {

    @GetMapping(PageRoutes.ROLES)
    public String roles(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Roles & Permissions");
        return "settings/roles";
    }
}

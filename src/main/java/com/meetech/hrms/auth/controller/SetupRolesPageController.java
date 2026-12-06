package com.meetech.hrms.auth.controller;

import com.meetech.hrms.common.web.PageRoutes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Setup → Roles page. Data and the {@code setup.access} check come from {@link SetupRoleController}. */
@Controller
public class SetupRolesPageController {

    @GetMapping(PageRoutes.SETUP_ROLES)
    public String roles(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Roles · Setup");
        return "setup/roles";
    }
}

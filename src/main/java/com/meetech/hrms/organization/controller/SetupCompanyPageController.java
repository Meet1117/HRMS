package com.meetech.hrms.organization.controller;

import com.meetech.hrms.common.web.PageRoutes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Setup → Company page. Data and the {@code setup.access} check come from {@link CompanyController}. */
@Controller
public class SetupCompanyPageController {

    @GetMapping(PageRoutes.SETUP_COMPANY)
    public String company(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Company · Setup");
        return "setup/company";
    }
}

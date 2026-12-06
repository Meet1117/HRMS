package com.meetech.hrms.organization.controller;

import com.meetech.hrms.common.web.PageRoutes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Config menu pages – one page per master, all rendered by the same template. The page key tells
 * {@code js/pages/config/config-page.js} which master to show. Data and permission checks come from
 * the master-data REST controllers ({@code <master>.view} / {@code <master>.manage}).
 */
@Controller
public class ConfigPageController {

    static final String VIEW = "config/master-data";
    static final String PAGE_KEY = "configPage";
    static final String PAGE_SUBTITLE = "pageSubtitle";

    @GetMapping(PageRoutes.CONFIG_BRANCHES)
    public String branches(Model model) {
        return page(model, "branches", "Branches", "Office locations. Employees, shifts and holidays belong to a branch.");
    }

    @GetMapping(PageRoutes.CONFIG_DEPARTMENTS)
    public String departments(Model model) {
        return page(model, "departments", "Departments", "Departments, optionally nested under a parent department.");
    }

    @GetMapping(PageRoutes.CONFIG_DESIGNATIONS)
    public String designations(Model model) {
        return page(model, "designations", "Designations", "Job titles such as Software Engineer or HR Executive.");
    }

    @GetMapping(PageRoutes.CONFIG_GRADES)
    public String grades(Model model) {
        return page(model, "grades", "Grades", "Grades with a level that orders them from junior to senior.");
    }

    @GetMapping(PageRoutes.CONFIG_EMPLOYMENT_TYPES)
    public String employmentTypes(Model model) {
        return page(model, "employment-types", "Employment Types", "Permanent, probation, contract, intern and so on.");
    }

    @GetMapping(PageRoutes.CONFIG_SHIFTS)
    public String shifts(Model model) {
        return page(model, "shifts", "Shifts", "Day and night shifts with grace time and full / half-day minutes.");
    }

    @GetMapping(PageRoutes.CONFIG_WEEKLY_OFFS)
    public String weeklyOffs(Model model) {
        return page(model, "weekly-offs", "Weekly Offs", "Weekly-off days per branch – a shift's own rules replace the branch rules.");
    }

    private static String page(Model model, String key, String title, String subtitle) {
        model.addAttribute(PageRoutes.PAGE_TITLE, title);
        model.addAttribute(PAGE_KEY, key);
        model.addAttribute(PAGE_SUBTITLE, subtitle);
        return VIEW;
    }
}

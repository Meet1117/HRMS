package com.meetech.hrms.employee.controller;

import com.meetech.hrms.common.web.PageRoutes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Employees pages: the list, Add Employee, one employee's page and the Excel import. Data and the
 * permission checks come from {@link EmployeeController} and {@link EmployeeExcelController}.
 */
@Controller
public class EmployeePageController {

    @GetMapping(PageRoutes.EMPLOYEES)
    public String list(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Employees");
        return "employee/list";
    }

    @GetMapping(PageRoutes.EMPLOYEE_NEW)
    public String add(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Add employee");
        return "employee/add";
    }

    /** The page loads the employee itself; an unknown or out-of-scope id shows "not found" there. */
    @GetMapping(PageRoutes.EMPLOYEE_VIEW)
    public String view(@PathVariable long id, Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Employee");
        model.addAttribute("employeeId", String.valueOf(id));
        return "employee/profile";
    }

    @GetMapping(PageRoutes.EMPLOYEE_IMPORT)
    public String importPage(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Import employees");
        return "employee/import";
    }
}

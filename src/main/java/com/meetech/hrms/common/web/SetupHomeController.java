package com.meetech.hrms.common.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** {@code /setup} opens the first Setup page. */
@Controller
public class SetupHomeController {

    @GetMapping(PageRoutes.SETUP)
    public String setup() {
        return "redirect:" + PageRoutes.SETUP_COMPANY;
    }
}

package com.meetech.hrms.auth.controller;

import com.meetech.hrms.common.web.PageRoutes;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Setup → Users pages: the list, the add / edit page of one account and the sign-in log. Data and the
 * {@code setup.access} check come from {@link UserAccountController} and {@link SignInLogController}.
 */
@Controller
public class SetupUsersPageController {

    static final String USER_ID = "userId";

    @GetMapping(PageRoutes.SETUP_USERS)
    public String users(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Users · Setup");
        return "setup/users";
    }

    @GetMapping(PageRoutes.SETUP_USER_NEW)
    public String newUser(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Add user · Setup");
        model.addAttribute(USER_ID, "new");
        return "setup/user-edit";
    }

    /** The page loads the account itself; an unknown id shows "user not found" there. */
    @GetMapping(PageRoutes.SETUP_USER_EDIT)
    public String editUser(@PathVariable long id, Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "Edit user · Setup");
        model.addAttribute(USER_ID, String.valueOf(id));
        return "setup/user-edit";
    }

    @GetMapping(PageRoutes.SETUP_USER_LOGS)
    public String userLogs(Model model) {
        model.addAttribute(PageRoutes.PAGE_TITLE, "User Logs · Setup");
        return "setup/user-logs";
    }
}

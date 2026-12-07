package com.telious.worksphere.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Serves the login page and redirects the site root to the dashboard. */
@Controller
public class AuthWebController {

    @GetMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login() {
        // Spring Security handles the POST. This just renders the form.
        return "login";
    }
}

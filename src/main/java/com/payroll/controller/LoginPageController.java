package com.payroll.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginPageController {

    private final String demoUsername;
    private final String demoUserUsername;

    public LoginPageController(
            @Value("${payroll.admin.username:admin}") String demoUsername,
            @Value("${payroll.user.username:user}") String demoUserUsername
    ) {
        this.demoUsername = demoUsername;
        this.demoUserUsername = demoUserUsername;
    }

    @GetMapping("/login")
    public String showLoginPage(Model model) {
        model.addAttribute("demoUsername", demoUsername);
        model.addAttribute("demoUserUsername", demoUserUsername);
        return "login";
    }
}

package io.benedetto.springboottoheroku.controller;

import io.benedetto.springboottoheroku.config.DemoProperties;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class Pages {

    private final DemoProperties demoProperties;

    public Pages(DemoProperties demoProperties) {
        this.demoProperties = demoProperties;
    }

    @GetMapping("/")
    public String login(Model model) {
        model.addAttribute("demoMode", demoProperties.isDemoMode());
        return "login";
    }

    @GetMapping("/register")
    public String register() {
        return "register";
    }
}

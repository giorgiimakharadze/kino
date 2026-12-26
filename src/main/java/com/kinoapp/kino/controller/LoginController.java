package com.kinoapp.kino.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

// There is no login page: the form is a modal in every page header. Spring Security sends people here
// when a login is needed (or after logout), and we open the modal on the movie list.
@Controller
public class LoginController {

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String logout) {
        return logout != null ? "redirect:/movies" : "redirect:/movies?login";
    }
}

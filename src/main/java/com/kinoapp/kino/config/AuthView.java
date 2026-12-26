package com.kinoapp.kino.config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// Lets the page header ask "who is logged in?" as ${@auth.username()}, also on error pages
@Component("auth")
public class AuthView {

    public String username() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a == null || a instanceof AnonymousAuthenticationToken ? null : a.getName();
    }
}

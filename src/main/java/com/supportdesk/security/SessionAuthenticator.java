package com.supportdesk.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

/** Stores an authenticated user in the HTTP session (this is what "logged in" means). */
@Component
public class SessionAuthenticator {

    private final SecurityContextRepository repository = new HttpSessionSecurityContextRepository();

    public void establish(Authentication authentication, HttpServletRequest request, HttpServletResponse response) {
        // Session-fixation defence: if a session already exists, give it a brand-new ID before logging in.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        repository.saveContext(context, request, response);
    }
}

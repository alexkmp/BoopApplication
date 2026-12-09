package com.boop.gateway.config;

import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

/**
 * After OAuth2 login, redirect the user back to the originally requested URL
 * (saved by the request cache); if there is none, go to /access-token.
 */
public class CustomAuthenticationSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    public CustomAuthenticationSuccessHandler() {
        setDefaultTargetUrl("/access-token");
    }
}

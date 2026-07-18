package com.campushub.community.session;

import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.util.List;

public class CommunityAuthenticationToken extends AbstractAuthenticationToken {

    private final CommunityPrincipal principal;

    public CommunityAuthenticationToken(CommunityPrincipal principal) {
        super(List.of());
        this.principal = principal;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public CommunityPrincipal getPrincipal() {
        return principal;
    }
}

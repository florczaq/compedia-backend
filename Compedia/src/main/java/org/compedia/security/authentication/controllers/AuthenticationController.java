package org.compedia.security.authentication.controllers;

import lombok.RequiredArgsConstructor;
import org.compedia.security.authentication.jwt.dto.LoginBody;
import org.compedia.security.authentication.jwt.dto.RefreshBody;
import org.compedia.security.authentication.jwt.dto.RegisterBody;
import org.compedia.security.authentication.jwt.dto.TokenResponse;
import org.compedia.security.authentication.services.AuthenticationService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthenticationController {
    private final AuthenticationService authenticationService;
    
    @PostMapping("/register")
    public TokenResponse register (@RequestBody RegisterBody registerBody) {
        return authenticationService.register(
          registerBody.email(),
          registerBody.password(),
          registerBody.name(),
          Boolean.TRUE.equals(registerBody.termsAccepted())
        );
    }
    
    @PostMapping("/login")
    public TokenResponse login (@RequestBody LoginBody loginBody) {
        return authenticationService.login(
          loginBody.email(),
          loginBody.password()
        );
    }
    
    @PostMapping("/refresh")
    public TokenResponse refreshToken (@RequestBody RefreshBody body) {
        return authenticationService.refreshAccessToken(body.refreshToken());
    }
    
    @PostMapping("/logout")
    public void logout (@RequestBody RefreshBody body) {
        authenticationService.logout(body.refreshToken());
    }

}

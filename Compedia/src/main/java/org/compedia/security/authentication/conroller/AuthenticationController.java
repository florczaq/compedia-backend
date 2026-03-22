package org.compedia.security.authentication.conroller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthenticationController {
    
    @PostMapping("/register")
    public String register () {
        // TODO - Implement registration logic
        return "Registration endpoint";
    }
    
    @PostMapping("/login")
    public String login () {
        // TODO - Implement login logic
        return "Login endpoint";
    }
    
    @GetMapping("/refresh")
    public String refreshToken () {
        // TODO - Implement token refresh logic
        return "Refresh token endpoint";
    }
    
}

package org.compedia.global;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class GlobalRestController implements ErrorController {
    
    @GetMapping("/")
    public ResponseEntity<String> root () {
        return ResponseEntity.ok(
          """
          <h1>Welcome to Compedia API</h1>
          <h2>Use the <a href='/graphiql'>/graphiql</a> endpoint for GraphQL queries and mutations.</h2>
          """
        );
    }
    
    @RequestMapping(value = "/error")
    public ResponseEntity<Map<String, Object>> handleError (HttpServletRequest request) {
        Integer statusCode = (Integer) request.getAttribute("javax.servlet.error.status_code");
        Object message = request.getAttribute("javax.servlet.error.message");
        
        int code = statusCode != null ? statusCode : HttpStatus.NOT_FOUND.value();
        Map<String, Object> body = new HashMap<>();
        body.put("status", code);
        body.put("error", message != null ? message : "No mapping found for this endpoint");
        
        return ResponseEntity.status(code).body(body);
    }
    
}


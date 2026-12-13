package com.pm.authservice.service;

import com.pm.authservice.dto.LoginRequestDTO;
import com.pm.authservice.model.User;
import com.pm.authservice.util.JwtUtil;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final JwtUtil jwtUtil;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    public AuthService(UserService userService, PasswordEncoder passwordEncoder,  JwtUtil jwtUtil) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public Optional<String> authenticate(LoginRequestDTO loginRequestDTO) {
        Optional<String> token =userService.findByEmail(loginRequestDTO.getEmail())
                .filter(U -> passwordEncoder.matches(loginRequestDTO.getPassword(),U.getPassword()))
                .map(U -> jwtUtil.generateToken(U.getEmail(), U.getRole()));

        log.info("token : {}", token);
        log.info("password : {}", loginRequestDTO.getPassword());


        return token;


//        Optional<User> userOptional = userService.findByEmail(loginRequestDTO.getEmail());
//        System.out.println("1. user lookup done, present = " + userOptional.isPresent());
//
//        if (userOptional.isEmpty()) {
//            return Optional.empty();
//        }
//
//        User user = userOptional.get();
//
//        boolean passwordMatches = passwordEncoder.matches(
//                loginRequestDTO.getPassword(),
//                user.getPassword());
//        System.out.println("2. password check done, matches = " + passwordMatches);
//
//        if (!passwordMatches) {
//            return Optional.empty();
//        }
//
//        String token = jwtUtil.generateToken(user.getEmail(), user.getRole());
//        System.out.println("3. token generated");
//
//        return Optional.of(token);
   }



    public boolean validateToken(String token) {
        try{
            jwtUtil.validateToken(token);
            return true;

        }catch (JwtException E)
            {
            return false;
            }
    }


}

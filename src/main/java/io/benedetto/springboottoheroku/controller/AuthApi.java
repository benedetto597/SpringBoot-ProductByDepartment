package io.benedetto.springboottoheroku.controller;

import io.benedetto.springboottoheroku.config.DemoProperties;
import io.benedetto.springboottoheroku.model.ERole;
import io.benedetto.springboottoheroku.model.Role;
import io.benedetto.springboottoheroku.model.User;
import io.benedetto.springboottoheroku.repository.RepoRole;
import io.benedetto.springboottoheroku.repository.RepoUser;
import io.benedetto.springboottoheroku.security.UserDetailImpl;
import io.benedetto.springboottoheroku.security.jwt.JwtUtils;
import io.benedetto.springboottoheroku.security.payload.LoginRequest;
import io.benedetto.springboottoheroku.security.payload.MessageResponse;
import io.benedetto.springboottoheroku.security.payload.SignupRequest;
import io.benedetto.springboottoheroku.security.payload.UserInfoResponse;
import io.benedetto.springboottoheroku.service.DemoMaintenanceService;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthApi {

    private static final String GUEST_ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final AuthenticationManager authenticationManager;
    private final RepoUser userRepository;
    private final RepoRole roleRepository;
    private final PasswordEncoder encoder;
    private final JwtUtils jwtUtils;
    private final DemoProperties demoProperties;
    private final DemoMaintenanceService demoMaintenanceService;

    public AuthApi(AuthenticationManager authenticationManager, RepoUser userRepository, RepoRole roleRepository,
            PasswordEncoder encoder, JwtUtils jwtUtils, DemoProperties demoProperties,
            DemoMaintenanceService demoMaintenanceService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.encoder = encoder;
        this.jwtUtils = jwtUtils;
        this.demoProperties = demoProperties;
        this.demoMaintenanceService = demoMaintenanceService;
    }

    @PostMapping("/signin")
    public ResponseEntity<UserInfoResponse> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(loginRequest.getUsername().trim(), loginRequest.getPassword()));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetailImpl userDetails = (UserDetailImpl) authentication.getPrincipal();
        ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(userDetails);
        List<String> roles = userDetails.getAuthorities().stream()
            .map(item -> item.getAuthority())
            .collect(Collectors.toList());
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
            .body(new UserInfoResponse(userDetails.getId(), userDetails.getUsername(), userDetails.getEmail(), roles));
    }

    @PostMapping("/signup")
    @Transactional
    public ResponseEntity<MessageResponse> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
        demoMaintenanceService.purgeExpiredIfDemoMode();
        if (demoProperties.isDemoMode() && userRepository.countBySeedFalse() >= demoProperties.getMaxDemoUsers()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                "Demo user limit reached. Please try again later.");
        }

        String username = signUpRequest.getUsername().trim();
        String email = signUpRequest.getEmail().trim();

        if (userRepository.existsByUsername(username)) {
            return ResponseEntity.badRequest().body(new MessageResponse("Username is already taken"));
        }
        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(new MessageResponse("Email is already in use"));
        }

        User user = new User(
            signUpRequest.getName().trim(),
            username,
            signUpRequest.getLast_name().trim(),
            email,
            encoder.encode(signUpRequest.getPassword())
        );

        Role userRole = roleRepository.findByName(ERole.ROLE_USER)
            .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role not initialized"));
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);
        user.setSeed(false);

        userRepository.save(user);
        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }

    @PostMapping("/guest")
    @Transactional
    public ResponseEntity<UserInfoResponse> createGuestSession() {
        if (!demoProperties.isDemoMode()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Guest demo access is disabled");
        }
        demoMaintenanceService.purgeExpiredIfDemoMode();
        if (userRepository.countBySeedFalse() >= demoProperties.getMaxDemoUsers()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                "Demo user limit reached. Please try again later.");
        }

        String username = generateUniqueGuestUsername();
        String email = username + "@example.com";
        String randomPassword = generateRandomPassword();

        User guest = new User("Guest", username, "Visitor", email, encoder.encode(randomPassword));
        Role userRole = roleRepository.findByName(ERole.ROLE_USER)
            .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role not initialized"));
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        guest.setRoles(roles);
        guest.setSeed(false);

        User saved = userRepository.save(guest);
        UserDetailImpl userDetails = UserDetailImpl.build(saved);
        ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(userDetails);
        List<String> roleNames = userDetails.getAuthorities().stream()
            .map(item -> item.getAuthority())
            .collect(Collectors.toList());

        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
            .body(new UserInfoResponse(userDetails.getId(), userDetails.getUsername(), userDetails.getEmail(), roleNames));
    }

    @PostMapping("/signout")
    public ResponseEntity<MessageResponse> logoutUser() {
        ResponseCookie cookie = jwtUtils.getCleanJwtCookie();
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, cookie.toString())
            .body(new MessageResponse("You've been signed out!"));
    }

    private String generateUniqueGuestUsername() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("guest_");
            for (int i = 0; i < 10; i++) {
                sb.append(GUEST_ALPHABET.charAt(SECURE_RANDOM.nextInt(GUEST_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!userRepository.existsByUsername(candidate)) {
                return candidate;
            }
        }
        throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not allocate guest username");
    }

    private String generateRandomPassword() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

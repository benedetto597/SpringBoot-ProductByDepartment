package io.benedetto.springboottoheroku.service;

import io.benedetto.springboottoheroku.controller.ApiException;
import io.benedetto.springboottoheroku.controller.dto.UserRequest;
import io.benedetto.springboottoheroku.controller.dto.UserResponse;
import io.benedetto.springboottoheroku.model.ERole;
import io.benedetto.springboottoheroku.model.Role;
import io.benedetto.springboottoheroku.model.User;
import io.benedetto.springboottoheroku.repository.RepoRole;
import io.benedetto.springboottoheroku.repository.RepoUser;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServUser {

    private final RepoUser repoUser;
    private final RepoRole repoRole;
    private final PasswordEncoder passwordEncoder;

    public ServUser(RepoUser repoUser, RepoRole repoRole, PasswordEncoder passwordEncoder) {
        this.repoUser = repoUser;
        this.repoRole = repoRole;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createUser(UserRequest request) {
        if (request.getPassword() == null || request.getPassword().trim().length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        if (repoUser.existsByUsername(username)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Username is already taken");
        }
        if (repoUser.existsByEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email is already in use");
        }

        User user = new User(
            request.getName().trim(),
            username,
            request.getLast_name().trim(),
            email,
            passwordEncoder.encode(request.getPassword())
        );
        Role userRole = repoRole.findByName(ERole.ROLE_USER)
            .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Default role not initialized"));
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);
        return UserResponse.from(repoUser.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return repoUser.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
            .map(UserResponse::from)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(int id) {
        User user = repoUser.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUser(int id, UserRequest request) {
        User existing = repoUser.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (existing.isSeed()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Demo seed users are read-only");
        }
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        if (!existing.getUsername().equals(username) && repoUser.existsByUsername(username)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Username is already taken");
        }
        if (!existing.getEmail().equals(email) && repoUser.existsByEmail(email)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email is already in use");
        }

        existing.setName(request.getName().trim());
        existing.setLast_name(request.getLast_name().trim());
        existing.setUsername(username);
        existing.setEmail(email);
        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            if (request.getPassword().trim().length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
            }
            existing.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        return UserResponse.from(repoUser.save(existing));
    }

    @Transactional
    public void deleteUser(int id) {
        User existing = repoUser.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (existing.isSeed()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Demo seed users are read-only");
        }
        repoUser.delete(existing);
    }
}

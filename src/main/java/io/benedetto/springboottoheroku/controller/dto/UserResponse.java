package io.benedetto.springboottoheroku.controller.dto;

import io.benedetto.springboottoheroku.model.User;
import java.util.List;
import java.util.stream.Collectors;

public class UserResponse {
    private int id;
    private String username;
    private String name;
    private String last_name;
    private String email;
    private boolean seed;
    private List<String> roles;

    public static UserResponse from(User user) {
        UserResponse dto = new UserResponse();
        dto.id = user.getId();
        dto.username = user.getUsername();
        dto.name = user.getName();
        dto.last_name = user.getLast_name();
        dto.email = user.getEmail();
        dto.seed = user.isSeed();
        dto.roles = user.getRoles().stream()
            .map(role -> role.getName().name())
            .collect(Collectors.toList());
        return dto;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getName() {
        return name;
    }

    public String getLast_name() {
        return last_name;
    }

    public String getEmail() {
        return email;
    }

    public boolean isSeed() {
        return seed;
    }

    public List<String> getRoles() {
        return roles;
    }
}

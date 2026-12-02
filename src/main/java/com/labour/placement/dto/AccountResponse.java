package com.labour.placement.dto;
import com.labour.placement.model.User;
public record AccountResponse(Long id, String username, String fullName, String role) {
    public static AccountResponse from(User user) {
        return new AccountResponse(user.getId(),user.getUsername(),user.getFullName(),user.getRole());
    }
}

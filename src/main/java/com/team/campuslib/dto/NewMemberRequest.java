package com.team.campuslib.dto;

public record NewMemberRequest(
        String fullName,
        String email,
        String phone,
        String username,
        String password
) {
}

package com.team.campuslib.dto;

public record MemberRow(
        Long memberId,
        String fullName,
        String email,
        String phone,
        boolean memberActive,
        String username,
        Boolean userActive,
        long activeLoanCount
) {
}

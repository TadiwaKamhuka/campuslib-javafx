package com.team.campuslib.dto;

import com.team.campuslib.model.Member;
import com.team.campuslib.model.User;

public record RegisteredMember(Member member, User user) {
}

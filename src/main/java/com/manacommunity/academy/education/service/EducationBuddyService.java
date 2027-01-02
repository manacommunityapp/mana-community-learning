package com.manacommunity.academy.education.service;

import com.manacommunity.common.user.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
@RequiredArgsConstructor
public class EducationBuddyService {
    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public Map<String, Object> ask(UserPrincipal actor, long institution, long student, Map<String, Object> body) {
        if (actor == null || actor.getId() == null || actor.getCommunityId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String question = body.get("question") == null ? "" : body.get("question").toString().trim();
        if (question.isBlank() || question.length() > 4000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "question is required and must be at most 4000 characters");
        }
        long community = actor.getCommunityId();
        Integer access = jdbc.queryForObject(
                "SELECT (SELECT COUNT(*) FROM manacommunity.education_student_accounts WHERE institution_id=? AND community_id=? AND student_id=? AND user_id=?)+(SELECT COUNT(*) FROM manacommunity.education_student_guardians WHERE institution_id=? AND community_id=? AND student_id=? AND guardian_user_id=? AND status='ACTIVE' AND portal_access=TRUE)",
                Integer.class, institution, community, student, actor.getId(), institution, community, student, actor.getId());
        if (access == null || access == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student or active guardian access is required");
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Mana Buddy is unavailable because the AI provider is not configured");
    }
}

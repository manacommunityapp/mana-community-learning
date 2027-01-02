package com.manacommunity.academy.education.support;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.*;

@Component("educationMediaRepository")
@RequiredArgsConstructor
public class EducationMediaRepository {

    public enum MediaModule {
        EDUCATION, EVENT, COMMUNITY
    }

    @Getter
    @AllArgsConstructor
    public static class MediaObjectView {
        private final UUID externalId;
        private final Long communityId;
        private final MediaModule module;
        private final String moduleId;
        private final Long uploadedBy;
    }

    private final JdbcTemplate jdbc;

    public Optional<MediaObjectView> findByExternalIdAndCommunityIdAndDeletedFalse(UUID externalId, Long communityId) {
        if (externalId == null || communityId == null) return Optional.empty();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT external_id, community_id, module, module_id, uploaded_by FROM manacommunity.media_objects WHERE external_id = ? AND community_id = ? AND deleted = false",
                externalId, communityId);
        return rows.stream().findFirst().map(EducationMediaRepository::toView);
    }

    public List<MediaObjectView> findByExternalIdInAndDeletedFalse(Collection<UUID> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        List<MediaObjectView> out = new ArrayList<>();
        for (UUID id : ids) {
            jdbc.queryForList(
                    "SELECT external_id, community_id, module, module_id, uploaded_by FROM manacommunity.media_objects WHERE external_id = ? AND deleted = false",
                    id).stream().findFirst().map(EducationMediaRepository::toView).ifPresent(out::add);
        }
        return out;
    }

    private static MediaObjectView toView(Map<String, Object> r) {
        MediaModule mod = MediaModule.EDUCATION;
        try {
            if (r.get("module") != null) {
                mod = MediaModule.valueOf(String.valueOf(r.get("module")).toUpperCase(Locale.ROOT));
            }
        } catch (Exception ignored) {}
        return new MediaObjectView(
                (UUID) r.get("external_id"),
                r.get("community_id") instanceof Number n ? n.longValue() : null,
                mod,
                r.get("module_id") != null ? String.valueOf(r.get("module_id")) : null,
                r.get("uploaded_by") instanceof Number n ? n.longValue() : null
        );
    }
}

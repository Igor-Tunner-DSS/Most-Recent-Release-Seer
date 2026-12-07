package com.seer.service;

import com.seer.dto.ReleaseDto;
import com.seer.dto.AuthorDto;
import com.seer.dto.AssetDto;
import com.seer.dto.ResponseDto;
import com.seer.dataaccess.SQLiteClient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LocalCacher {
    private static final String INSERT_RESPONSE =
        "INSERT INTO responses (author_name, repo_name, result_limit, fetched_at) VALUES (?, ?, ?, ?)";
 
    private static final String TOUCH_RESPONSE =
        "UPDATE responses SET fetched_at = ? WHERE id = ?";
 
    private static final String UPSERT_AUTHOR = """
        INSERT INTO authors (id, login_name, avatar_url, profile_url)
        VALUES (?, ?, ?, ?)
        ON CONFLICT(id) DO UPDATE SET
            login_name  = excluded.login_name,
            avatar_url  = excluded.avatar_url,
            profile_url = excluded.profile_url
        """;
 
    private static final String UPSERT_RELEASE = """
        INSERT INTO releases (id, author_id, html_url, description,
                              published_at, name, tag_name)
        VALUES (?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(id) DO UPDATE SET
            author_id    = excluded.author_id,
            html_url     = excluded.html_url,
            description  = excluded.description,
            published_at = excluded.published_at,
            name         = excluded.name,
            tag_name     = excluded.tag_name
        """;
 
    private static final String LINK_RELEASE =
        "INSERT OR IGNORE INTO response_releases (response_id, release_id) VALUES (?, ?)";
 
    private static final String DELETE_ASSETS =
        "DELETE FROM assets WHERE release_id = ?";
 
    private static final String INSERT_ASSET = """
        INSERT INTO assets (id, release_id, download_url, file_name, content_type, size_bytes)
        VALUES (?, ?, ?, ?, ?, ?)
        """;
 
    private static final String SELECT_RESPONSE =
        "SELECT author_name, repo_name, fetched_at, result_limit FROM responses WHERE id = ?";

    private static final String SELECT_RESPONSE_IDS =
        "SELECT id FROM responses ORDER BY fetched_at DESC, id DESC";
 
    // author_name and repo_name are NOCASE columns, so these comparisons ignore case
    private static final String SELECT_LATEST_ID_BY_QUERY = """
        SELECT id FROM responses
        WHERE author_name = ? AND repo_name = ? AND result_limit = ?
        ORDER BY fetched_at DESC, id DESC
        LIMIT 1
        """;
 
    private static final String SELECT_RELEASES = """
        SELECT r.id            AS release_id,
               r.html_url,
               r.description,
               r.published_at,
               r.name,
               r.tag_name,
               a.id            AS author_id,
               a.login_name,
               a.avatar_url,
               a.profile_url,
               s.id            AS asset_id,
               s.download_url,
               s.file_name,
               s.content_type,
               s.size_bytes
        FROM response_releases rr
        JOIN releases r    ON r.id = rr.release_id
        JOIN authors a     ON a.id = r.author_id
        LEFT JOIN assets s ON s.release_id = r.id
        WHERE rr.response_id = ?
        ORDER BY r.published_at DESC, r.id, s.id
        """;
 
    private final SQLiteClient db;
 
    public LocalCacher(SQLiteClient db) {
        this.db = db;
    }
 
    // ---------------------------------------------------------------- write
 
    /**
     * Saves the response unless the latest stored response for the same query (author name,
     * repo name, limit) has identical content. In that case only its fetched_at is refreshed
     * and its id is returned.
     *
     * The query's author name (the "octocat" in octocat/app, not the author of a release) and
     * repo name are read from the response via authorName() and repoName(); rename those two
     * calls if your accessors are called something else.
     */
    public long cache(ResponseDto response) throws SQLException {
        String authorName = response.ownerName();
        String repoName = response.repoName();
 
        try (Connection conn = db.connect()) {
            conn.setAutoCommit(false);
            try {
                Long duplicateId = findDuplicateId(conn, authorName, repoName, response);
                if (duplicateId != null) {
                    touchFetchedAt(conn, duplicateId, response.fetchedAt());
                    conn.commit();
                    return duplicateId;
                }
 
                long responseId = insertResponse(conn, authorName, repoName, response);
                saveReleases(conn, responseId, response.releases());
 
                conn.commit();
                return responseId;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    private Long findDuplicateId(Connection conn, String authorName, String repoName,
                                 ResponseDto incoming) throws SQLException {
        Long latestId = findLatestId(conn, authorName, repoName, incoming.limit());
        if (latestId == null) {
            return null;
        }
 
        List<ReleaseDto> stored = loadReleases(conn, latestId);
        return normalize(stored).equals(normalize(incoming.releases())) ? latestId : null;
    }

    /** Sorts releases and assets by id so the comparison ignores the order the API returned them in. */
    private static List<ReleaseDto> normalize(List<ReleaseDto> releases) {
        return releases.stream()
            .map(r -> new ReleaseDto(
                r.id(),
                r.description(),
                r.htmlUrl(),
                r.publishedAt(),
                r.author(),
                r.name(),
                r.tagName(),
                r.assets() == null
                    ? List.<AssetDto>of()
                    : r.assets().stream().sorted(Comparator.comparingInt(AssetDto::id)).toList()))
            .sorted(Comparator.comparingInt(ReleaseDto::id))
            .toList();
    }

    private void touchFetchedAt(Connection conn, long responseId, Instant fetchedAt) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(TOUCH_RESPONSE)) {
            ps.setString(1, toText(fetchedAt));
            ps.setLong(2, responseId);
            ps.executeUpdate();
        }
    }
 
    private long insertResponse(Connection conn, String authorName, String repoName,
                                ResponseDto response) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT_RESPONSE, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, authorName);
            ps.setString(2, repoName);
            ps.setInt(3, response.limit());
            ps.setString(4, toText(response.fetchedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No generated key returned for responses insert");
                }
                return keys.getLong(1);
            }
        }
    }

    private void saveReleases(Connection conn, long responseId, List<ReleaseDto> releases) throws SQLException {
        try (PreparedStatement author    = conn.prepareStatement(UPSERT_AUTHOR);
             PreparedStatement release   = conn.prepareStatement(UPSERT_RELEASE);
             PreparedStatement link      = conn.prepareStatement(LINK_RELEASE);
             PreparedStatement delAssets = conn.prepareStatement(DELETE_ASSETS);
             PreparedStatement asset     = conn.prepareStatement(INSERT_ASSET)) {
 
            for (ReleaseDto r : releases) {
                AuthorDto a = r.author();
 
                author.setInt(1, a.id());
                author.setString(2, a.loginName());
                author.setString(3, a.avatarUrl());
                author.setString(4, a.profileUrl());
                author.executeUpdate();
 
                release.setInt(1, r.id());
                release.setInt(2, a.id());
                release.setString(3, r.htmlUrl());
                release.setString(4, r.description());
                release.setString(5, toText(r.publishedAt()));
                release.setString(6, r.name());
                release.setString(7, r.tagName());
                release.executeUpdate();
 
                link.setLong(1, responseId);
                link.setInt(2, r.id());
                link.executeUpdate();
 
                // Replace the release's assets so removed assets don't linger
                delAssets.setInt(1, r.id());
                delAssets.executeUpdate();
 
                if (r.assets() != null) {
                    for (AssetDto s : r.assets()) {
                        asset.setInt(1, s.id());
                        asset.setInt(2, r.id());
                        asset.setString(3, s.downloadUrl());
                        asset.setString(4, s.fileName());
                        asset.setString(5, s.contentType());
                        asset.setLong(6, s.sizeBytes());
                        asset.executeUpdate();
                    }
                }
            }
        }
    }
 
    // ----------------------------------------------------------------- read
 
    /** The most recently fetched stored response for this exact query, if any (use as a cache read). */
    public Optional<ResponseDto> findLatest(String authorName, String repoName, int limit) throws SQLException {
        try (Connection conn = db.connect()) {
            Long id = findLatestId(conn, authorName, repoName, limit);
            return id == null ? Optional.empty() : loadResponse(conn, id);
        }
    }

    private Long findLatestId(Connection conn, String authorName, String repoName, int limit) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_LATEST_ID_BY_QUERY)) {
            ps.setString(1, authorName);
            ps.setString(2, repoName);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong("id") : null;
            }
        }
    }
 
    public Optional<ResponseDto> findById(long responseId) throws SQLException {
        try (Connection conn = db.connect()) {
            return loadResponse(conn, responseId);
        }
    }

    private Optional<ResponseDto> loadResponse(Connection conn, long responseId) throws SQLException {
        String authorName;
        String repoName;
        Instant fetchedAt;
        int limit;
        try (PreparedStatement ps = conn.prepareStatement(SELECT_RESPONSE)) {
            ps.setLong(1, responseId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                authorName = rs.getString("author_name");
                repoName = rs.getString("repo_name");
                fetchedAt = fromText(rs.getString("fetched_at"));
                limit = rs.getInt("result_limit");
            }
        }
        return Optional.of(new ResponseDto(
            authorName,
            repoName,
            loadReleases(conn, responseId),
            fetchedAt,
            limit));
    }
 
    private List<ReleaseDto> loadReleases(Connection conn, long responseId) throws SQLException {
        // The join returns one row per asset, so group rows by release id (insertion order kept)
        Map<Integer, PendingRelease> releases = new LinkedHashMap<>();
 
        try (PreparedStatement ps = conn.prepareStatement(SELECT_RELEASES)) {
            ps.setLong(1, responseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int releaseId = rs.getInt("release_id");
 
                    PendingRelease pending = releases.get(releaseId);
                    if (pending == null) {
                        AuthorDto author = new AuthorDto(
                            rs.getInt("author_id"),
                            rs.getString("login_name"),
                            rs.getString("avatar_url"),
                            rs.getString("profile_url"));
 
                        pending = new PendingRelease(
                            releaseId,
                            rs.getString("description"),
                            rs.getString("html_url"),
                            fromText(rs.getString("published_at")),
                            author,
                            rs.getString("name"),
                            rs.getString("tag_name"));
                        releases.put(releaseId, pending);
                    }
 
                    int assetId = rs.getInt("asset_id");
                    if (!rs.wasNull()) {   // LEFT JOIN: releases without assets give NULL here
                        pending.assets.add(new AssetDto(
                            assetId,
                            rs.getString("download_url"),
                            rs.getString("file_name"),
                            rs.getString("content_type"),
                            rs.getLong("size_bytes")));
                    }
                }
            }
        }
 
        List<ReleaseDto> result = new ArrayList<>(releases.size());
        for (PendingRelease p : releases.values()) {
            result.add(p.build());
        }
        return result;
    }

    public List<ResponseDto> loadCache() throws SQLException {
        try (Connection conn = db.connect()) {
            List<Long> responseIds = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(SELECT_RESPONSE_IDS);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    responseIds.add(rs.getLong("id"));
                }
            }

            List<ResponseDto> responses = new ArrayList<>(responseIds.size());
            for (long responseId : responseIds) {
                loadResponse(conn, responseId).ifPresent(responses::add);
            }
            return responses;
        }
    }
 
    // -------------------------------------------------------------- helpers
 
    private static String toText(Instant instant) {
        return instant == null ? null : instant.toString();
    }
 
    private static Instant fromText(String text) {
        return text == null ? null : Instant.parse(text);
    }
 
    /** Mutable holder used while grouping rows, because ReleaseDto is an immutable record. */
    private static final class PendingRelease {
        final int id;
        final String description;
        final String htmlUrl;
        final Instant publishedAt;
        final AuthorDto author;
        final String name;
        final String tagName;
        final List<AssetDto> assets = new ArrayList<>();
 
        PendingRelease(int id, String description, String htmlUrl, Instant publishedAt,
                       AuthorDto author, String name, String tagName) {
            this.id = id;
            this.description = description;
            this.htmlUrl = htmlUrl;
            this.publishedAt = publishedAt;
            this.author = author;
            this.name = name;
            this.tagName = tagName;
        }
 
        ReleaseDto build() {
            return new ReleaseDto(id, description, htmlUrl, publishedAt, author, name, tagName, List.copyOf(assets));
        }
    }
}
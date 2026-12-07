package com.seer.dataaccess;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public final class SQLiteClient {

    private static final List<String> SCHEMA = List.of(
        """
        CREATE TABLE IF NOT EXISTS responses (
            -- author_name + repo_name + result_limit together identify the query.
            -- NOCASE because GitHub treats owner and repo names case-insensitively.
            id           INTEGER PRIMARY KEY AUTOINCREMENT,
            author_name  TEXT    NOT NULL COLLATE NOCASE,
            repo_name    TEXT    NOT NULL COLLATE NOCASE,
            result_limit INTEGER NOT NULL,
            fetched_at   TEXT    NOT NULL
        )
        """,
        """
        CREATE TABLE IF NOT EXISTS authors (
            id          INTEGER PRIMARY KEY,
            login_name  TEXT NOT NULL,
            avatar_url  TEXT,
            profile_url TEXT
        )
        """,
        // No response_id here any more: a release can appear in many responses
        """
        CREATE TABLE IF NOT EXISTS releases (
            id           INTEGER PRIMARY KEY,
            author_id    INTEGER NOT NULL REFERENCES authors(id),
            url          TEXT,
            html_url     TEXT    NOT NULL,
            description  TEXT,
            published_at TEXT,
            name         TEXT,
            tag_name     TEXT    NOT NULL
        )
        """,
        """
        CREATE TABLE IF NOT EXISTS assets (
            id           INTEGER PRIMARY KEY,
            release_id   INTEGER NOT NULL REFERENCES releases(id) ON DELETE CASCADE,
            download_url TEXT    NOT NULL,
            file_name    TEXT    NOT NULL,
            label        TEXT,
            content_type TEXT,
            size_bytes   INTEGER NOT NULL
        )
        """,
        """
        CREATE TABLE IF NOT EXISTS response_releases (
            response_id INTEGER NOT NULL REFERENCES responses(id) ON DELETE CASCADE,
            release_id  INTEGER NOT NULL REFERENCES releases(id)  ON DELETE CASCADE,
            PRIMARY KEY (response_id, release_id)
        )
        """,
        "CREATE INDEX IF NOT EXISTS idx_releases_author           ON releases(author_id)",
        "CREATE INDEX IF NOT EXISTS idx_assets_release            ON assets(release_id)",
        "CREATE INDEX IF NOT EXISTS idx_response_releases_release ON response_releases(release_id)",
        "CREATE INDEX IF NOT EXISTS idx_responses_query           ON responses(author_name, repo_name, result_limit, fetched_at)"
    );

    private final String url;

    /** @param path file path such as "releases.db", or ":memory:" */
    public SQLiteClient(String path) {
        // foreign_keys=on makes the driver run PRAGMA foreign_keys = ON for every connection
        this.url = "jdbc:sqlite:" + path + "?foreign_keys=on";
    }

    public Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    public void initSchema() throws SQLException {
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            for (String ddl : SCHEMA) {
                st.executeUpdate(ddl);
            }
        }
    }
}
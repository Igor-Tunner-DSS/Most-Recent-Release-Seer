package com.seer.service;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.seer.dto.AssetDto;
import com.seer.dto.AuthorDto;
import com.seer.dto.ReleaseDto;
import com.seer.dto.ResponseDto;

public class Formatter {

private static final String RESET = "\u001B[0m";
private static final String BOLD = "\u001B[1m";
private static final String DIM = "\u001B[2m";
private static final String CYAN = "\u001B[36m";
private static final String GREEN = "\u001B[32m";
private static final String YELLOW = "\u001B[33m";
private static final String BLUE = "\u001B[34m";

private static String bytesToFormattedSize(long bytes) {
    if (bytes > 1024 * 1024 * 1024) return String.format("%.2f GB", bytes / 1024.0 / 1024.0 / 1024.0);
    else if (bytes > 1024 * 1024) return String.format("%.2f MB", bytes / 1024.0 / 1024.0);
    else if (bytes > 1024) return String.format("%.2f KB", bytes / 1024.0);
    else return String.format("%d bytes", bytes);
}

private static String formatInstant(Instant instant) {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss (z)")
                                                   .withLocale(Locale.US)
                                                   .withZone(ZoneId.systemDefault());
    return formatter.format(instant);
}

public static void prettyPrintBody(ResponseDto body) {
    PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    if (body == null) {
        System.out.println(YELLOW + "No response." + RESET);
        return;
    }

    List<ReleaseDto> releases = body.releases();
    out.printf("%s%s Releases %s(%d)   %sLimit: %d   Fetched at: %s%s%n",
        BOLD, CYAN, RESET,
        releases == null ? 0 : releases.size(),
        DIM, body.limit(),
        body.fetchedAt() == null ? "unknown" : formatInstant(body.fetchedAt()),
        RESET
    );

    if (releases == null || releases.isEmpty()) {
        System.out.println(DIM + "  No releases found." + RESET);
        return;
    }

    int i = 0;
    for (ReleaseDto release : releases) {
        if (release == null) continue;
        if (i >= body.limit()) break;

        System.out.println();
        String title = release.name() == null || release.name().isBlank()
            ? (release.tagName() == null ? "Untitled release" : release.tagName())
            : release.name();

        out.printf("%s%s◆ %s%s%n", BOLD, BLUE, title, RESET);
        out.printf("  %sTag:%s %s    %sID:%s %d    %sStatus:%s %s%s%s%n",
            DIM, RESET, release.tagName() == null ? "—" : release.tagName(),
            DIM, RESET, release.id(),
            DIM, RESET,
            release.CheckStatus() ? GREEN : YELLOW,
            release.CheckStatus() ? "OK" : "CHECK",
            RESET
        );
        out.printf("  %sPublished:%s %s%n",
            DIM, RESET,
            release.publishedAt() == null ? "unknown" : formatInstant(release.publishedAt())
        );

        AuthorDto author = release.author();
        if (author != null) {
            out.printf("  %sAuthor:%s %s%n",
                DIM, RESET,
                author.loginName() == null ? "unknown" : author.loginName()
            );

            if (author.avatarUrl() != null) {
                out.printf("  %sAvatar:%s %s%n", DIM, RESET, author.avatarUrl());
            }
            if (author.profileUrl() != null) {
                out.printf("  %sProfile:%s %s%n", DIM, RESET, author.profileUrl());
            }
        }

        if (release.htmlUrl() != null) {
            out.printf("  %sRelease URL:%s %s%n", DIM, RESET, release.htmlUrl());
        }

        if (release.description() != null && !release.description().isBlank()) {
            out.printf("  %sDescription:%s%n%s%n",
                CYAN, RESET, release.description()
            );
        }

        List<AssetDto> assets = release.assets();
        if (assets == null || assets.isEmpty()) {
            out.printf("  %sAssets: none%s%n", DIM, RESET);
            continue;
        }

        out.printf("  %sAssets (%d):%s%n", BOLD, assets.size(), RESET);
        for (AssetDto asset : assets) {
            if (asset == null) continue;
            out.printf("    %s• %s%s  %s%s%s  %s%s%s%n",
                GREEN,
                asset.fileName() == null ? "unnamed" : asset.fileName(),
                RESET,
                DIM, bytesToFormattedSize(asset.sizeBytes()), RESET,
                DIM,
                asset.contentType() == null ? "unknown type" : asset.contentType(),
                RESET
            );
            if (asset.downloadUrl() != null) {
                out.printf("      %s%n", asset.downloadUrl());
            }
        }

        i++;
    }
}

}
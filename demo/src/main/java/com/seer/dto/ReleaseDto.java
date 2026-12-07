package com.seer.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReleaseDto (
    int id,
    String description,
    @JsonProperty("html_url")
    String htmlUrl,
    @JsonProperty("published_at")
    Instant publishedAt,
    AuthorDto author,
    String name,
    @JsonProperty("tag_name")
    String tagName,
    List<AssetDto> assets
) {
    public boolean CheckStatus() {
        // to be implemented
        return true;
    }
}
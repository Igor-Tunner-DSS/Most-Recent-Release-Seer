package com.seer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AuthorDto (
    int id,
    @JsonProperty("login")
    String loginName,
    @JsonProperty("avatar_url")
    String avatarUrl,
    @JsonProperty("html_url")
    String profileUrl
) {}
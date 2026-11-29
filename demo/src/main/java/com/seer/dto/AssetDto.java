package com.seer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AssetDto (
    int id,
    @JsonProperty("browser_download_url")
    String downloadUrl,
    @JsonProperty("name")
    String fileName,
    @JsonProperty("content_type")
    String contentType,
    @JsonProperty("size")
    long sizeBytes
) {}
package com.seer.dto;

import java.time.Instant;
import java.util.List;

public record ResponseDto(
    String ownerName,
    String repoName,
    List<ReleaseDto> releases,
    Instant fetchedAt,
    int limit
) {}
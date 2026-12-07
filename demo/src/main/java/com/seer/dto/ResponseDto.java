package com.seer.dto;

import java.time.Instant;
import java.util.List;

public record ResponseDto(
    List<ReleaseDto> releases,
    Instant fetchedAt,
    int limit
) {}
package com.seer.dto;

import java.time.Instant;
import java.util.List;

public record ResponseDto(
    List<ReleaseDto> body,
    Instant fetchedAt,
    int limit
) {}
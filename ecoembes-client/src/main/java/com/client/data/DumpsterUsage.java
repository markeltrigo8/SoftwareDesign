package com.client.data;

import java.time.LocalDateTime;

public record DumpsterUsage(LocalDateTime date, int numContainers, String fillLevel) {
}

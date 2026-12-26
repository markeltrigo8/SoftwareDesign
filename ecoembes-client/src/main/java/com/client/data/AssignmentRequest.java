package com.client.data;

import java.util.List;

public record AssignmentRequest(int recyclingPlantId, List<Integer> dumpsterIds) {
}

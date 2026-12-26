package com.client.data;

import java.time.LocalDate;
import java.util.List;

public record Assignment(LocalDate date, int recyclingPlantId, String employeeEmail, List<Integer> dumpstersId,
		int totalContainers, int totalDumpsters) {
}

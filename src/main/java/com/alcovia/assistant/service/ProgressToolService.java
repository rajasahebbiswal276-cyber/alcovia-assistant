
package com.alcovia.assistant.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.repository.DataStore;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Service
public class ProgressToolService {

	private final DataStore dataStore;
	private final AuthorizationService authorizationService;
	private final ObjectMapper objectMapper;

	public ProgressToolService(DataStore dataStore, AuthorizationService authorizationService,
			ObjectMapper objectMapper) {

		this.dataStore = dataStore;
		this.authorizationService = authorizationService;
		this.objectMapper = objectMapper;
	}

	public ToolResponse getProgress(String callerId, String role, String studentId, String from, String to) {

		if (isBlank(callerId) || isBlank(role) || isBlank(studentId)) {
			return ToolResponse.failure("invalid_request", "caller_id, role and student_id are required.");
		}

		if (!authorizationService.canAccessStudent(callerId, role, studentId)) {

			return ToolResponse.failure("forbidden", "You are not allowed to access this student's progress.");
		}

		try {

			LocalDate fromDate = null;
			LocalDate toDate = null;

			if (!isBlank(from)) {
				fromDate = parseDate(from);
			}

			if (!isBlank(to)) {
				toDate = parseDate(to);
			}

			if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {

				return ToolResponse.failure("invalid_request", "The from date cannot be after the to date.");
			}

			JsonNode progressData = dataStore.getData("progress_logs.json");

			if (!progressData.isArray()) {
				return ToolResponse.failure("invalid_request", "Progress data has an invalid format.");
			}

			List<JsonNode> matchingEntries = new ArrayList<>();

			for (JsonNode entry : progressData) {

				String entryStudentId = entry.path("student_id").asText();

				if (!entryStudentId.equalsIgnoreCase(studentId.trim())) {
					continue;
				}

				LocalDate entryDate = parseDate(entry.path("date").asText());

				if (fromDate != null && entryDate.isBefore(fromDate)) {
					continue;
				}

				if (toDate != null && entryDate.isAfter(toDate)) {
					continue;
				}

				matchingEntries.add(entry);
			}

			matchingEntries.sort(Comparator.comparing(entry -> parseDate(entry.path("date").asText())));

			ArrayNode result = objectMapper.createArrayNode();

			for (JsonNode entry : matchingEntries) {

				ObjectNode safeEntry = objectMapper.createObjectNode();

				safeEntry.put("log_id", entry.path("log_id").asText());

				safeEntry.put("student_id", entry.path("student_id").asText());

				safeEntry.put("date", parseDate(entry.path("date").asText()).toString());

				safeEntry.put("text", entry.path("text").asText());

				result.add(safeEntry);
			}

			return ToolResponse.success(Map.of("entries", result));

		} catch (DateTimeParseException exception) {

			return ToolResponse.failure("invalid_request", "Invalid date format. Use yyyy-MM-dd or dd/MM/yyyy.");
		}
	}

	private LocalDate parseDate(String value) {

		try {
			return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);

		} catch (DateTimeParseException exception) {

			return LocalDate.parse(value, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}


package com.alcovia.assistant.service;

import java.time.OffsetDateTime;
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
public class SessionToolService {

	private final DataStore dataStore;
	private final AuthorizationService authorizationService;
	private final ObjectMapper objectMapper;

	public SessionToolService(DataStore dataStore, AuthorizationService authorizationService,
			ObjectMapper objectMapper) {

		this.dataStore = dataStore;
		this.authorizationService = authorizationService;
		this.objectMapper = objectMapper;
	}

	public ToolResponse listSessions(String callerId, String role, String studentId, String status) {

		if (isBlank(callerId) || isBlank(role) || isBlank(studentId)) {
			return ToolResponse.failure("invalid_request", "caller_id, role and student_id are required.");
		}

		String normalizedStatus = null;

		if (!isBlank(status)) {
			normalizedStatus = status.trim().toLowerCase();

			if (!normalizedStatus.equals("upcoming") && !normalizedStatus.equals("past")) {

				return ToolResponse.failure("invalid_request", "Status must be either upcoming or past.");
			}
		}

		if (!authorizationService.canAccessStudent(callerId, role, studentId)) {

			return ToolResponse.failure("forbidden", "You are not allowed to access this student's sessions.");
		}

		try {

			JsonNode meta = dataStore.getData("meta.json");

			OffsetDateTime now = OffsetDateTime.parse(meta.path("now").asText());

			JsonNode sessionData = dataStore.getData("sessions.json");

			if (!sessionData.isArray()) {
				return ToolResponse.failure("invalid_request", "Session data has an invalid format.");
			}

			List<JsonNode> matchingSessions = new ArrayList<>();

			for (JsonNode session : sessionData) {

				String sessionStudentId = session.path("student_id").asText();

				if (!sessionStudentId.equalsIgnoreCase(studentId.trim())) {
					continue;
				}

				OffsetDateTime sessionStart = OffsetDateTime.parse(session.path("start").asText());

				boolean isUpcoming = sessionStart.isAfter(now);

				if ("upcoming".equals(normalizedStatus) && !isUpcoming) {
					continue;
				}

				if ("past".equals(normalizedStatus) && isUpcoming) {
					continue;
				}

				matchingSessions.add(session);
			}

			matchingSessions
					.sort(Comparator.comparing(session -> OffsetDateTime.parse(session.path("start").asText())));

			ArrayNode result = objectMapper.createArrayNode();

			String[] allowedFields = { "session_id", "student_id", "type", "mentor_name", "start", "duration_min",
					"status", "summary" };

			for (JsonNode session : matchingSessions) {

				ObjectNode safeSession = objectMapper.createObjectNode();

				for (String field : allowedFields) {

					JsonNode value = session.get(field);

					if (value != null) {
						safeSession.set(field, value.deepCopy());
					}
				}

				result.add(safeSession);
			}

			return ToolResponse.success(Map.of("sessions", result));

		} catch (DateTimeParseException exception) {

			return ToolResponse.failure("invalid_request",
					"A session or current date has an invalid date/time format.");
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}

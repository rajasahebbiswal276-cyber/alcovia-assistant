
package com.alcovia.assistant.service;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.repository.DataStore;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Service
public class RescheduleToolService {

	private final DataStore dataStore;
	private final AuthorizationService authorizationService;
	private final ObjectMapper objectMapper;

	public RescheduleToolService(DataStore dataStore, AuthorizationService authorizationService,
			ObjectMapper objectMapper) {

		this.dataStore = dataStore;
		this.authorizationService = authorizationService;
		this.objectMapper = objectMapper;
	}

	public ToolResponse rescheduleSession(String callerId, String role, String sessionId, String newDatetime) {

		if (isBlank(callerId) || isBlank(role) || isBlank(sessionId) || isBlank(newDatetime)) {

			return ToolResponse.failure("invalid_request",
					"caller_id, role, session_id and new_datetime are required.");
		}

		String normalizedRole = role.trim().toLowerCase();

		if (!normalizedRole.equals("teen") && !normalizedRole.equals("parent") && !normalizedRole.equals("coach")) {

			return ToolResponse.failure("forbidden", "Invalid caller role.");
		}

		OffsetDateTime requestedDateTime;

		try {
			requestedDateTime = OffsetDateTime.parse(newDatetime.trim());
		} catch (DateTimeParseException exception) {

			return ToolResponse.failure("invalid_request",
					"new_datetime must be a valid ISO-8601 datetime with timezone.");
		}

		JsonNode sessions = dataStore.getData("sessions.json");

		JsonNode selectedSession = null;

		for (JsonNode session : sessions) {

			JsonNode id = session.get("session_id");

			if (id != null && id.asText().equalsIgnoreCase(sessionId.trim())) {

				selectedSession = session;
				break;
			}
		}

		if (selectedSession == null) {

			return ToolResponse.failure("not_found", "Session not found.");
		}

		JsonNode studentNode = selectedSession.get("student_id");

		if (studentNode == null || studentNode.asText().isBlank()) {

			return ToolResponse.failure("not_found", "Student associated with this session was not found.");
		}

		String studentId = studentNode.asText();

		if (!authorizationService.canAccessStudent(callerId, normalizedRole, studentId)) {

			return ToolResponse.failure("forbidden", "You are not authorized to reschedule this session.");
		}

		JsonNode meta = dataStore.getData("meta.json");
		JsonNode nowNode = meta.get("now");

		if (nowNode == null) {

			return ToolResponse.failure("invalid_request", "Current date and time configuration is missing.");
		}

		OffsetDateTime now;

		try {
			now = OffsetDateTime.parse(nowNode.asText());
		} catch (DateTimeParseException exception) {

			return ToolResponse.failure("invalid_request", "Invalid current date and time configuration.");
		}

		if (!requestedDateTime.isAfter(now)) {

			return ToolResponse.failure("invalid_request", "A session cannot be rescheduled to a past date or time.");
		}

		JsonNode statusNode = selectedSession.get("status");

		if (statusNode == null || !statusNode.asText().equalsIgnoreCase("scheduled")) {

			return ToolResponse.failure("invalid_request", "Only scheduled sessions can be rescheduled.");
		}

		JsonNode mutableSessions = dataStore.getMutableData("sessions.json");

		for (JsonNode session : mutableSessions) {

			if (session.get("session_id") != null
					&& session.get("session_id").asText().equalsIgnoreCase(sessionId.trim())) {

				if (!(session instanceof ObjectNode)) {

					return ToolResponse.failure("invalid_request", "Session data cannot be updated.");
				}

				((ObjectNode) session).put("start", requestedDateTime.toString());

				ObjectNode result = objectMapper.createObjectNode();

				result.set("session", createSafeSession(session));

				return ToolResponse.success(result);
			}
		}

		return ToolResponse.failure("not_found", "Session not found.");
	}

	private ObjectNode createSafeSession(JsonNode session) {

		ObjectNode safeSession = objectMapper.createObjectNode();

		safeSession.put("session_id", session.path("session_id").asText());

		safeSession.put("student_id", session.path("student_id").asText());

		safeSession.put("type", session.path("type").asText());

		safeSession.put("mentor_name", session.path("mentor_name").asText());

		safeSession.put("start", session.path("start").asText());

		safeSession.put("duration_min", session.path("duration_min").asInt());

		safeSession.put("status", session.path("status").asText());

		JsonNode summary = session.get("summary");

		if (summary == null || summary.isNull()) {
			safeSession.putNull("summary");
		} else {
			safeSession.put("summary", summary.asText());
		}

		return safeSession;
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}

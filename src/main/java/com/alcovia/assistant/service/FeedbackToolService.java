
package com.alcovia.assistant.service;

import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.repository.DataStore;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Service
public class FeedbackToolService {

	private final DataStore dataStore;
	private final AuthorizationService authorizationService;
	private final ActionLogService actionLogService;
	private final ObjectMapper objectMapper;

	public FeedbackToolService(DataStore dataStore, AuthorizationService authorizationService,
			ActionLogService actionLogService, ObjectMapper objectMapper) {

		this.dataStore = dataStore;
		this.authorizationService = authorizationService;
		this.actionLogService = actionLogService;
		this.objectMapper = objectMapper;
	}

	public synchronized ToolResponse logFeedback(String callerId, String role, String studentId, String feedbackText) {

		// Validate required fields.
		if (isBlank(callerId) || isBlank(role) || isBlank(studentId) || isBlank(feedbackText)) {

			return ToolResponse.failure("invalid_request",
					"Caller ID, role, student ID, and feedback text are required.");
		}

		// Validate role.
		if (!role.equalsIgnoreCase("teen") && !role.equalsIgnoreCase("parent") && !role.equalsIgnoreCase("coach")) {

			return ToolResponse.failure("invalid_request", "Role must be teen, parent, or coach.");
		}

		// Verify that the caller can access this student.
		if (!authorizationService.canAccessStudent(callerId, role, studentId)) {

			return ToolResponse.failure("forbidden", "You are not authorized to submit feedback for this student.");
		}

		// Verify that the student exists.
		JsonNode students = dataStore.getData("students.json");

		JsonNode student = AuthorizationService.findById(students, "student_id", studentId);

		if (student == null) {
			return ToolResponse.failure("not_found", "Student not found.");
		}

		// Read the authoritative current time.
		JsonNode meta = dataStore.getData("meta.json");

		String loggedAt = meta.path("now").asText();

		if (isBlank(loggedAt)) {
			return ToolResponse.failure("invalid_request", "Application date and time configuration is missing.");
		}

		// Generate a unique feedback ID.
		ObjectNode mutableMeta = (ObjectNode) dataStore.getMutableData("meta.json");

		int nextNumber = mutableMeta.path("next_feedback_number").asInt(1);

		String feedbackId = String.format("FB-%04d", nextNumber);

		mutableMeta.put("next_feedback_number", nextNumber + 1);

		// Prepare the response.
		ObjectNode feedback = objectMapper.createObjectNode();

		feedback.put("feedback_id", feedbackId);
		feedback.put("student_id", studentId);

		ObjectNode responseData = objectMapper.createObjectNode();

		responseData.set("feedback", feedback);

		// Record the successful action.
		ObjectNode details = objectMapper.createObjectNode();

		details.put("feedback_id", feedbackId);
		details.put("student_id", studentId);
		details.put("text", feedbackText);

		actionLogService.logAction("log_feedback", callerId, role, loggedAt, details);

		return ToolResponse.success(responseData);
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}

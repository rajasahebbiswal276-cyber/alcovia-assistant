
package com.alcovia.assistant.service;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.repository.DataStore;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Service
public class EscalationToolService {

	private final DataStore dataStore;
	private final AuthorizationService authorizationService;
	private final ActionLogService actionLogService;
	private final ObjectMapper objectMapper;

	public EscalationToolService(DataStore dataStore, AuthorizationService authorizationService,
			ActionLogService actionLogService, ObjectMapper objectMapper) {

		this.dataStore = dataStore;
		this.authorizationService = authorizationService;
		this.actionLogService = actionLogService;
		this.objectMapper = objectMapper;
	}

	public synchronized ToolResponse escalateToCoach(String callerId, String role, String studentId, String reason,
			String summary) {

		if (isBlank(callerId) || isBlank(role) || isBlank(studentId) || isBlank(reason) || isBlank(summary)) {

			return ToolResponse.failure("invalid_request",
					"caller_id, role, student_id, reason and summary are required.");
		}

		String normalizedRole = role.trim().toLowerCase();

		if (!normalizedRole.equals("teen") && !normalizedRole.equals("parent") && !normalizedRole.equals("coach")) {

			return ToolResponse.failure("forbidden", "Invalid caller role.");
		}

		if (!authorizationService.canAccessStudent(callerId, normalizedRole, studentId)) {

			return ToolResponse.failure("forbidden", "You are not authorized to escalate this student.");
		}

		JsonNode students = dataStore.getData("students.json");

		JsonNode student = authorizationService.findById(students, "student_id", studentId);

		if (student == null) {
			return ToolResponse.failure("not_found", "Student not found.");
		}

		String coachId = student.path("coach_id").asText();

		if (isBlank(coachId)) {
			return ToolResponse.failure("not_found", "No coach is assigned to this student.");
		}

		JsonNode coaches = dataStore.getData("coaches.json");

		JsonNode coach = authorizationService.findById(coaches, "coach_id", coachId);

		if (coach == null) {
			return ToolResponse.failure("not_found", "Assigned coach was not found.");
		}

		String normalizedReason = reason.trim().toLowerCase();

		if (!normalizedReason.matches("[a-z_]+")) {
			return ToolResponse.failure("invalid_request", "reason must contain a valid reason identifier.");
		}

		JsonNode meta = dataStore.getData("meta.json");
		String loggedAt = meta.path("now").asText();

		if (isBlank(loggedAt)) {
			return ToolResponse.failure("invalid_request", "Current date and time configuration is missing.");
		}

		String taskId = generateTaskId();

		ObjectNode task = objectMapper.createObjectNode();

		task.put("task_id", taskId);
		task.put("student_id", studentId.trim());
		task.put("coach_id", coachId);
		task.put("reason", normalizedReason);

		ObjectNode result = objectMapper.createObjectNode();
		result.set("task", task);

		ObjectNode details = objectMapper.createObjectNode();

		details.put("task_id", taskId);
		details.put("student_id", studentId.trim());
		details.put("coach_id", coachId);
		details.put("reason", normalizedReason);
		details.put("summary", summary.trim());

		actionLogService.logAction("escalate_to_coach", callerId.trim(), normalizedRole, loggedAt, details);

		return ToolResponse.success(result);
	}

	private synchronized String generateTaskId() {

		long nextNumber = 1;

		JsonNode meta = dataStore.getData("meta.json");

		JsonNode counter = meta.get("next_task_number");

		if (counter != null && counter.canConvertToLong()) {
			nextNumber = counter.asLong();
		}

		ObjectNode mutableMeta = (ObjectNode) dataStore.getMutableData("meta.json");

		mutableMeta.put("next_task_number", nextNumber + 1);

		return String.format("T-%04d", nextNumber);
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}

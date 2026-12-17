
package com.alcovia.assistant.service;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.repository.DataStore;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Service
public class StudentToolService {

	private final DataStore dataStore;
	private final AuthorizationService authorizationService;
	private final ObjectMapper objectMapper;

	public StudentToolService(DataStore dataStore, AuthorizationService authorizationService,
			ObjectMapper objectMapper) {

		this.dataStore = dataStore;
		this.authorizationService = authorizationService;
		this.objectMapper = objectMapper;
	}

	public ToolResponse listStudents(String callerId, String role, String name) {

		if (isBlank(callerId)) {
			return ToolResponse.failure("invalid_request", "Caller ID is required.");
		}

		if (isBlank(role)) {
			return ToolResponse.failure("invalid_request", "Role is required.");
		}

		if (!isValidRole(role)) {
			return ToolResponse.failure("invalid_request", "The supplied role is not permitted.");
		}

		JsonNode students = dataStore.getData("students.json");

		if (students == null || !students.isArray()) {
			return ToolResponse.failure("not_found", "Student data is unavailable.");
		}

		ArrayNode result = objectMapper.createArrayNode();

		for (JsonNode student : students) {

			String studentId = student.path("student_id").asString("");

			String studentName = student.path("name").asString("");

			if (!isBlank(name) && !studentName.toLowerCase().contains(name.trim().toLowerCase())) {
				continue;
			}

			boolean authorized = authorizationService.canAccessStudent(callerId, role, studentId);

			if (!authorized) {
				continue;
			}

			ObjectNode safeStudent = objectMapper.createObjectNode();

			safeStudent.put("student_id", studentId);
			safeStudent.put("name", studentName);
			safeStudent.set("grade", student.get("grade"));
			safeStudent.set("coach_id", student.get("coach_id"));
			safeStudent.set("status", student.get("status"));

			result.add(safeStudent);
		}

		ObjectNode response = objectMapper.createObjectNode();
		response.set("students", result);

		return ToolResponse.success(response);
	}

	private boolean isValidRole(String role) {
		return "teen".equalsIgnoreCase(role) || "parent".equalsIgnoreCase(role) || "coach".equalsIgnoreCase(role);
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}

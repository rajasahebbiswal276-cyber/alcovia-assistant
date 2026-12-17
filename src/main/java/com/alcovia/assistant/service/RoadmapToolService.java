
package com.alcovia.assistant.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.repository.DataStore;

import tools.jackson.databind.JsonNode;

@Service
public class RoadmapToolService {

	private final DataStore dataStore;
	private final AuthorizationService authorizationService;

	public RoadmapToolService(DataStore dataStore, AuthorizationService authorizationService) {

		this.dataStore = dataStore;
		this.authorizationService = authorizationService;
	}

	public ToolResponse getRoadmap(String callerId, String role, String studentId) {

		if (isBlank(callerId) || isBlank(role) || isBlank(studentId)) {
			return ToolResponse.failure("invalid_request", "caller_id, role and student_id are required.");
		}

		if (!authorizationService.canAccessStudent(callerId, role, studentId)) {

			return ToolResponse.failure("forbidden", "You are not allowed to access this student's roadmap.");
		}

		JsonNode roadmaps = dataStore.getData("roadmaps.json");

		if (!roadmaps.isArray()) {
			return ToolResponse.failure("invalid_request", "Roadmap data has an invalid format.");
		}

		for (JsonNode roadmap : roadmaps) {

			JsonNode roadmapStudentId = roadmap.get("student_id");

			if (roadmapStudentId == null || !roadmapStudentId.asText().equalsIgnoreCase(studentId.trim())) {
				continue;
			}

			Map<String, Object> data = new LinkedHashMap<>();

			data.put("student_id", roadmap.path("student_id").asText());
			data.put("updated_at", roadmap.path("updated_at").asText());
			data.put("goals", roadmap.path("goals"));

			return ToolResponse.success(data);
		}

		return ToolResponse.failure("not_found", "No roadmap was found for this student.");
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}

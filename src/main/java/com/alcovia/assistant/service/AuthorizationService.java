
package com.alcovia.assistant.service;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.repository.DataStore;

import tools.jackson.databind.JsonNode;

@Service
public class AuthorizationService {

	private final DataStore dataStore;

	public AuthorizationService(DataStore dataStore) {
		this.dataStore = dataStore;
	}

	public boolean isValidRole(String role) {

		return "teen".equalsIgnoreCase(role) || "parent".equalsIgnoreCase(role) || "coach".equalsIgnoreCase(role);
	}

	public boolean canAccessStudent(String callerId, String role, String studentId) {

		if (isBlank(callerId) || isBlank(role) || isBlank(studentId) || !isValidRole(role)) {
			return false;
		}

		JsonNode students = dataStore.getData("students.json");

		JsonNode student = findById(students, "student_id", studentId);

		if (student == null) {
			return false;
		}

		if ("teen".equalsIgnoreCase(role)) {
			return student.path("student_id").asString("").equalsIgnoreCase(callerId);
		}

		if ("parent".equalsIgnoreCase(role)) {

			JsonNode parents = dataStore.getData("parents.json");

			JsonNode parent = findById(parents, "parent_id", callerId);

			if (parent == null) {
				return false;
			}

			boolean parentHasStudent = containsId(parent.path("student_ids"), studentId);

			boolean studentHasParent = containsId(student.path("parent_ids"), callerId);

			return parentHasStudent && studentHasParent;
		}

		if ("coach".equalsIgnoreCase(role)) {

			JsonNode coaches = dataStore.getData("coaches.json");

			JsonNode coach = findById(coaches, "coach_id", callerId);

			if (coach == null) {
				return false;
			}

			String assignedCoachId = student.path("coach_id").asString("");

			boolean assigned = assignedCoachId.equalsIgnoreCase(callerId);

			boolean coachHasStudent = containsId(coach.path("student_ids"), studentId);

			return assigned && coachHasStudent;
		}

		return false;
	}

	public static JsonNode findById(JsonNode array, String fieldName, String expectedId) {

		if (array == null || !array.isArray() || isBlank(expectedId)) {
			return null;
		}

		for (JsonNode item : array) {

			String actualId = item.path(fieldName).asString("");

			if (actualId.equalsIgnoreCase(expectedId)) {
				return item;
			}
		}

		return null;
	}

	public boolean containsId(JsonNode array, String expectedId) {

		if (array == null || !array.isArray()) {
			return false;
		}

		for (JsonNode item : array) {

			if (item.asString("").equalsIgnoreCase(expectedId)) {
				return true;
			}
		}

		return false;
	}

	public static boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}
}

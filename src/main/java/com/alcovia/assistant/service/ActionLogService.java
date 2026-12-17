
package com.alcovia.assistant.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

import org.springframework.stereotype.Service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Service
public class ActionLogService {

	private final ObjectMapper objectMapper;

	private final Path logFile = Path.of("actions_log.jsonl");

	public ActionLogService(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	public synchronized void logAction(String action, String callerId, String role, String loggedAt,
			ObjectNode details) {

		try {
			ObjectNode logEntry = objectMapper.createObjectNode();

			logEntry.put("action", action);
			logEntry.put("caller_id", callerId);
			logEntry.put("role", role);
			logEntry.put("logged_at", loggedAt);
			logEntry.set("details", details);

			String jsonLine = objectMapper.writeValueAsString(logEntry) + System.lineSeparator();

			Files.writeString(logFile, jsonLine, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
					StandardOpenOption.APPEND);

		} catch (IOException exception) {
			throw new IllegalStateException("Unable to write action log.", exception);
		}
	}

	public synchronized long countMonthlyReschedules(String studentId, String yearMonth) {

		if (!Files.exists(logFile)) {
			return 0;
		}

		try {
			List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);

			long count = 0;

			for (String line : lines) {

				if (line.isBlank()) {
					continue;
				}

				JsonNode entry = objectMapper.readTree(line);

				if (!"reschedule_session".equals(entry.path("action").asText())) {
					continue;
				}

				if (!entry.path("logged_at").asText().startsWith(yearMonth)) {
					continue;
				}

				String loggedStudentId = entry.path("details").path("student_id").asText();

				if (loggedStudentId.equalsIgnoreCase(studentId)) {
					count++;
				}
			}

			return count;

		} catch (IOException exception) {
			throw new IllegalStateException("Unable to read action log.", exception);
		}
	}

	public synchronized void clearLog() {

		try {
			Files.writeString(logFile, "", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
					StandardOpenOption.TRUNCATE_EXISTING);

		} catch (IOException exception) {
			throw new IllegalStateException("Unable to clear action log.", exception);
		}
	}
}

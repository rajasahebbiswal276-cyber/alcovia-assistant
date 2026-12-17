package com.alcovia.assistant.repository;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class DataStore {

	private final ObjectMapper objectMapper;

	private final Map<String, JsonNode> originalData = new LinkedHashMap<>();
	private final Map<String, JsonNode> currentData = new LinkedHashMap<>();

	private final String[] fileNames = { "students.json", "parents.json", "coaches.json", "roadmaps.json",
			"sessions.json", "progress_logs.json", "faqs.json", "meta.json", "sample_calls.json" };

	public DataStore(ObjectMapper objectMapper) {
		this.objectMapper = objectMapper;
	}

	@PostConstruct
	public void loadData() {

		try {
			for (String fileName : fileNames) {

				ClassPathResource resource = new ClassPathResource("data/" + fileName);

				JsonNode jsonData = objectMapper.readTree(resource.getInputStream());

				originalData.put(fileName, jsonData.deepCopy());
				currentData.put(fileName, jsonData.deepCopy());

				System.out.println("Loaded: " + fileName);
			}

			System.out.println("All Alcovia JSON files loaded successfully.");

		} catch (IOException exception) {
			throw new IllegalStateException("Unable to load Alcovia JSON data files.", exception);
		}
	}

	public synchronized JsonNode getData(String fileName) {

		JsonNode data = currentData.get(fileName);

		if (data == null) {
			throw new IllegalArgumentException("Unknown data file: " + fileName);
		}

		return data.deepCopy();
	}

	public synchronized JsonNode getMutableData(String fileName) {

		JsonNode data = currentData.get(fileName);

		if (data == null) {
			throw new IllegalArgumentException("Unknown data file: " + fileName);
		}

		return data;
	}

	public synchronized void resetData() {

		currentData.clear();

		for (Map.Entry<String, JsonNode> entry : originalData.entrySet()) {
			currentData.put(entry.getKey(), entry.getValue().deepCopy());
		}

		System.out.println("Alcovia data has been reset.");
	}
}

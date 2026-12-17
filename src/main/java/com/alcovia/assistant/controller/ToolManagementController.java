
package com.alcovia.assistant.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alcovia.assistant.repository.DataStore;
import com.alcovia.assistant.service.ActionLogService;

@RestController
@RequestMapping
public class ToolManagementController {

	private final DataStore dataStore;
	private final ActionLogService actionLogService;

	public ToolManagementController(DataStore dataStore, ActionLogService actionLogService) {

		this.dataStore = dataStore;
		this.actionLogService = actionLogService;
	}

	// POST /reset
	// Restores original dataset and clears action history.

	@PostMapping("/reset")
	public Map<String, Object> resetData() {

		dataStore.resetData();
		actionLogService.clearLog();

		Map<String, Object> data = new LinkedHashMap<>();
		data.put("message", "Alcovia data has been reset.");

		Map<String, Object> response = new LinkedHashMap<>();
		response.put("ok", true);
		response.put("data", data);

		return response;
	}

	private Map<String, Object> createTool(String name, String description, Map<String, Object> parameters) {

		Map<String, Object> tool = new LinkedHashMap<>();

		tool.put("name", name);
		tool.put("description", description);
		tool.put("parameters", parameters);

		return tool;
	}

	private Map<String, Object> schema(Map<String, Object> properties, List<String> required) {

		Map<String, Object> schema = new LinkedHashMap<>();

		schema.put("type", "object");
		schema.put("properties", properties);
		schema.put("required", required);
		schema.put("additionalProperties", false);

		return schema;
	}

	private Map<String, Object> property(String type, String description) {

		Map<String, Object> property = new LinkedHashMap<>();

		property.put("type", type);
		property.put("description", description);

		return property;
	}
}

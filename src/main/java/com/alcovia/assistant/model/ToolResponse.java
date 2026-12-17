
package com.alcovia.assistant.model;

import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ToolResponse {

	private boolean ok;
	private Object data;
	private Map<String, String> error;

	public ToolResponse() {
	}

	public static ToolResponse success(Object data) {
		ToolResponse response = new ToolResponse();
		response.ok = true;
		response.data = data;
		return response;
	}

	public static ToolResponse failure(String code, String message) {
		ToolResponse response = new ToolResponse();
		response.ok = false;

		Map<String, String> errorDetails = new LinkedHashMap<>();
		errorDetails.put("code", code);
		errorDetails.put("message", message);

		response.error = errorDetails;
		return response;
	}

	public boolean isOk() {
		return ok;
	}

	public Object getData() {
		return data;
	}

	public Map<String, String> getError() {
		return error;
	}
}


package com.alcovia.assistant.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alcovia.assistant.model.ToolRequest;
import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.service.AuthorizationService;
import com.alcovia.assistant.service.StudentToolService;
import com.alcovia.assistant.service.RoadmapToolService;
import com.alcovia.assistant.service.SessionToolService;
import com.alcovia.assistant.service.ProgressToolService;
import com.alcovia.assistant.service.FaqToolService;
import com.alcovia.assistant.service.RescheduleToolService;
import com.alcovia.assistant.service.EscalationToolService;
import com.alcovia.assistant.service.FeedbackToolService;

@RestController
@RequestMapping("/tools")
public class ToolController {

	private final AuthorizationService authorizationService;
	private final StudentToolService studentToolService;
	private final RoadmapToolService roadmapToolService;
	private final SessionToolService sessionToolService;
	private final ProgressToolService progressToolService;
	private final FaqToolService faqToolService;
	private final RescheduleToolService rescheduleToolService;
	private final EscalationToolService escalationToolService;
	private final FeedbackToolService feedbackToolService;

	public ToolController(AuthorizationService authorizationService, StudentToolService studentToolService,
			RoadmapToolService roadmapToolService, SessionToolService sessionToolService,
			ProgressToolService progressToolService, FaqToolService faqToolService,
			RescheduleToolService rescheduleToolService, EscalationToolService escalationToolService,
			FeedbackToolService feedbackToolService) {

		this.authorizationService = authorizationService;
		this.studentToolService = studentToolService;
		this.roadmapToolService = roadmapToolService;
		this.sessionToolService = sessionToolService;
		this.progressToolService = progressToolService;
		this.faqToolService = faqToolService;
		this.rescheduleToolService = rescheduleToolService;
		this.escalationToolService = escalationToolService;
		this.feedbackToolService = feedbackToolService;
	}

	@PostMapping("/{toolName}")
	public ResponseEntity<ToolResponse> execute(@PathVariable String toolName,
			@RequestBody(required = false) ToolRequest request) {

		if (request == null) {
			return buildResponse(ToolResponse.failure("invalid_request", "Request body is required."));
		}

		String callerId = request.getCaller_id();
		String role = request.getRole();

		if (isBlank(callerId)) {
			return buildResponse(ToolResponse.failure("invalid_request", "Caller ID is required."));
		}

		if (isBlank(role)) {
			return buildResponse(ToolResponse.failure("invalid_request", "Role is required."));
		}

		if (!authorizationService.isValidRole(role)) {
			return buildResponse(ToolResponse.failure("invalid_request", "The supplied role is not permitted."));
		}

		Map<String, Object> args = request.getArgs();

		if (args == null) {
			args = Map.of();
		}

		ToolResponse result;

		try {
			switch (toolName) {

			case "list_students":
				result = studentToolService.listStudents(callerId, role, getString(args, "name"));
				break;

			case "get_roadmap":
				result = roadmapToolService.getRoadmap(callerId, role, getString(args, "student_id"));
				break;

			case "list_sessions":
				result = sessionToolService.listSessions(callerId, role, getString(args, "student_id"),
						getString(args, "status"));
				break;

			case "get_progress":
				result = progressToolService.getProgress(callerId, role, getString(args, "student_id"),
						getString(args, "from"), getString(args, "to"));
				break;

			case "search_faqs":
				result = faqToolService.searchFaqs(callerId, role, getString(args, "query"));
				break;

			case "reschedule_session":
				result = rescheduleToolService.rescheduleSession(callerId, role, getString(args, "session_id"),
						getString(args, "new_datetime"));
				break;

			case "escalate_to_coach":
				result = escalationToolService.escalateToCoach(callerId, role, getString(args, "student_id"),
						getString(args, "reason"), getString(args, "summary"));
				break;

			case "log_feedback":
				result = feedbackToolService.logFeedback(callerId, role, getString(args, "student_id"),
						getString(args, "text"));
				break;

			default:
				result = ToolResponse.failure("not_found", "Unknown tool: " + toolName);
				break;
			}

		} catch (Exception exception) {

			result = ToolResponse.failure("invalid_request", "The request could not be processed.");
		}

		return buildResponse(result);
	}

	private String getString(Map<String, Object> args, String key) {

		Object value = args.get(key);

		if (value == null) {
			return null;
		}

		if (!(value instanceof String)) {
			return null;
		}

		return (String) value;
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}

	private ResponseEntity<ToolResponse> buildResponse(ToolResponse response) {

		if (response.isOk()) {
			return ResponseEntity.ok(response);
		}

		String code = response.getError().get("code");

		HttpStatus status;

		switch (code) {

		case "forbidden":
			status = HttpStatus.FORBIDDEN;
			break;

		case "not_found":
			status = HttpStatus.NOT_FOUND;
			break;

		case "needs_clarification":
			status = HttpStatus.BAD_REQUEST;
			break;

		default:
			status = HttpStatus.BAD_REQUEST;
			break;
		}

		return ResponseEntity.status(status).body(response);
	}
}

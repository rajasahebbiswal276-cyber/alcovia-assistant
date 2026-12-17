
package com.alcovia.assistant.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tools")
public class ToolCatalogController {

	@GetMapping
	public Map<String, Object> getTools() {

		List<Map<String, Object>> tools = List.of(

				Map.of("name", "list_students", "description",
						"List the students that the authenticated caller is permitted to access. "
								+ "Optionally filter by a student's name. Never return students outside "
								+ "the caller's authorization.",
						"parameters",
						schema(Map.of("name",
								stringProperty("Optional student name or partial name to filter the results.")),
								List.of())),

				// 2. GET ROADMAP
				Map.of("name", "get_roadmap", "description",
						"Retrieve the goals and milestones in a student's roadmap. "
								+ "The caller must be the student, a linked parent, or the student's "
								+ "assigned coach. Do not guess if the roadmap does not exist.",
						"parameters",
						schema(Map.of("student_id",
								stringProperty("Unique ID of the student whose roadmap is requested.")),
								List.of("student_id"))),

				Map.of("name", "list_sessions", "description",
						"List a student's past or upcoming sessions. The caller must be "
								+ "authorized to access that student. Omit status to retrieve all "
								+ "sessions. Upcoming and past are determined using the dataset's "
								+ "configured current time.",
						"parameters",
						schema(Map.of("student_id", stringProperty("Unique ID of the student."), "status",
								Map.of("type", "string", "description",
										"Optional session filter. Use upcoming for future sessions "
												+ "or past for sessions that have already started.",
										"enum", List.of("upcoming", "past"))),
								List.of("student_id"))),

				Map.of("name", "get_progress", "description",
						"Retrieve a student's progress log entries. The caller must be "
								+ "authorized to access the student. Optional from and to dates "
								+ "filter entries inclusively. Dates use YYYY-MM-DD format.",
						"parameters",
						schema(Map.of("student_id", stringProperty("Unique ID of the student."), "from",
								dateProperty("Optional start date for the progress entries, inclusive."), "to",
								dateProperty("Optional end date for the progress entries, inclusive.")),
								List.of("student_id"))),

				Map.of("name", "search_faqs", "description",
						"Search the program FAQs for information relevant to the caller's "
								+ "question. Only return FAQs visible to the caller's role. Prefer "
								+ "the latest updated answer when older entries conflict. Do not "
								+ "invent answers when no relevant FAQ is found.",
						"parameters",
						schema(Map.of("query", stringProperty("The question or topic to search for in the FAQs.")),
								List.of("query"))),

				Map.of("name", "reschedule_session", "description",
						"Reschedule an existing eligible session to a new date and time. "
								+ "The caller must be authorized for the session's student. The "
								+ "new_datetime must be an ISO 8601 date-time with timezone offset. "
								+ "The tool enforces scheduling policies and refuses invalid changes. "
								+ "A successful change is recorded and visible in later session queries.",
						"parameters",
						schema(Map.of("session_id", stringProperty("Unique ID of the session to reschedule."),
								"new_datetime",
								Map.of("type", "string", "format", "date-time", "description",
										"New session date and time in ISO 8601 format, including "
												+ "the timezone offset, for example " + "2026-12-28T17:30:00+05:30.")),
								List.of("session_id", "new_datetime"))),

				Map.of("name", "escalate_to_coach", "description",
						"Create an escalation task for the assigned coach of a student. "
								+ "The caller must be authorized to access that student. Provide "
								+ "a clear reason and summary. This records a task; it does not "
								+ "send a message or notify anyone.",
						"parameters", schema(
								Map.of("student_id",
										stringProperty("Unique ID of the student whose coach should receive the task."),
										"reason",
										stringProperty("Short reason code describing why the issue is being escalated, "
												+ "for example mentor_change."),
										"summary",
										stringProperty("Clear summary of the issue or request for the coach.")),
								List.of("student_id", "reason", "summary"))),

				Map.of("name", "log_feedback", "description",
						"Record feedback or a complaint from an authorized caller about a "
								+ "student's program experience. The caller must be authorized for "
								+ "that student. This records feedback; it does not send a message "
								+ "or notify anyone.",
						"parameters",
						schema(Map.of("student_id",
								stringProperty("Unique ID of the student associated with the feedback."), "text",
								stringProperty("The feedback or complaint text to record.")),
								List.of("student_id", "text"))));

		return Map.of("tools", tools);
	}

	private Map<String, Object> schema(Map<String, Object> properties, List<String> required) {

		return Map.of("type", "object", "properties", properties, "required", required, "additionalProperties", false);
	}

	private Map<String, Object> stringProperty(String description) {

		return Map.of("type", "string", "description", description);
	}

	private Map<String, Object> dateProperty(String description) {

		return Map.of("type", "string", "format", "date", "description", description);
	}
}

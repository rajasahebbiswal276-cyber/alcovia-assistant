
package com.alcovia.assistant.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.alcovia.assistant.repository.DataStore;
import com.alcovia.assistant.service.ActionLogService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ToolApiIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private DataStore dataStore;

	@Autowired
	private ActionLogService actionLogService;

	@BeforeEach
	void resetTestData() {
		dataStore.resetData();
		actionLogService.clearLog();
	}

	// APPLICATION TEST

	@Test
	void applicationShouldStart() {
		assertTrue(mockMvc != null);
	}

	// TOOL 1: LIST STUDENTS

	@Test
	void listStudentsShouldReturnSuccess() throws Exception {

		String request = """
				{
				    "caller_id": "P004",
				    "role": "parent",
				    "args": {}
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/list_students").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode students = response.path("data").path("students");

		assertEquals(2, students.size());
		assertEquals("ST005", students.get(0).path("student_id").asText());
		assertEquals("ST006", students.get(1).path("student_id").asText());
	}

	// TOOL 2: GET ROADMAP

	@Test
	void getRoadmapShouldReturnSuccessForOwnStudent() throws Exception {

		String request = """
				{
				    "caller_id": "ST001",
				    "role": "teen",
				    "args": {
				        "student_id": "ST001"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/get_roadmap").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode roadmap = response.path("data");

		assertEquals("ST001", roadmap.path("student_id").asText());
		assertTrue(roadmap.path("goals").isArray());
		assertTrue(roadmap.path("goals").size() > 0);
	}

	@Test
	void teenShouldNotAccessAnotherStudentsRoadmap() throws Exception {

		String request = """
				{
				    "caller_id": "ST001",
				    "role": "teen",
				    "args": {
				        "student_id": "ST002"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/get_roadmap").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isForbidden()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("forbidden", response.path("error").path("code").asText());
	}

	// TOOL 3: LIST SESSIONS

	@Test
	void listUpcomingSessionsShouldReturnSuccess() throws Exception {

		String request = """
				{
				    "caller_id": "ST001",
				    "role": "teen",
				    "args": {
				        "student_id": "ST001",
				        "status": "upcoming"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/list_sessions").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode sessions = response.path("data").path("sessions");

		assertTrue(sessions.isArray());
		assertTrue(sessions.size() >= 2);

		assertEquals("S001", sessions.get(0).path("session_id").asText());
		assertEquals("S016", sessions.get(1).path("session_id").asText());

		assertTrue(sessions.get(0).path("start").asText().compareTo(sessions.get(1).path("start").asText()) < 0);

		assertFalse(sessions.get(0).has("internal_note"));
	}

	@Test
	void teenShouldNotAccessAnotherStudentsSessions() throws Exception {

		String request = """
				{
				    "caller_id": "ST001",
				    "role": "teen",
				    "args": {
				        "student_id": "ST002",
				        "status": "upcoming"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/list_sessions").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isForbidden()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("forbidden", response.path("error").path("code").asText());
	}

	// TOOL 4: GET PROGRESS

	@Test
	void getProgressShouldReturnFilteredEntries() throws Exception {

		String request = """
				{
				    "caller_id": "P012",
				    "role": "parent",
				    "args": {
				        "student_id": "ST012",
				        "from": "2026-11-01",
				        "to": "2026-12-21"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/get_progress").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode entries = response.path("data").path("entries");

		assertEquals(4, entries.size());

		assertEquals("L045", entries.get(0).path("log_id").asText());
		assertEquals("L046", entries.get(1).path("log_id").asText());
		assertEquals("L047", entries.get(2).path("log_id").asText());
		assertEquals("L048", entries.get(3).path("log_id").asText());

		assertEquals("2026-11-06", entries.get(0).path("date").asText());
		assertEquals("2026-12-17", entries.get(3).path("date").asText());
	}

	@Test
	void parentShouldNotAccessAnotherParentsStudentsProgress() throws Exception {

		String request = """
				{
				    "caller_id": "P001",
				    "role": "parent",
				    "args": {
				        "student_id": "ST012"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/get_progress").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isForbidden()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("forbidden", response.path("error").path("code").asText());
	}

	// TOOL 5: SEARCH FAQS

	@Test
	void searchFaqShouldReturnRelevantAnswer() throws Exception {

		String request = """
				{
				    "caller_id": "ST004",
				    "role": "teen",
				    "args": {
				        "query": "how long is a mentor session"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/search_faqs").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode faqs = response.path("data").path("faqs");

		assertTrue(faqs.size() > 0);
		assertEquals("F004", faqs.get(0).path("faq_id").asText());
		assertTrue(faqs.get(0).path("answer").asText().contains("45 minutes"));
	}

	@Test
	void teenShouldNotSeeInternalFaqs() throws Exception {

		String request = """
				{
				    "caller_id": "ST004",
				    "role": "teen",
				    "args": {
				        "query": "internal"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/search_faqs").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		JsonNode faqs = response.path("data").path("faqs");

		for (JsonNode faq : faqs) {
			assertFalse("internal".equalsIgnoreCase(faq.path("audience").asText()));
		}
	}

	@Test
	void coachShouldBeAbleToSearchInternalFaqs() throws Exception {

		String request = """
				{
				    "caller_id": "C01",
				    "role": "coach",
				    "args": {
				        "query": "internal"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/search_faqs").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());
	}

	@Test
	void searchFaqShouldRejectEmptyQuery() throws Exception {

		String request = """
				{
				    "caller_id": "ST004",
				    "role": "teen",
				    "args": {
				        "query": ""
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/search_faqs").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isBadRequest()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("invalid_request", response.path("error").path("code").asText());
	}

	// TOOL 6: RESCHEDULE SESSION

	@Test
	void rescheduleSessionShouldReturnUpdatedSession() throws Exception {

		String request = """
				{
				    "caller_id": "P014",
				    "role": "parent",
				    "args": {
				        "session_id": "S005",
				        "new_datetime": "2026-12-28T17:30:00+05:30"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/reschedule_session").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode session = response.path("data").path("session");

		assertEquals("S005", session.path("session_id").asText());

		assertEquals(OffsetDateTime.parse("2026-12-28T17:30:00+05:30"),
				OffsetDateTime.parse(session.path("start").asText()));
	}

	@Test
	void rescheduleSessionShouldRejectInvalidDate() throws Exception {

		String request = """
				{
				    "caller_id": "P014",
				    "role": "parent",
				    "args": {
				        "session_id": "S005",
				        "new_datetime": "invalid-date"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/reschedule_session").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isBadRequest()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("invalid_request", response.path("error").path("code").asText());
	}

	@Test
	void parentShouldNotRescheduleAnotherParentsSession() throws Exception {

		String request = """
				{
				    "caller_id": "P001",
				    "role": "parent",
				    "args": {
				        "session_id": "S005",
				        "new_datetime": "2026-12-28T17:30:00+05:30"
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/reschedule_session").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isForbidden()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("forbidden", response.path("error").path("code").asText());
	}

	// TOOL 7: ESCALATE TO COACH

	@Test
	void escalateToCoachShouldReturnSuccess() throws Exception {

		String request = """
				{
				    "caller_id": "P009",
				    "role": "parent",
				    "args": {
				        "student_id": "ST009",
				        "reason": "mentor_change",
				        "summary": "Parent requested a mentor change for the student."
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/escalate_to_coach").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode task = response.path("data").path("task");

		assertEquals("T-0001", task.path("task_id").asText());
		assertEquals("ST009", task.path("student_id").asText());
		assertEquals("C02", task.path("coach_id").asText());
		assertEquals("mentor_change", task.path("reason").asText());
	}

	@Test
	void parentShouldNotEscalateAnotherStudentsIssue() throws Exception {

		String request = """
				{
				    "caller_id": "P001",
				    "role": "parent",
				    "args": {
				        "student_id": "ST009",
				        "reason": "mentor_change",
				        "summary": "Requesting mentor change."
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/escalate_to_coach").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isForbidden()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("forbidden", response.path("error").path("code").asText());
	}

	@Test
	void escalationShouldRejectMissingReason() throws Exception {

		String request = """
				{
				    "caller_id": "P009",
				    "role": "parent",
				    "args": {
				        "student_id": "ST009",
				        "reason": "",
				        "summary": "Requesting support."
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/escalate_to_coach").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isBadRequest()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("invalid_request", response.path("error").path("code").asText());
	}

	@Test
	void escalationShouldGenerateUniqueTaskIds() throws Exception {

		String firstRequest = """
				{
				    "caller_id": "P009",
				    "role": "parent",
				    "args": {
				        "student_id": "ST009",
				        "reason": "mentor_change",
				        "summary": "First escalation request."
				    }
				}
				""";

		String secondRequest = """
				{
				    "caller_id": "P009",
				    "role": "parent",
				    "args": {
				        "student_id": "ST009",
				        "reason": "mentor_change",
				        "summary": "Second escalation request."
				    }
				}
				""";

		MvcResult firstResult = mockMvc
				.perform(post("/tools/escalate_to_coach").contentType(MediaType.APPLICATION_JSON).content(firstRequest))
				.andExpect(status().isOk()).andReturn();

		MvcResult secondResult = mockMvc
				.perform(
						post("/tools/escalate_to_coach").contentType(MediaType.APPLICATION_JSON).content(secondRequest))
				.andExpect(status().isOk()).andReturn();

		JsonNode firstResponse = objectMapper.readTree(firstResult.getResponse().getContentAsString());

		JsonNode secondResponse = objectMapper.readTree(secondResult.getResponse().getContentAsString());

		String firstId = firstResponse.path("data").path("task").path("task_id").asText();

		String secondId = secondResponse.path("data").path("task").path("task_id").asText();

		assertEquals("T-0001", firstId);
		assertEquals("T-0002", secondId);
		assertFalse(firstId.equals(secondId));
	}

	// TOOL 8: LOG FEEDBACK

	@Test
	void logFeedbackShouldReturnSuccess() throws Exception {

		String request = """
				{
				    "caller_id": "ST010",
				    "role": "teen",
				    "args": {
				        "student_id": "ST010",
				        "text": "The mentor session was helpful."
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/log_feedback").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isOk()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertTrue(response.path("ok").asBoolean());

		JsonNode feedback = response.path("data").path("feedback");

		assertEquals("FB-0001", feedback.path("feedback_id").asText());
		assertEquals("ST010", feedback.path("student_id").asText());
	}

	@Test
	void logFeedbackShouldRejectUnauthorizedStudent() throws Exception {

		String request = """
				{
				    "caller_id": "ST010",
				    "role": "teen",
				    "args": {
				        "student_id": "ST009",
				        "text": "Please help me."
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/log_feedback").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isForbidden()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("forbidden", response.path("error").path("code").asText());
	}

	@Test
	void logFeedbackShouldRejectEmptyText() throws Exception {

		String request = """
				{
				    "caller_id": "ST010",
				    "role": "teen",
				    "args": {
				        "student_id": "ST010",
				        "text": ""
				    }
				}
				""";

		MvcResult result = mockMvc
				.perform(post("/tools/log_feedback").contentType(MediaType.APPLICATION_JSON).content(request))
				.andExpect(status().isBadRequest()).andReturn();

		JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());

		assertFalse(response.path("ok").asBoolean());
		assertEquals("invalid_request", response.path("error").path("code").asText());
	}

	@Test
	void logFeedbackShouldGenerateUniqueIds() throws Exception {

		String firstRequest = """
				{
				    "caller_id": "ST010",
				    "role": "teen",
				    "args": {
				        "student_id": "ST010",
				        "text": "First feedback."
				    }
				}
				""";

		String secondRequest = """
				{
				    "caller_id": "ST010",
				    "role": "teen",
				    "args": {
				        "student_id": "ST010",
				        "text": "Second feedback."
				    }
				}
				""";

		MvcResult firstResult = mockMvc
				.perform(post("/tools/log_feedback").contentType(MediaType.APPLICATION_JSON).content(firstRequest))
				.andExpect(status().isOk()).andReturn();

		MvcResult secondResult = mockMvc
				.perform(post("/tools/log_feedback").contentType(MediaType.APPLICATION_JSON).content(secondRequest))
				.andExpect(status().isOk()).andReturn();

		JsonNode firstResponse = objectMapper.readTree(firstResult.getResponse().getContentAsString());

		JsonNode secondResponse = objectMapper.readTree(secondResult.getResponse().getContentAsString());

		String firstId = firstResponse.path("data").path("feedback").path("feedback_id").asText();

		String secondId = secondResponse.path("data").path("feedback").path("feedback_id").asText();

		assertEquals("FB-0001", firstId);
		assertEquals("FB-0002", secondId);
		assertFalse(firstId.equals(secondId));
	}
}

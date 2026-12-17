
package com.alcovia.assistant.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.alcovia.assistant.model.ToolResponse;
import com.alcovia.assistant.repository.DataStore;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

@Service
public class FaqToolService {

	private final DataStore dataStore;
	private final ObjectMapper objectMapper;

	private static final Set<String> STOP_WORDS = Set.of("a", "an", "the", "is", "are", "was", "were", "how", "what",
			"when", "where", "why", "who", "do", "does", "did", "can", "could", "would", "should", "i", "my", "me",
			"we", "our", "you", "your", "it", "this", "that", "to", "of", "in", "on", "for", "with", "and", "or", "at",
			"from", "long", "much", "many");

	public FaqToolService(DataStore dataStore, ObjectMapper objectMapper) {
		this.dataStore = dataStore;
		this.objectMapper = objectMapper;
	}

	public ToolResponse searchFaqs(String callerId, String role, String query) {

		if (isBlank(callerId) || isBlank(role) || isBlank(query)) {
			return ToolResponse.failure("invalid_request", "caller_id, role and query are required.");
		}

		String normalizedRole = role.trim().toLowerCase();

		if (!normalizedRole.equals("teen") && !normalizedRole.equals("parent") && !normalizedRole.equals("coach")) {

			return ToolResponse.failure("invalid_request", "Invalid caller role.");
		}

		Set<String> queryWords = tokenize(query);

		if (queryWords.isEmpty()) {
			return ToolResponse.failure("invalid_request", "Query must contain meaningful search terms.");
		}

		JsonNode faqData = dataStore.getData("faqs.json");

		if (!faqData.isArray()) {
			return ToolResponse.failure("invalid_request", "FAQ data has an invalid format.");
		}

		List<RankedFaq> matchingFaqs = new ArrayList<>();

		for (JsonNode faq : faqData) {

			String audience = faq.path("audience").asText().trim().toLowerCase();

			// Internal FAQs are visible only to coaches.
			if (audience.equals("internal") && !normalizedRole.equals("coach")) {
				continue;
			}

			if (!audience.equals("all") && !audience.equals("internal") && !audience.equals(normalizedRole)) {
				continue;
			}

			String question = faq.path("question").asText();
			String answer = faq.path("answer").asText();

			Set<String> questionWords = tokenize(question);
			Set<String> answerWords = tokenize(answer);

			int questionMatches = countMatches(queryWords, questionWords);
			int answerMatches = countMatches(queryWords, answerWords);

			// Question matches are more important than answer-only matches.
			int score = (questionMatches * 3) + answerMatches;

			// Do not return weak or unrelated matches.
			if (score > 0) {
				matchingFaqs.add(new RankedFaq(faq, score));
			}
		}

		// Highest relevance first, newest FAQ first when scores are equal.
		matchingFaqs.sort(Comparator.comparingInt(RankedFaq::score).reversed()
				.thenComparing(item -> item.faq().path("updated_at").asText(), Comparator.reverseOrder()));

		ArrayNode results = objectMapper.createArrayNode();

		for (RankedFaq rankedFaq : matchingFaqs) {

			JsonNode faq = rankedFaq.faq();

			ObjectNode safeFaq = objectMapper.createObjectNode();

			String[] allowedFields = { "faq_id", "question", "answer", "audience", "updated_at" };

			for (String field : allowedFields) {

				JsonNode value = faq.get(field);

				if (value != null) {
					safeFaq.set(field, value.deepCopy());
				}
			}

			results.add(safeFaq);
		}

		return ToolResponse.success(Map.of("faqs", results));
	}

	private Set<String> tokenize(String text) {

		Set<String> words = new HashSet<>();

		if (text == null) {
			return words;
		}

		String normalized = text.toLowerCase().replaceAll("[^a-z0-9]+", " ").trim();

		if (normalized.isEmpty()) {
			return words;
		}

		for (String word : normalized.split("\\s+")) {

			if (word.length() >= 2 && !STOP_WORDS.contains(word)) {
				words.add(word);
			}
		}

		return words;
	}

	private int countMatches(Set<String> queryWords, Set<String> targetWords) {

		int count = 0;

		for (String word : queryWords) {
			if (targetWords.contains(word)) {
				count++;
			}
		}

		return count;
	}

	private boolean isBlank(String value) {
		return value == null || value.trim().isEmpty();
	}

	private record RankedFaq(JsonNode faq, int score) {
	}
}

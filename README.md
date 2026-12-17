# Alcovia Assistant – Backend Tool Layer

## Overview
A Spring Boot REST API that provides eight structured tools for an ambition-building assistant. The tools support student information, roadmaps, sessions, progress tracking, FAQs, session rescheduling, coach escalation, and feedback logging.

## Technology Stack
- Java 21
- Spring Boot
- Maven
- Jackson 3
- JUnit 5
- JSON-based synthetic datasets

## Run the Application

Requirements: Java 21 and Maven.

From the project root, run:

```bash
mvn spring-boot:run
```

The server starts at `http://localhost:8080`.

Run tests:

```bash
mvn test
```

## API Endpoints

- `GET /tools` – Lists all eight tools and their argument schemas.
- `POST /tools/{tool_name}` – Executes a tool.
- `POST /reset` – Restores original data and clears the action log.

Every tool request contains `caller_id`, `role`, and `args`.

## Tools Implemented

1. `list_students`
2. `get_roadmap`
3. `list_sessions`
4. `get_progress`
5. `search_faqs`
6. `reschedule_session`
7. `escalate_to_coach`
8. `log_feedback`

## Data Findings and Decisions

- The dataset contains 15 students and includes parent-child and coach-student relationships.
- Some source names contain inconsistent casing or whitespace. Matching is normalized without modifying the original dataset.
- Progress dates use both ISO and DD/MM/YYYY formats.
- FAQ answers are selected using relevance and the latest `updated_at` date.
- Internal FAQs are restricted to coaches.
- Session availability uses `meta.json` as the authoritative current date and time.
- Session records expose only approved fields; internal notes are never returned.
- All student-specific operations verify the caller's access.
- Successful actions are recorded in `actions_log.jsonl`.
- Reset restores the original dataset and clears action history.

## Assumptions

- `caller_id` and `role` represent the authenticated caller supplied by the assignment interface.
- All timestamps use the dataset's configured timezone.
- Rescheduling follows the latest applicable FAQ policy.
- Synthetic JSON files are the source of truth; no external database is required.
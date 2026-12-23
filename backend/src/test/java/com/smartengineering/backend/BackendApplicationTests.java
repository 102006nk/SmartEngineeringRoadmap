package com.smartengineering.backend;

import com.smartengineering.backend.auth.AuthenticatedUser;
import com.smartengineering.backend.auth.SessionTokenService;
import com.smartengineering.backend.career.dao.CareerDAO;
import com.smartengineering.backend.career.model.Career;
import com.smartengineering.backend.learningresource.dao.LearningResourceDAO;
import com.smartengineering.backend.learningresource.model.LearningResourceResponse;
import com.smartengineering.backend.roadmap.dao.RoadmapDAO;
import com.smartengineering.backend.roadmap.model.RoadmapResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BackendApplicationTests {

	@Autowired
	private CareerDAO careerDAO;

	@Autowired
	private RoadmapDAO roadmapDAO;

	@Autowired
	private LearningResourceDAO learningResourceDAO;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private SessionTokenService sessionTokenService;

	@LocalServerPort
	private int port;

	private final HttpClient httpClient = HttpClient.newHttpClient();
	private String activeToken;

	private static final String TEST_PASSWORD = "StudyTest!Password2026";

	@Test
	void contextLoads() {
	}

	@Test
	void readsCareersFromTheExistingCareersTable() {
		List<Career> careers = careerDAO.findAll();

		assertNotNull(careers);
		assertTrue(careers.stream().allMatch(
				career -> career.careerId() > 0
						&& career.careerName() != null
		));
	}

	@Test
	void readsRoadmapsAndItemsForTheRequestedUser() {
		String email = "roadmap-read-" + UUID.randomUUID() + "@example.invalid";
		long userId = createTestUser(email);
		try {
			List<RoadmapResponse> roadmaps = roadmapDAO.findByUserId(userId);
			assertNotNull(roadmaps);
			assertTrue(roadmaps.stream().allMatch(
					roadmap -> roadmap.roadmapId() > 0
							&& roadmap.roadmapTitle() != null
							&& roadmap.items() != null
			));
		} finally {
			jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", userId);
		}
	}

	@Test
	void readsResourcesAndTheirProgressForTheRequestedUser() {
		String email = "resource-read-" + UUID.randomUUID() +
				"@example.invalid";
		long userId = createTestUser(email);
		try {
			List<LearningResourceResponse> resources =
					learningResourceDAO.findAllForUser(userId);
			assertNotNull(resources);
			assertTrue(resources.stream().allMatch(
					resource -> resource.resourceId() > 0
							&& resource.resourceTitle() != null
							&& resource.completionStatus() != null
			));
		} finally {
			jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", userId);
		}
	}

	@Test
	void managesStudySchedulesThroughTheRestApi() throws Exception {
		String ownerEmail = "schedule-owner-" + UUID.randomUUID() +
				"@example.invalid";
		long userId = createTestUser(ownerEmail);
		long otherUserId = 0;

		String basePath = "http://localhost:" + port +
				"/api/study-schedules/user/" + userId;
		String otherUserPath = "http://localhost:" + port +
				"/api/study-schedules/user/";
		String otherEmail = "schedule-other-" + UUID.randomUUID() +
				"@example.invalid";
		String studyDate = LocalDate.now().toString();
		String upcomingDate = LocalDate.now().plusDays(1).toString();
		String title = "Schedule API test " + UUID.randomUUID();
		long scheduleId = 0;
		long roadmapId = 0;
		String otherToken = null;
		try {
			assertEquals(
					401,
					sendHttp("GET", basePath, null).statusCode()
			);
			String invalidLogin = """
					{"email":"%s","password":"incorrect-password"}
					""".formatted(ownerEmail);
			assertEquals(
					401,
					sendHttp(
							"POST",
							"http://localhost:" + port + "/api/auth/login",
							invalidLogin
					).statusCode()
			);

			String validLogin = """
					{"email":"%s","password":"%s"}
					""".formatted(ownerEmail, TEST_PASSWORD);
			HttpResponse<String> loginResponse = sendHttp(
					"POST",
					"http://localhost:" + port + "/api/auth/login",
					validLogin
			);
			assertEquals(200, loginResponse.statusCode());
			assertFalse(loginResponse.body().contains("passwordHash"));
			assertEquals(
					userId,
					extractJsonInt(loginResponse.body(), "userId")
			);
			activeToken = extractAuthToken(loginResponse.body());

			otherUserId = createTestUser(otherEmail);
			HttpResponse<String> otherLoginResponse = sendHttp(
					"POST",
					"http://localhost:" + port + "/api/auth/login",
					"""
					{"email":"%s","password":"%s"}
					""".formatted(otherEmail, TEST_PASSWORD)
			);
			assertEquals(200, otherLoginResponse.statusCode());
			assertEquals(
					otherUserId,
					extractJsonInt(otherLoginResponse.body(), "userId")
			);
			otherToken = extractAuthToken(otherLoginResponse.body());
			roadmapId = createTestRoadmap(userId);
			jdbcTemplate.update(
					"""
					INSERT INTO study_tasks
						(user_id, roadmap_id, task_title, scheduled_date, status)
					VALUES (?, ?, ?, CURRENT_DATE, 'COMPLETED')
					""",
					userId,
					roadmapId,
					"Isolated progress test " + UUID.randomUUID()
			);
			assertEquals(
					200,
					sendAuthenticatedHttp(
							otherToken,
							"GET",
							otherUserPath + otherUserId,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendAuthenticatedHttp(
							otherToken,
							"GET",
							basePath,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendAuthenticatedHttp(
							otherToken,
							"GET",
							"http://localhost:" + port +
									"/api/roadmaps/user/" + userId,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendAuthenticatedHttp(
							otherToken,
							"GET",
							"http://localhost:" + port +
									"/api/resources/user/" + userId,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendAuthenticatedHttp(
							otherToken,
							"PUT",
							"http://localhost:" + port +
									"/api/resources/user/" + userId +
									"/1/progress",
							"""
							{"isBookmarked":true,
							 "completionStatus":"COMPLETED"}
							"""
					).statusCode()
			);
			assertEquals(
					200,
					sendHttp(
							"GET",
							"http://localhost:" + port +
									"/api/roadmaps/user/" + userId,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendHttp(
							"GET",
							"http://localhost:" + port +
									"/api/roadmaps/user/" + otherUserId,
							null
					).statusCode()
			);
			assertEquals(
					200,
					sendHttp(
							"GET",
							"http://localhost:" + port +
									"/api/resources/user/" + userId,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendHttp(
							"GET",
							"http://localhost:" + port +
									"/api/resources/user/" + otherUserId,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendHttp(
							"GET",
							"http://localhost:" + port +
									"/api/dashboard/" + otherUserId,
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendHttp(
							"GET",
							"http://localhost:" + port +
									"/api/dashboard/" + otherUserId +
									"/tasks",
							null
					).statusCode()
			);
			assertEquals(
					404,
					sendHttp(
							"GET",
							otherUserPath + otherUserId,
							null
					).statusCode()
			);
			HttpResponse<String> emptySchedules = sendHttp(
					"GET",
					basePath,
					null
			);
			assertEquals(200, emptySchedules.statusCode());
			assertEquals("[]", emptySchedules.body());

			String createBody = """
					{
					  "title": "%s",
					  "description": "temporary API test",
					  "studyDate": "%s",
					  "startTime": "09:00:00",
					  "endTime": "10:00:00"
					}
					""".formatted(title, studyDate);
			HttpResponse<String> createResult = sendHttp(
					"POST",
					basePath,
					createBody
			);
			assertEquals(201, createResult.statusCode());
			String createResponse = createResult.body();
			scheduleId = extractScheduleId(createResponse);
			assertTrue(scheduleId > 0);

			String upcomingBody = """
					{
					  "title": "Upcoming API test",
					  "description": "",
					  "studyDate": "%s",
					  "startTime": "11:00:00",
					  "endTime": "12:00:00"
					}
					""".formatted(upcomingDate);
			assertEquals(
					201,
					sendHttp("POST", basePath, upcomingBody).statusCode()
			);

			HttpResponse<String> allSchedules = sendHttp(
					"GET",
					basePath,
					null
			);
			assertEquals(200, allSchedules.statusCode());
			assertContainsSchedule(allSchedules.body(), scheduleId);
			HttpResponse<String> dateSchedules = sendHttp(
					"GET",
					basePath + "/date/" + studyDate,
					null
			);
			assertEquals(200, dateSchedules.statusCode());
			assertContainsSchedule(dateSchedules.body(), scheduleId);

			HttpResponse<String> otherUserSchedules = sendAuthenticatedHttp(
					otherToken,
					"GET",
					otherUserPath + otherUserId,
					null
			);
			assertEquals(200, otherUserSchedules.statusCode());
			assertContainsNoSchedule(otherUserSchedules.body(), scheduleId);

			HttpResponse<String> otherDashboard = sendAuthenticatedHttp(
					otherToken,
					"GET",
					"http://localhost:" + port +
							"/api/dashboard/" + otherUserId,
					null
			);
			assertEquals(200, otherDashboard.statusCode());
			assertEquals(
					0,
					extractJsonInt(
							otherDashboard.body(),
							"todayScheduleCount"
					)
			);
			assertEquals(
					0,
					extractJsonInt(otherDashboard.body(), "totalTasks")
			);
			assertEquals(
					0,
					extractJsonInt(otherDashboard.body(), "completedTasks")
			);
			HttpResponse<String> otherTaskProgress = sendAuthenticatedHttp(
					otherToken,
					"GET",
					"http://localhost:" + port +
							"/api/dashboard/" + otherUserId + "/tasks",
					null
			);
			assertEquals(200, otherTaskProgress.statusCode());
			assertEquals(
					0,
					extractJsonInt(otherTaskProgress.body(), "totalItems")
			);

			String overlapBody = """
					{
					  "title": "Overlapping API test",
					  "description": "",
					  "studyDate": "%s",
					  "startTime": "09:30:00",
					  "endTime": "10:30:00"
					}
					""".formatted(studyDate);
			HttpResponse<String> overlapResponse = sendHttp(
					"POST",
					basePath,
					overlapBody
			);
			assertEquals(409, overlapResponse.statusCode());

			String invalidTimeBody = """
					{
					  "title": "Invalid time API test",
					  "description": "",
					  "studyDate": "%s",
					  "startTime": "11:00:00",
					  "endTime": "11:00:00"
					}
					""".formatted(studyDate);
			HttpResponse<String> invalidTimeResponse = sendHttp(
					"POST",
					basePath,
					invalidTimeBody
			);
			assertEquals(400, invalidTimeResponse.statusCode());

			String blankTitleBody = """
					{
					  "title": " ",
					  "description": "",
					  "studyDate": "%s",
					  "startTime": "13:00:00",
					  "endTime": "14:00:00"
					}
					""".formatted(studyDate);
			HttpResponse<String> blankTitleResponse = sendHttp(
					"POST",
					basePath,
					blankTitleBody
			);
			assertEquals(400, blankTitleResponse.statusCode());

			String invalidDateBody = """
					{
					  "title": "Invalid date API test",
					  "description": "",
					  "studyDate": "not-a-date",
					  "startTime": "13:00:00",
					  "endTime": "14:00:00"
					}
					""";
			assertEquals(
					400,
					sendHttp("POST", basePath, invalidDateBody).statusCode()
			);

			String updateBody = """
					{
					  "title": "%s updated",
					  "description": "updated by API test",
					  "studyDate": "%s",
					  "startTime": "11:00:00",
					  "endTime": "12:00:00"
					}
					""".formatted(title, studyDate);
			HttpResponse<String> updateResponse = sendHttp(
					"PUT",
					basePath + "/" + scheduleId,
					updateBody
			);
			assertEquals(200, updateResponse.statusCode());
			assertEquals(
					200,
					sendHttp(
							"PUT",
							basePath + "/" + scheduleId,
							updateBody
					).statusCode()
			);

			HttpResponse<String> crossUserUpdate = sendHttp(
					"PUT",
					otherUserPath + otherUserId + "/" + scheduleId,
					updateBody
			);
			assertEquals(404, crossUserUpdate.statusCode());
			assertEquals(
					404,
					sendAuthenticatedHttp(
							otherToken,
							"PUT",
							basePath + "/" + scheduleId,
							updateBody
					).statusCode()
			);

			HttpResponse<String> statusResponse = sendHttp(
					"PATCH",
					basePath + "/" + scheduleId + "/status",
					"{\"status\":\"IN_PROGRESS\"}"
			);
			assertEquals(200, statusResponse.statusCode());
			assertTrue(statusResponse.body().contains("IN_PROGRESS"));
			assertEquals(
					200,
					sendHttp(
							"PATCH",
							basePath + "/" + scheduleId + "/status",
							"{\"status\":\"IN_PROGRESS\"}"
					).statusCode()
			);

			HttpResponse<String> completedStatusResponse = sendHttp(
					"PATCH",
					basePath + "/" + scheduleId + "/status",
					"{\"status\":\"COMPLETED\"}"
			);
			assertEquals(200, completedStatusResponse.statusCode());
			assertTrue(completedStatusResponse.body().contains("COMPLETED"));

			HttpResponse<String> dashboardSummary = sendHttp(
					"GET",
					"http://localhost:" + port + "/api/dashboard/" + userId,
					null
			);
			assertEquals(200, dashboardSummary.statusCode());
			assertEquals(1, extractJsonInt(
					dashboardSummary.body(),
					"todayScheduleCount"
			));
			assertEquals(1, extractJsonInt(
					dashboardSummary.body(),
					"upcomingScheduleCount"
			));
			assertEquals(1, extractJsonInt(
					dashboardSummary.body(),
					"completedScheduleCount"
			));

			HttpResponse<String> taskProgress = sendHttp(
					"GET",
					"http://localhost:" + port +
							"/api/dashboard/" + userId + "/tasks",
					null
			);
			assertEquals(200, taskProgress.statusCode());
			assertEquals(1, extractJsonInt(
					taskProgress.body(),
					"totalItems"
			));
			assertEquals(1, extractJsonInt(
					taskProgress.body(),
					"completedItems"
			));

			HttpResponse<String> invalidScheduleId = sendHttp(
					"DELETE",
					basePath + "/0",
					null
			);
			assertEquals(400, invalidScheduleId.statusCode());

			HttpResponse<String> crossUserStatus = sendHttp(
					"PATCH",
					otherUserPath + otherUserId + "/" + scheduleId + "/status",
					"{\"status\":\"COMPLETED\"}"
			);
			assertEquals(404, crossUserStatus.statusCode());
			assertEquals(
					404,
					sendAuthenticatedHttp(
							otherToken,
							"PATCH",
							basePath + "/" + scheduleId + "/status",
							"{\"status\":\"COMPLETED\"}"
					).statusCode()
			);

			HttpResponse<String> crossUserDelete = sendHttp(
					"DELETE",
					otherUserPath + otherUserId + "/" + scheduleId,
					null
			);
			assertEquals(404, crossUserDelete.statusCode());
			assertEquals(
					404,
					sendAuthenticatedHttp(
							otherToken,
							"DELETE",
							basePath + "/" + scheduleId,
							null
					).statusCode()
			);

			HttpResponse<String> ownerSchedules = sendHttp(
					"GET",
					basePath,
					null
			);
			assertContainsSchedule(ownerSchedules.body(), scheduleId);

			HttpResponse<String> deleteResponse = sendHttp(
					"DELETE",
					basePath + "/" + scheduleId,
					null
			);
			assertEquals(204, deleteResponse.statusCode());
			HttpResponse<String> afterDelete = sendHttp(
					"GET",
					basePath + "/date/" + studyDate,
					null
			);
			assertContainsNoSchedule(afterDelete.body(), scheduleId);

			HttpResponse<String> missingUserResponse = sendHttp(
					"GET",
					otherUserPath + "999999999",
					null
			);
			assertEquals(404, missingUserResponse.statusCode());

			HttpResponse<String> logoutResponse = sendHttp(
					"POST",
					"http://localhost:" + port + "/api/auth/logout",
					null
			);
			assertEquals(204, logoutResponse.statusCode());
			String revokedToken = activeToken;
			activeToken = null;
			assertEquals(
					401,
					sendAuthenticatedHttp(
							revokedToken,
							"GET",
							basePath,
							null
					).statusCode()
			);
		} finally {
			if (activeToken != null) {
				sessionTokenService.revoke(activeToken);
				activeToken = null;
			}
			if (otherToken != null) {
				sessionTokenService.revoke(otherToken);
			}
			jdbcTemplate.update(
					"DELETE FROM study_schedules WHERE user_id = ?",
					userId
			);
			jdbcTemplate.update(
					"DELETE FROM study_tasks WHERE user_id = ?",
					userId
			);
			jdbcTemplate.update(
					"DELETE FROM roadmaps WHERE user_id = ?",
					userId
			);
			jdbcTemplate.update(
					"DELETE FROM users WHERE user_id = ?",
					userId
			);
			if (otherUserId > 0) {
				jdbcTemplate.update(
						"DELETE FROM study_schedules WHERE user_id = ?",
						otherUserId
				);
				jdbcTemplate.update(
						"DELETE FROM users WHERE user_id = ?",
						otherUserId
				);
			}
		}
		assertEquals(
				0,
				jdbcTemplate.queryForObject(
						"SELECT COUNT(*) FROM users WHERE email IN (?, ?)",
						Integer.class,
						ownerEmail,
						otherEmail
				)
		);
	}

	@Test
	void registersAccountsWithHashedPasswordsAndLogsIn() throws Exception {
		String email = "registration-" + UUID.randomUUID() +
				"@example.invalid";
		String password = "Register!TestPassword2026";
		long userId = 0;
		try {
			String registerBody = """
					{"name":"Registration Test","email":"%s","password":"%s"}
					""".formatted(email, password);
			HttpResponse<String> registration = sendHttp(
					"POST",
					"http://localhost:" + port + "/api/auth/register",
					registerBody
			);
			assertEquals(201, registration.statusCode());
			assertFalse(registration.body().contains(password));
			activeToken = extractAuthToken(registration.body());
			userId = extractJsonInt(registration.body(), "userId");

			String storedHash = jdbcTemplate.queryForObject(
					"SELECT password_hash FROM users WHERE user_id = ?",
					String.class,
					userId
			);
			assertNotNull(storedHash);
			assertFalse(password.equals(storedHash));
			assertTrue(storedHash.startsWith("$2"));

			assertEquals(
					409,
					sendHttp(
							"POST",
							"http://localhost:" + port + "/api/auth/register",
							registerBody
					).statusCode()
			);
			assertEquals(
					204,
					sendHttp(
							"POST",
							"http://localhost:" + port + "/api/auth/logout",
							null
					).statusCode()
			);
			activeToken = null;

			String loginBody = """
					{"email":"%s","password":"%s"}
					""".formatted(email, password);
			HttpResponse<String> login = sendHttp(
					"POST",
					"http://localhost:" + port + "/api/auth/login",
					loginBody
			);
			assertEquals(200, login.statusCode());
			activeToken = extractAuthToken(login.body());
			assertEquals(
					200,
					sendHttp(
							"GET",
							"http://localhost:" + port +
									"/api/study-schedules/user/" + userId,
							null
					).statusCode()
			);
		} finally {
			if (activeToken != null) {
				sessionTokenService.revoke(activeToken);
				activeToken = null;
			}
			if (userId > 0) {
				jdbcTemplate.update(
						"DELETE FROM users WHERE user_id = ?",
						userId
				);
			}
		}
		assertEquals(
				0,
				jdbcTemplate.queryForObject(
						"SELECT COUNT(*) FROM users WHERE email = ?",
						Integer.class,
						email
				)
		);
	}

	@Test
	void issuedSessionsSurviveSessionStoreRestart() {
		String email = "session-restart-" + UUID.randomUUID() +
				"@example.invalid";
		long userId = createTestUser(email);
		try {
			AuthenticatedUser user = new AuthenticatedUser(
					userId,
					"Restart Test",
					email,
					"STUDENT"
			);
			SessionTokenService beforeRestart =
					new SessionTokenService(jdbcTemplate);
			String token = beforeRestart.issue(user).value();
			assertTrue(beforeRestart.findUser(token).isPresent());
			assertEquals(
					0,
					jdbcTemplate.queryForObject(
							"SELECT COUNT(*) FROM auth_sessions WHERE token_hash = ?",
							Integer.class,
							token
					)
			);
			SessionTokenService afterRestart =
					new SessionTokenService(jdbcTemplate);
			assertTrue(afterRestart.findUser(token).isPresent());
			assertTrue(afterRestart.revoke(token));
			assertTrue(beforeRestart.findUser(token).isEmpty());
		} finally {
			jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", userId);
		}
		assertEquals(
				0,
				jdbcTemplate.queryForObject(
						"SELECT COUNT(*) FROM users WHERE email = ?",
						Integer.class,
						email
				)
		);
	}

	private int extractJsonInt(String response, String propertyName) {
		Matcher matcher = Pattern.compile(
				"\"" + Pattern.quote(propertyName) + "\"\\s*:\\s*(\\d+)"
		).matcher(response);
		if (!matcher.find()) {
			throw new AssertionError(
					"Response did not contain " + propertyName + "."
			);
		}
		return Integer.parseInt(matcher.group(1));
	}

	private long createTestUser(String email) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcTemplate.update(connection -> {
			var statement = connection.prepareStatement(
					"""
							INSERT INTO users (name, email, password_hash, role)
							VALUES (?, ?, ?, 'STUDENT')
							""",
					Statement.RETURN_GENERATED_KEYS
			);
			statement.setString(1, "Study Schedule Test");
			statement.setString(2, email);
			statement.setString(3, passwordEncoder.encode(TEST_PASSWORD));
			return statement;
		}, keyHolder);
		Number generatedId = keyHolder.getKeys() == null
				? null
				: keyHolder.getKeys().entrySet().stream()
						.filter(entry -> "USER_ID".equalsIgnoreCase(entry.getKey()))
						.map(java.util.Map.Entry::getValue)
						.filter(Number.class::isInstance)
						.map(Number.class::cast)
						.findFirst()
						.orElse(null);
		if (generatedId == null) {
			throw new AssertionError("The test user ID was not generated.");
		}
		return generatedId.longValue();
	}

	private long createTestRoadmap(long userId) {
		KeyHolder keyHolder = new GeneratedKeyHolder();
		jdbcTemplate.update(connection -> {
			var statement = connection.prepareStatement(
					"""
							INSERT INTO roadmaps (user_id, roadmap_title)
							VALUES (?, ?)
							""",
					new String[]{"ROADMAP_ID"}
			);
			statement.setLong(1, userId);
			statement.setString(2, "Progress isolation test");
			return statement;
		}, keyHolder);
		Number generatedId = keyHolder.getKey();
		if (generatedId == null) {
			throw new AssertionError("The test roadmap ID was not generated.");
		}
		return generatedId.longValue();
	}

	private HttpResponse<String> sendHttp(
			String method,
			String url,
			String body) throws Exception {
		return sendAuthenticatedHttp(activeToken, method, url, body);
	}

	private HttpResponse<String> sendAuthenticatedHttp(
			String token,
			String method,
			String url,
			String body) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder()
				.uri(URI.create(url))
				.timeout(Duration.ofSeconds(10))
				.header("Accept", "application/json");
		if (token != null) {
			builder.header("Authorization", "Bearer " + token);
		}
		if (body == null) {
			builder.method(method, HttpRequest.BodyPublishers.noBody());
		} else {
			builder.header("Content-Type", "application/json")
					.method(
							method,
							HttpRequest.BodyPublishers.ofString(body)
					);
		}
		return httpClient.send(
				builder.build(),
				HttpResponse.BodyHandlers.ofString()
		);
	}

	private String extractAuthToken(String response) {
		Matcher matcher = Pattern.compile(
				"\"accessToken\"\\s*:\\s*\"([^\"]+)\""
		).matcher(response);
		if (!matcher.find()) {
			throw new AssertionError(
					"Authentication response did not contain an access token."
			);
		}
		return matcher.group(1);
	}

	private void assertContainsSchedule(String response, long scheduleId) {
		assertTrue(hasSchedule(response, scheduleId));
	}

	private void assertContainsNoSchedule(String response, long scheduleId) {
		assertTrue(!hasSchedule(response, scheduleId));
	}

	private long extractScheduleId(String response) {
		Matcher matcher = Pattern.compile(
				"\"scheduleId\"\\s*:\\s*(\\d+)"
		).matcher(response);
		if (!matcher.find()) {
			throw new AssertionError(
					"Create response did not contain a schedule ID."
			);
		}
		return Long.parseLong(matcher.group(1));
	}

	private boolean hasSchedule(String response, long scheduleId) {
		return Pattern.compile(
				"\"scheduleId\"\\s*:\\s*" + scheduleId + "\\s*[,}]"
		).matcher(response).find();
	}
}

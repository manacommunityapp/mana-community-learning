package com.manacommunity.academy.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.manacommunity.academy.repository.AcademyInstructorRepository;
import com.manacommunity.academy.repository.AcademyProgramRepository;
import com.manacommunity.academy.repository.AcademyProgramSessionRepository;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.security.JwtTokenProvider;
import com.manacommunity.common.user.model.AppUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Drives the HTTP API with real tokens; each test uses communities of its own. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AcademyTenantIsolationTest {

    private static final String V1 = "/api/v1/academy";
    private static final String COURSE = "/api/academy";
    private static final AtomicLong IDS = new AtomicLong(1000);

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JwtTokenProvider tokens;
    @Autowired private AcademyInstructorRepository instructors;
    @Autowired private AcademyProgramRepository programs;
    @Autowired private AcademyProgramSessionRepository sessions;

    private long own;
    private AppUser residentUser;
    private String resident;
    private String neighbour;
    private String teacher;
    private String admin;
    private String outsider;

    @BeforeEach
    void setUp() {
        own = IDS.incrementAndGet();
        long other = IDS.incrementAndGet();
        residentUser = user("RESIDENT", own);
        resident = tokens.generateToken(residentUser);
        neighbour = token("RESIDENT", own);
        teacher = token("RESIDENT", own);
        admin = token("COMMUNITY_ADMIN", own);
        outsider = token("COMMUNITY_ADMIN", other);
    }

    @Test
    void everythingNeedsAnAccessToken() throws Exception {
        for (String path : List.of(V1 + "/programs", V1 + "/instructors", V1 + "/categories",
                V1 + "/admin/dashboard-summary", COURSE + "/gamification/leaderboard")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(as(tokens.generateRefreshToken(residentUser), get(path))).andExpect(status().isUnauthorized());
        }
        mvc.perform(as(resident, get(V1 + "/categories"))).andExpect(status().isOk());
    }

    @Test
    void sampleInstructorsAndProgramsAreNotAddedByDefault() {
        assertTrue(instructors.findById("instr-sandeep").isEmpty());
        assertTrue(programs.findById("prog-yoga-morning").isEmpty());
    }

    @Test
    void instructorsApplyAsThemselvesAndWaitForAnAdmin() throws Exception {
        JsonNode applied = send(teacher, post(V1 + "/instructors/apply"),
                "{\"skills\":\"Yoga\",\"communityId\":1,\"residentUserId\":1,\"fullName\":\"Someone Else\",\"status\":\"APPROVED\"}", 201);
        assertEquals("APPLIED", applied.get("status").asText());
        assertEquals(own, applied.get("communityId").asLong());
        assertNotEquals(1L, applied.get("residentUserId").asLong());
        assertTrue(applied.get("fullName").asText().startsWith("Person"));
        String id = applied.get("id").asText();

        send(teacher, post(V1 + "/programs"), programBody(id), 403);
        send(admin, post(V1 + "/programs"), programBody(id), 409);
        mvc.perform(as(teacher, patch(V1 + "/instructors/" + id + "/status").param("status", "APPROVED"))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, patch(V1 + "/instructors/" + id + "/status").param("status", "APPROVED"))).andExpect(status().isForbidden());
        mvc.perform(as(admin, patch(V1 + "/instructors/" + id + "/status").param("status", "APPROVED"))).andExpect(status().isOk());
        send(resident, post(V1 + "/programs"), programBody(id), 403);
        assertEquals(own, send(teacher, post(V1 + "/programs"), programBody(id), 201).get("communityId").asLong());
    }

    @Test
    void contentOfAnotherCommunityIsOutOfReach() throws Exception {
        String program = program();
        String session = sessionOf(program);
        long module = module(program);
        long lesson = send(teacher, post(COURSE + "/curriculum/lessons"), "{\"moduleId\":" + module + ",\"title\":\"L\"}", 200).get("id").asLong();
        long quiz = send(teacher, post(COURSE + "/assessments/quizzes"), "{\"moduleId\":" + module + ",\"title\":\"Q\"}", 200).get("id").asLong();
        String instructor = programs.findById(program).orElseThrow().getInstructorId();

        mvc.perform(as(outsider, get(V1 + "/programs").param("communityId", "" + own))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(V1 + "/programs"))).andExpect(jsonPath("$", hasSize(0)));
        for (MockHttpServletRequestBuilder request : List.of(
                get(V1 + "/programs/" + program),
                get(V1 + "/programs/instructor/" + instructor),
                get(V1 + "/instructors/" + instructor),
                get(V1 + "/reviews/program/" + program),
                get(V1 + "/reviews/instructor/" + instructor),
                get(V1 + "/enrollments/program/" + program),
                get(V1 + "/sessions/" + session + "/attendance"),
                get(COURSE + "/curriculum/programs/" + program + "/modules"),
                get(COURSE + "/curriculum/modules/" + module + "/lessons"),
                patch(V1 + "/programs/" + program + "/status").param("status", "CANCELLED"),
                post(V1 + "/enrollments/program/" + program + "/waitlist"),
                body(post(V1 + "/enrollments/program/" + program), "{}"),
                body(post(V1 + "/reviews/program/" + program), "{\"overallRating\":1}"),
                body(post(COURSE + "/curriculum/lessons/" + lesson + "/progress"), "{\"completed\":true}"),
                body(post(COURSE + "/assessments/quizzes/" + quiz + "/evaluate"), "[1]"),
                get(COURSE + "/gamification/leaderboard").param("communityId", "" + own))) {
            mvc.perform(as(outsider, request)).andExpect(status().isForbidden());
        }
    }

    @Test
    void onlyTheInstructorOrAnAdminRunsAProgram() throws Exception {
        String program = program();
        long module = module(program);
        for (MockHttpServletRequestBuilder request : List.of(
                patch(V1 + "/programs/" + program + "/status").param("status", "CANCELLED"),
                get(V1 + "/enrollments/program/" + program),
                get(V1 + "/sessions/" + sessionOf(program) + "/attendance"),
                get(V1 + "/admin/dashboard-summary"),
                get(V1 + "/admin/instructors"),
                body(post(COURSE + "/curriculum/modules"), "{\"programId\":\"" + program + "\",\"title\":\"M\"}"),
                body(post(COURSE + "/curriculum/lessons"), "{\"moduleId\":" + module + ",\"title\":\"L\"}"),
                body(post(COURSE + "/assessments/assignments"), "{\"moduleId\":" + module + ",\"title\":\"A\"}"),
                body(post(COURSE + "/assessments/quizzes"), "{\"moduleId\":" + module + ",\"title\":\"Q\"}"),
                post(COURSE + "/gamification/award").param("userId", "" + residentUser.getId()).param("xp", "1000"))) {
            mvc.perform(as(resident, request)).andExpect(status().isForbidden());
        }
        mvc.perform(as(admin, get(V1 + "/admin/dashboard-summary"))).andExpect(status().isOk());

        // Naming an existing module's id creates a new one instead of overwriting it.
        JsonNode second = send(teacher, post(COURSE + "/curriculum/modules"),
                "{\"id\":" + module + ",\"programId\":\"" + program + "\",\"title\":\"Second\"}", 200);
        assertNotEquals(module, second.get("id").asLong());
        mvc.perform(as(resident, get(COURSE + "/curriculum/programs/" + program + "/modules"))).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void learnersEnrollAndCancelOnlyThemselves() throws Exception {
        String program = program();
        JsonNode enrolled = send(resident, post(V1 + "/enrollments/program/" + program),
                "{\"userId\":1,\"userName\":\"Someone Else\",\"amountPaid\":9999,\"paymentId\":\"pay_1\"}", 201);
        assertEquals(residentUser.getId(), enrolled.get("userId").asLong());
        assertEquals(residentUser.getFullName(), enrolled.get("userName").asText());
        assertEquals("B-7", enrolled.get("flatNumber").asText());
        assertEquals(0, enrolled.get("amountPaid").asInt());

        String mine = V1 + "/enrollments/user/" + residentUser.getId();
        mvc.perform(as(neighbour, get(mine))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, get(mine))).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(as(admin, get(mine))).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(as(resident, get(mine))).andExpect(jsonPath("$", hasSize(1)));

        String cancel = V1 + "/enrollments/program/" + program + "/user/" + residentUser.getId();
        mvc.perform(as(neighbour, delete(cancel))).andExpect(status().isForbidden());
        mvc.perform(as(outsider, delete(cancel))).andExpect(status().isForbidden());
        mvc.perform(as(resident, delete(cancel))).andExpect(status().isNoContent());
    }

    @Test
    void selfCheckInNeedsTheCodeAndAnEnrollment() throws Exception {
        String program = program();
        String session = sessionOf(program);
        String code = sessions.findById(session).orElseThrow().getQrCheckInToken();
        String url = V1 + "/sessions/" + session + "/attendance";
        String withCode = "{\"qrCodeScanned\":\"" + code + "\"}";

        mvc.perform(as(resident, get(V1 + "/programs/" + program))).andExpect(jsonPath("$.sessions[0].qrCheckInToken").value(nullValue()));
        mvc.perform(as(resident, get(V1 + "/programs"))).andExpect(jsonPath("$[0].sessions[0].qrCheckInToken").value(nullValue()));
        mvc.perform(as(teacher, get(V1 + "/programs/" + program))).andExpect(jsonPath("$.sessions[0].qrCheckInToken").value(code));

        send(resident, post(url), withCode, 409);
        send(resident, post(V1 + "/enrollments/program/" + program), "{}", 201);
        send(resident, post(url), "{}", 400);
        assertEquals("PRESENT", send(resident, post(url), withCode, 200).get("status").asText());

        String forResident = "{\"userId\":" + residentUser.getId() + ",\"status\":\"ABSENT\",\"markedBy\":1}";
        send(neighbour, post(url), forResident, 403);
        JsonNode marked = send(teacher, post(url), forResident, 200);
        assertEquals("ABSENT", marked.get("status").asText());
        assertNotEquals(1L, marked.get("markedBy").asLong());
        assertEquals(residentUser.getFullName(), marked.get("userName").asText());
    }

    @Test
    void courseworkCountsForTheCallerInTheProgramsCommunity() throws Exception {
        long module = module(program());
        long lesson = send(teacher, post(COURSE + "/curriculum/lessons"), "{\"moduleId\":" + module + ",\"title\":\"L\"}", 200).get("id").asLong();
        long assignment = send(teacher, post(COURSE + "/assessments/assignments"), "{\"moduleId\":" + module + ",\"title\":\"A\"}", 200).get("id").asLong();

        JsonNode progress = send(resident, post(COURSE + "/curriculum/lessons/" + lesson + "/progress")
                .param("studentUserId", "1").param("communityId", "1"), "{\"completed\":true}", 200);
        assertEquals(residentUser.getId(), progress.get("studentUserId").asLong());

        JsonNode submission = send(resident, post(COURSE + "/assessments/assignments/" + assignment + "/submit")
                .param("studentUserId", "1"), "{\"text\":\"done\"}", 200);
        assertEquals(residentUser.getId(), submission.get("studentUserId").asLong());
        String grade = COURSE + "/assessments/submissions/" + submission.get("id").asLong() + "/grade";
        send(resident, post(grade), "{\"score\":100}", 403);
        send(outsider, post(grade), "{\"score\":100}", 403);
        send(teacher, post(grade), "{\"score\":90,\"feedback\":\"ok\"}", 200);

        mvc.perform(as(resident, get(COURSE + "/gamification/profile")))
                .andExpect(jsonPath("$.communityId").value((int) own)).andExpect(jsonPath("$.xpPoints").value(65));
        mvc.perform(as(neighbour, get(COURSE + "/gamification/profile").param("userId", "" + residentUser.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void reviewsCarryTheirRealAuthor() throws Exception {
        String url = V1 + "/reviews/program/" + program();
        JsonNode review = send(resident, post(url), "{\"overallRating\":4,\"userId\":1,\"userName\":\"Someone Else\"}", 201);
        assertEquals(residentUser.getId(), review.get("userId").asLong());
        assertEquals(residentUser.getFullName(), review.get("userName").asText());
        send(resident, post(url), "{\"overallRating\":2}", 201);
        mvc.perform(as(neighbour, get(url))).andExpect(jsonPath("$", hasSize(1)));
    }

    /** A published program taught by {@link #teacher}. */
    private String program() throws Exception {
        String instructor = send(teacher, post(V1 + "/instructors/apply"), "{\"skills\":\"Yoga\"}", 201).get("id").asText();
        mvc.perform(as(admin, patch(V1 + "/instructors/" + instructor + "/status").param("status", "APPROVED"))).andExpect(status().isOk());
        return send(teacher, post(V1 + "/programs"), programBody(instructor), 201).get("id").asText();
    }

    private String sessionOf(String program) {
        return sessions.findByProgramIdOrderBySessionOrderAsc(program).get(0).getId();
    }

    private long module(String program) throws Exception {
        return send(teacher, post(COURSE + "/curriculum/modules"),
                "{\"programId\":\"" + program + "\",\"title\":\"M\"}", 200).get("id").asLong();
    }

    private static String programBody(String instructor) {
        return "{\"instructorId\":\"" + instructor + "\",\"categoryId\":\"cat-tech\",\"title\":\"T\","
                + "\"learningType\":\"WORKSHOP\",\"capacity\":5,\"communityId\":1}";
    }

    private JsonNode send(String token, MockHttpServletRequestBuilder request, String body, int expected) throws Exception {
        return json.readTree(mvc.perform(as(token, body(request, body)))
                .andExpect(status().is(expected)).andReturn().getResponse().getContentAsString());
    }

    private static MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockHttpServletRequestBuilder as(String token, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + token);
    }

    private String token(String role, long communityId) {
        return tokens.generateToken(user(role, communityId));
    }

    private static AppUser user(String role, long communityId) {
        long id = IDS.incrementAndGet();
        return AppUser.builder().id(id).email("u" + id + "@x.test").fullName("Person " + id).role(role)
                .block("B").flatNo("7").community(Community.builder().id(communityId).build()).build();
    }
}

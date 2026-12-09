package projectplanner.controller;

import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.ui.ModelMap;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import projectplanner.ProjectPlannerApplication;
import projectplanner.dto.DashboardDTO;
import projectplanner.service.DashboardService;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class DashboardControllerTest {

    @Autowired
    private DashboardController dashboardController;

    @Autowired
    private DashboardService dashboardService;

    @Autowired
    private TemplateEngine templateEngine;

    @Autowired
    private ServletContext servletContext;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int userId;
    private int projectId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'wlarsen', 'wlarsen@testorganization.com', 'hash', 'William Larsen', 'CHEF')
                """);
        userId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'wlarsen'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO PROJECT (organization_id, project_leader_id, name, description, start_date, end_date, status)
                VALUES (1, ?, 'Release & Demo', 'Final stakeholder presentation & production deploy', '2026-11-01', '2026-12-18', 'IN_PROGRESS')
                """, userId);
        projectId = jdbcTemplate.queryForObject("SELECT id FROM PROJECT WHERE name = 'Release & Demo'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_PROJECT (project_id, name, description, start_date, end_date, status)
                VALUES (?, 'Code freeze', 'Final feature lock & branch freeze before QA', '2026-11-01', '2026-12-11', 'IN_PROGRESS'),
                       (?, 'Sprint 2', 'Sprint 2 kickoff, backlog lock & team planning', '2026-11-28', '2026-12-15', 'NOT_STARTED')
                """, projectId, projectId);
        Integer sprint1Id = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'Code freeze'", Integer.class);
        Integer sprint2Id = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'Sprint 2'", Integer.class);

        // 3 bottleneck severities + active work + backlog task
        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, assigned_user_id, title, description, estimated_hours, actual_hours, start_date, end_date, status)
                VALUES (?, ?, 'Wireframe Polish', 'UI cleanup', 4.00, 4.50, '2026-11-10', '2026-11-16', 'IN_PROGRESS'),
                       (?, ?, 'Dashboard Wireframes 1 & 2', 'Convert sketches to interactive frames', 4.00, 5.00, '2026-11-10', '2026-11-18', 'IN_PROGRESS'),
                       (?, ?, 'Legacy Auth Migration', 'Blocked on schema changes', 5.00, 5.00, '2026-11-01', '2026-11-05', 'IN_PROGRESS'),
                       (?, NULL, 'Role-Based Access Control', 'Admin and member permission guards', 5.00, 0.00, '2026-11-28', '2026-12-05', 'NOT_STARTED')
                """, sprint1Id, userId, sprint1Id, userId, sprint1Id, userId, sprint2Id);
    }

    private String renderDashboardTemplate(DashboardDTO dto) {
        MockHttpServletRequest request = new MockHttpServletRequest(servletContext);
        MockHttpServletResponse response = new MockHttpServletResponse();
        var webApp = JakartaServletWebApplication.buildApplication(servletContext);
        var exchange = webApp.buildExchange(request, response);
        WebContext context = new WebContext(exchange, Locale.ENGLISH, Map.of("dashboard", dto));
        return templateEngine.process("dashboard", context);
    }

    @Test
    void rootRedirectsToLoginWhenSessionHasNoOrganization() {
        MockHttpSession emptySession = new MockHttpSession();
        ModelMap model = new ModelMap();

        assertEquals("redirect:/login", dashboardController.root(null, emptySession, model));
    }

    @Test
    void dashboardPopulatesDynamicDataFromDatabaseAndRendersThymeleafTemplate() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", userId);

        DashboardDTO dto = dashboardService.getDashboard(session, projectId, LocalDate.of(2026, 11, 14));

        assertEquals("William Larsen", dto.userDisplayName());
        assertEquals("WL", dto.userInitials());
        assertEquals(projectId, dto.activeProjectId());
        assertEquals(3, dto.bottlenecks().size());
        assertEquals("Very behind", dto.bottlenecks().get(0).badgeLabel());
        assertEquals("Behind", dto.bottlenecks().get(1).badgeLabel());
        assertEquals("Slightly behind", dto.bottlenecks().get(2).badgeLabel());
        assertEquals(3, dto.todaysWork().size());
        assertEquals(1, dto.sprintBacklog().size());
        assertEquals("5h", dto.sprintBacklog().get(0).hoursLabel());
        assertEquals(3, dto.importantDates().size());

        String renderedHtml = renderDashboardTemplate(dto);

        assertTrue(renderedHtml.contains("William Larsen"));
        assertTrue(renderedHtml.contains(">WL<"));
        assertTrue(renderedHtml.contains("3 alerts"));
        assertTrue(renderedHtml.contains("Legacy Auth Migration"));
        assertTrue(renderedHtml.contains("Dashboard Wireframes 1 &amp; 2"));
        assertTrue(renderedHtml.contains("Role-Based Access Control"));
        assertTrue(renderedHtml.contains("28/11"));
        assertTrue(renderedHtml.contains("11/12"));
        assertTrue(renderedHtml.contains("18/12"));
        assertTrue(renderedHtml.contains("/projects/" + projectId));
    }

    @Test
    void dashboardRendersEmptyStatesCleanlyWhenUnauthenticatedOrNoProjects() {
        MockHttpSession emptySession = new MockHttpSession();
        ModelMap model = new ModelMap();

        assertEquals("dashboard", dashboardController.dashboard(null, emptySession, model));
        DashboardDTO dto = (DashboardDTO) model.get("dashboard");
        assertNotNull(dto);
        assertTrue(dto.bottlenecks().isEmpty());

        String renderedHtml = renderDashboardTemplate(dto);

        assertTrue(renderedHtml.contains("0 alerts"));
        assertTrue(renderedHtml.contains("No bottlenecks detected right now."));
        assertTrue(renderedHtml.contains("No active tasks scheduled for today."));
        assertTrue(renderedHtml.contains("No unstarted tasks in the backlog."));
        assertTrue(renderedHtml.contains("No upcoming milestones or deadlines found."));
    }
}

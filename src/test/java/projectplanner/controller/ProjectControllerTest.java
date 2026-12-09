package projectplanner.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.ui.ModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import projectplanner.Model.Node;
import projectplanner.Model.Project;
import projectplanner.Model.Task;
import projectplanner.ProjectPlannerApplication;
import projectplanner.dto.UserDTO;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class ProjectControllerTest {

    @Autowired
    private ProjectController projectController;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int projectId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Chef', 'chef@testorganization.com', 'hash', 'Chef User', 'CHEF')
                """);
        Integer userId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Chef'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO PROJECT (organization_id, project_leader_id, name, description, start_date, end_date, status)
                VALUES (1, ?, 'Controller Project', 'Desc', '2026-03-01', '2026-09-01', 'NOT_STARTED')
                """, userId);
        projectId = jdbcTemplate.queryForObject("SELECT id FROM PROJECT WHERE name = 'Controller Project'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_PROJECT (project_id, name, description, start_date, end_date, status)
                VALUES (?, 'Phase 1', 'Desc', '2026-03-01', '2026-06-01', 'NOT_STARTED')
                """, projectId);
    }

    @Test
    @SuppressWarnings("unchecked")
    void pickTreePopulatesModelWithProjectsListAndReturnsPickProjectView() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", 1);
        ModelMap model = new ModelMap();

        String view = projectController.pickTree(session, model);

        assertEquals("pick-project", view);
        Object attribute = model.get("projects");
        assertNotNull(attribute);
        assertInstanceOf(List.class, attribute);

        List<Project> projectsList = (List<Project>) attribute;
        assertEquals(1, projectsList.size());
        assertEquals(projectId, projectsList.get(0).id());
        assertEquals("Controller Project", projectsList.get(0).title());
    }

    @Test
    void getTreePopulatesModelWithProjectTreeNodeAndReturnsTreeView() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", 1);
        ModelMap model = new ModelMap();

        String view = projectController.getTree(projectId, session, model);

        assertEquals("tree", view);
        Object attribute = model.get("projects");
        assertNotNull(attribute);
        assertInstanceOf(Node.class, attribute);

        Node projectNode = (Node) attribute;
        assertEquals(projectId, projectNode.getItem().id());
        assertEquals("Controller Project", projectNode.getItem().title());
        assertEquals(1, projectNode.getChildren().size());
        assertEquals("Phase 1", projectNode.getChildren().get(0).getItem().title());
        assertNotNull(model.get("users"));
        assertNotNull(model.get("totalHours"));
        assertNotNull(model.get("dailyHours"));
        assertNotNull(model.get("dailyHoursPerUser"));
        assertNotNull(model.get("projectWeekdays"));
    }

    @Test
    void getTreeRedirectsWhenProjectDoesNotExist() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user_id", 1);
        assertEquals("redirect:/project/project", projectController.getTree(99999, session, new ModelMap()));
    }

    @Test
    void selectProjectRedirectsToGetProjectEndpoint() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user_id", 1);
        assertEquals("redirect:/projects/" + projectId, projectController.selectProject(projectId, session));
        assertEquals("redirect:/project/" + projectId, projectController.pickedTree(projectId, session));
    }

    @Test
    void assignEndpointsRedirectViaPrgAndFreshGetShowsConcurrentUploadsAndAssignments() {
        Integer subProjectId = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'Phase 1'", Integer.class);
        Integer chefId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Chef'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, title, description, estimated_hours, start_date, end_date, status)
                VALUES (?, 'Controller Task', 'Desc', 4.00, '2026-03-02', '2026-03-10', 'NOT_STARTED')
                """, subProjectId);
        Integer taskId = jdbcTemplate.queryForObject("SELECT id FROM TASK WHERE title = 'Controller Task'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_TASK (task_id, title, estimated_hours, start_date, end_date, status)
                VALUES (?, 'Controller SubTask', 2.00, '2026-03-02', '2026-03-05', 'NOT_STARTED')
                """, taskId);
        Integer subTaskId = jdbcTemplate.queryForObject("SELECT id FROM SUB_TASK WHERE title = 'Controller SubTask'", Integer.class);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", chefId);

        RedirectAttributesModelMap redirectAttrs = new RedirectAttributesModelMap();
        assertEquals("redirect:/project/" + projectId,
                projectController.assignUserToTask(projectId, taskId, chefId, session, redirectAttrs));
        assertEquals("redirect:/project/" + projectId,
                projectController.assignUserToSubTask(projectId, subTaskId, chefId, session, redirectAttrs));
        assertTrue(redirectAttrs.getFlashAttributes().isEmpty());

        // Simulate another user uploading a brand-new task concurrently before the GET redirect loads
        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, title, description, estimated_hours, start_date, end_date, status)
                VALUES (?, 'Concurrent Teammate Task', 'Uploaded by teammate', 6.00, '2026-03-03', '2026-03-10', 'NOT_STARTED')
                """, subProjectId);

        ModelMap model = new ModelMap();
        assertEquals("tree", projectController.getTree(projectId, session, model));

        Node projectNode = (Node) model.get("projects");
        List<Node> taskNodes = projectNode.getChildren().get(0).getChildren();
        assertEquals(2, taskNodes.size());

        Node assignedTaskNode = taskNodes.stream()
                .filter(n -> n.getItem().id() == taskId)
                .findFirst()
                .orElseThrow();
        assertEquals(chefId, assignedTaskNode.getAssignedUser().id());
        assertEquals(chefId, assignedTaskNode.getChildren().get(0).getAssignedUser().id());
    }

    @Test
    void assignEndpointsAddFlashErrorWhenTaskOrSubTaskIsMissing() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user_id", 1);

        RedirectAttributesModelMap taskRedirectAttrs = new RedirectAttributesModelMap();
        assertEquals("redirect:/project/" + projectId,
                projectController.assignUserToTask(projectId, 99999, 1, session, taskRedirectAttrs));
        assertEquals("Could not assign user to task", taskRedirectAttrs.getFlashAttributes().get("error"));

        RedirectAttributesModelMap subTaskRedirectAttrs = new RedirectAttributesModelMap();
        assertEquals("redirect:/project/" + projectId,
                projectController.assignUserToSubTask(projectId, 99999, 1, session, subTaskRedirectAttrs));
        assertEquals("Could not assign user to subtask", subTaskRedirectAttrs.getFlashAttributes().get("error"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getUserToAssignPopulatesModelAndReturnsAssignUserView() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", 1);
        ModelMap model = new ModelMap();

        String view = projectController.getUserToAssign(projectId, "TASK", 42, session, model);

        assertEquals("assignUser", view);
        assertEquals(projectId, model.get("projectId"));
        assertEquals("TASK", model.get("type"));
        assertEquals(42, model.get("itemId"));
        List<UserDTO> users = (List<UserDTO>) model.get("users");
        assertNotNull(users);
        assertEquals(1, users.size());
    }

    @Test
    void protectedEndpointsRedirectToLoginWhenUserNotInSession() {
        MockHttpSession emptySession = new MockHttpSession();
        assertEquals("redirect:/login", projectController.pickTree(emptySession, new ModelMap()));
        assertEquals("redirect:/login", projectController.pickedTree(projectId, emptySession));
        assertEquals("redirect:/login", projectController.getTree(projectId, emptySession, new ModelMap()));
        assertEquals("redirect:/login", projectController.selectProject(projectId, emptySession));
        assertEquals("redirect:/login", projectController.dashBoard(emptySession, new ModelMap()));
        assertEquals("redirect:/login", projectController.getTeam(new ModelMap(), emptySession));
        assertEquals("redirect:/login", projectController.getUserToAssign(projectId, "TASK", 1, emptySession, new ModelMap()));
        assertEquals("redirect:/login", projectController.assignUserToTask(projectId, 1, 1, emptySession, new RedirectAttributesModelMap()));
        assertEquals("redirect:/login", projectController.assignUserToSubTask(projectId, 1, 1, emptySession, new RedirectAttributesModelMap()));
    }

    @Test
    @SuppressWarnings("unchecked")
    void devLoginPopulatesSessionAndDashboardBoardColumns() {
        Integer subProjectId = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'Phase 1'", Integer.class);
        Integer chefId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Chef'", Integer.class);

        // 1. Assigned over-budget task (shows in both 'projects' / today's work AND 'bottlenecks')
        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, assigned_user_id, title, estimated_hours, actual_hours, start_date, end_date, status)
                VALUES (?, ?, 'Assigned Bottleneck Task', 5.00, 8.00, '2026-03-01', '2099-12-31', 'IN_PROGRESS')
                """, subProjectId, chefId);

        // 2. Unassigned future task (shows in 'backlog')
        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, assigned_user_id, title, estimated_hours, actual_hours, start_date, end_date, status)
                VALUES (?, NULL, 'Unassigned Backlog Task', 6.00, 0.00, '2026-03-01', '2099-12-31', 'NOT_STARTED')
                """, subProjectId);

        MockHttpSession session = new MockHttpSession();
        ModelMap model = new ModelMap();
        String view = projectController.devLogin(1, chefId, session, model);

        assertEquals("dashboard", view);
        assertEquals(1, session.getAttribute("organization_id"));
        assertEquals(chefId, session.getAttribute("user_id"));

        List<Node> todaysWork = (List<Node>) model.get("projects");
        List<Task> bottlenecks = (List<Task>) model.get("bottlenecks");
        List<Node> backlog = (List<Node>) model.get("backlog");
        List<Project> allProjects = (List<Project>) model.get("allProjects");

        assertEquals(1, todaysWork.size());
        assertEquals("Assigned Bottleneck Task", todaysWork.get(0).getItem().title());

        assertEquals(1, bottlenecks.size());
        assertEquals("Assigned Bottleneck Task", bottlenecks.get(0).title());

        assertEquals(1, backlog.size());
        assertEquals("Unassigned Backlog Task", backlog.get(0).getItem().title());

        assertEquals(1, allProjects.size());
        assertEquals(projectId, allProjects.get(0).id());
    }

    @Test
    @SuppressWarnings("unchecked")
    void dashBoardPopulatesBoardColumnsUsingExistingSession() {
        Integer subProjectId = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'Phase 1'", Integer.class);
        Integer chefId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Chef'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, assigned_user_id, title, estimated_hours, actual_hours, start_date, end_date, status)
                VALUES (?, ?, 'Dashboard Active Task', 4.00, 6.00, '2026-03-01', '2099-12-31', 'IN_PROGRESS'),
                       (?, NULL, 'Dashboard Backlog Task', 3.00, 0.00, '2026-03-01', '2099-12-31', 'NOT_STARTED')
                """, subProjectId, chefId, subProjectId);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", chefId);
        ModelMap model = new ModelMap();

        String view = projectController.dashBoard(session, model);

        assertEquals("dashboard", view);
        assertEquals(1, ((List<Node>) model.get("projects")).size());
        assertEquals(1, ((List<Task>) model.get("bottlenecks")).size());
        assertEquals(1, ((List<Node>) model.get("backlog")).size());
        assertEquals(1, ((List<Project>) model.get("allProjects")).size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void getTeamPopulatesUsersWithSkillsAndReturnsTeamView() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", 1);
        ModelMap model = new ModelMap();

        String view = projectController.getTeam(model, session);

        assertEquals("team", view);
        List<UserDTO> users = (List<UserDTO>) model.get("users");
        assertNotNull(users);
        assertEquals(1, users.size());
        assertEquals("Chef", users.get(0).username());
    }
}

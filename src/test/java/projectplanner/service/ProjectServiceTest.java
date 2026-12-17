package projectplanner.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import projectplanner.Model.*;
import projectplanner.ProjectPlannerApplication;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class ProjectServiceTest {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int leaderId;
    private int projectId;
    private int subProjectId;
    private int taskId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Leader', 'leader@testorganization.com', 'hash', 'Project Leader', 'PROJECT_MANAGER')
                """);
        leaderId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Leader'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO PROJECT (organization_id, project_leader_id, name, description, start_date, end_date, status)
                VALUES (1, ?, 'Tree Project', 'Full tree test', '2026-02-01', '2026-08-01', 'IN_PROGRESS')
                """, leaderId);
        projectId = jdbcTemplate.queryForObject("SELECT id FROM PROJECT WHERE name = 'Tree Project'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_PROJECT (project_id, name, description, start_date, end_date, status)
                VALUES (?, 'SubProject A', 'Has tasks', '2026-02-01', '2026-05-01', 'IN_PROGRESS')
                """, projectId);
        subProjectId = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'SubProject A'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, title, description, estimated_hours, start_date, end_date, status)
                VALUES (?, 'Task A1', 'Task with subtasks', 8.00, '2026-02-05', '2026-02-20', 'IN_PROGRESS')
                """, subProjectId);
        taskId = jdbcTemplate.queryForObject("SELECT id FROM TASK WHERE title = 'Task A1'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_TASK (task_id, title, estimated_hours, start_date, end_date, status)
                VALUES (?, 'SubTask A1-1', 2.50, '2026-02-05', '2026-02-10', 'COMPLETED')
                """, taskId);
    }

    @Test
    void getProjectTreeBuildsFourLevelHierarchy() {
        Node projectNode = projectService.getProjectTree(projectId);

        assertNotNull(projectNode);
        assertInstanceOf(Project.class, projectNode.getItem());
        assertEquals(1, projectNode.getChildren().size());

        Node subProjectNode = projectNode.getChildren().get(0);
        assertInstanceOf(SubProject.class, subProjectNode.getItem());
        assertEquals(1, subProjectNode.getChildren().size());

        Node taskNode = subProjectNode.getChildren().get(0);
        assertInstanceOf(Task.class, taskNode.getItem());
        assertEquals(1, taskNode.getChildren().size());

        Node subTaskNode = taskNode.getChildren().get(0);
        assertInstanceOf(SubTask.class, subTaskNode.getItem());

        assertNull(projectService.getProjectTree(99999));
    }

    @Test
    void assignUserChecksRequiredSkill() {
        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (1, 'Backend')");
        Integer backendSkillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'Backend'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Dev1', 'dev1@testorganization.com', 'hash', 'Developer One', 'EMPLOYEE'),
                       (1, 'Dev2', 'dev2@testorganization.com', 'hash', 'Developer Two', 'EMPLOYEE')
                """);
        Integer dev1Id = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Dev1'", Integer.class);
        Integer dev2Id = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Dev2'", Integer.class);

        jdbcTemplate.update("INSERT INTO USER_SKILL (user_id, skill_id) VALUES (?, ?)", dev1Id, backendSkillId);
        jdbcTemplate.update("UPDATE TASK SET required_skill_id = ? WHERE id = ?", backendSkillId, taskId);

        assertFalse(projectService.assignUserToTask(taskId, dev2Id));
        assertTrue(projectService.assignUserToTask(taskId, dev1Id));

        Node taskNode = projectService.getProjectTree(projectId)
                .getChildren().get(0)
                .getChildren().get(0);
        assertNotNull(taskNode.getAssignedUser());
        assertEquals(dev1Id, taskNode.getAssignedUser().id());
        assertEquals("Developer One", taskNode.getAssignedUser().fullName());
    }

    @Test
    void createAndDeletePlanItemWorks() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        assertTrue(projectService.processPlanItem("PROJECT", null, "Created Service Project",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 1), "Desc", leaderId, null, null, null, session));
        Integer createdProjectId = jdbcTemplate.queryForObject(
                "SELECT id FROM PROJECT WHERE name = 'Created Service Project'", Integer.class);
        assertNotNull(createdProjectId);

        assertTrue(projectService.processPlanItem("SUB_PROJECT", createdProjectId, "Created SubProject",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15), "Desc", null, null, null, null, session));
        Integer createdSubProjectId = jdbcTemplate.queryForObject(
                "SELECT id FROM SUB_PROJECT WHERE name = 'Created SubProject'", Integer.class);
        assertNotNull(createdSubProjectId);

        assertTrue(projectService.processPlanItem("TASK", createdSubProjectId, "Created Task",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 10), "Desc", null, new BigDecimal("5.25"), null, null, session));

        Node createdTree = projectService.getProjectTree(createdProjectId);
        assertNotNull(createdTree);
        assertEquals(1, createdTree.getChildren().size());
        assertEquals(1, createdTree.getChildren().get(0).getChildren().size());

        assertTrue(projectService.deletePlanItem("PROJECT", createdProjectId, session));
        assertNull(projectService.getProjectTree(createdProjectId));
    }
}

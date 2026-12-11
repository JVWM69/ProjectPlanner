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
import java.util.List;
import java.util.Map;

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

    private int projectId;
    private int subProject1Id;
    private int subProject2Id;
    private int task1Id;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Leader', 'leader@testorganization.com', 'hash', 'Project Leader', 'PL')
                """);
        Integer userId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Leader'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO PROJECT (organization_id, project_leader_id, name, description, start_date, end_date, status)
                VALUES (1, ?, 'Tree Project', 'Full tree test', '2026-02-01', '2026-08-01', 'IN_PROGRESS')
                """, userId);
        projectId = jdbcTemplate.queryForObject("SELECT id FROM PROJECT WHERE name = 'Tree Project'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_PROJECT (project_id, name, description, start_date, end_date, status)
                VALUES (?, 'SubProject A', 'Has tasks', '2026-02-01', '2026-05-01', 'IN_PROGRESS'),
                       (?, 'SubProject B', 'Empty subproject', '2026-05-02', '2026-08-01', 'NOT_STARTED')
                """, projectId, projectId);
        subProject1Id = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'SubProject A'", Integer.class);
        subProject2Id = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'SubProject B'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, title, description, estimated_hours, start_date, end_date, status)
                VALUES (?, 'Task A1', 'Task with subtasks', 8.00, '2026-02-05', '2026-02-20', 'IN_PROGRESS')
                """, subProject1Id);
        task1Id = jdbcTemplate.queryForObject("SELECT id FROM TASK WHERE title = 'Task A1'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_TASK (task_id, title, estimated_hours, start_date, end_date, status)
                VALUES (?, 'SubTask A1-1', 2.50, '2026-02-05', '2026-02-10', 'COMPLETED'),
                       (?, 'SubTask A1-2', 5.50, '2026-02-11', '2026-02-20', 'NOT_STARTED')
                """, task1Id, task1Id);
    }

    @Test
    void getProjectsReturnsOrganizationProjectsList() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        List<Project> projects = projectService.getProjects(session);
        assertEquals(1, projects.size());
        assertEquals(projectId, projects.get(0).id());
        assertEquals("Tree Project", projects.get(0).title());
    }

    @Test
    void getProjectTreeBuildsFourLevelNodeHierarchy() {
        Node projectNode = projectService.getProjectTree(projectId);

        assertNotNull(projectNode);
        assertInstanceOf(Project.class, projectNode.getItem());
        assertEquals(projectId, projectNode.getItem().id());
        assertEquals("Tree Project", projectNode.getItem().title());

        // Level 2: 2 SubProjects
        assertEquals(2, projectNode.getChildren().size());
        Node firstSubProjectNode = projectNode.getChildren().stream()
                .filter(node -> node.getItem().id() == subProject1Id)
                .findFirst()
                .orElseThrow();
        Node secondSubProjectNode = projectNode.getChildren().stream()
                .filter(node -> node.getItem().id() == subProject2Id)
                .findFirst()
                .orElseThrow();

        assertInstanceOf(SubProject.class, firstSubProjectNode.getItem());
        assertEquals("SubProject A", firstSubProjectNode.getItem().title());
        assertTrue(secondSubProjectNode.getChildren().isEmpty());

        // Level 3: 1 Task under SubProject A
        assertEquals(1, firstSubProjectNode.getChildren().size());
        Node taskNode = firstSubProjectNode.getChildren().get(0);
        assertInstanceOf(Task.class, taskNode.getItem());
        Task task = (Task) taskNode.getItem();
        assertEquals(task1Id, task.id());
        assertEquals("Task A1", task.title());
        assertEquals(new BigDecimal("8.00"), task.estimatedHours());

        // Level 4: 2 SubTasks under Task A1
        assertEquals(2, taskNode.getChildren().size());
        assertInstanceOf(SubTask.class, taskNode.getChildren().get(0).getItem());
        assertInstanceOf(SubTask.class, taskNode.getChildren().get(1).getItem());
    }

    @Test
    void getProjectTreeReturnsNullWhenProjectDoesNotExist() {
        assertNull(projectService.getProjectTree(99999));
    }

    @Test
    void assignUsersToTaskAndSubTaskRespectsSkillsAndPopulatesProjectTreeWithUserDTO() {
        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (1, 'Backend'), (1, 'Frontend')");
        Integer backendSkillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'Backend'", Integer.class);
        Integer frontendSkillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'Frontend'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Dev1', 'dev1@testorganization.com', 'hash', 'Developer One', 'EMPLOYEE'),
                       (1, 'Dev2', 'dev2@testorganization.com', 'hash', 'Developer Two', 'EMPLOYEE')
                """);
        Integer dev1Id = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Dev1'", Integer.class);
        Integer dev2Id = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Dev2'", Integer.class);

        jdbcTemplate.update("INSERT INTO USER_SKILL (user_id, skill_id) VALUES (?, ?)", dev1Id, backendSkillId);
        jdbcTemplate.update("UPDATE TASK SET required_skill_id = ? WHERE id = ?", backendSkillId, task1Id);

        Integer subTask1Id = jdbcTemplate.queryForObject("SELECT id FROM SUB_TASK WHERE title = 'SubTask A1-1'", Integer.class);
        jdbcTemplate.update("UPDATE SUB_TASK SET required_skill_id = ? WHERE id = ?", frontendSkillId, subTask1Id);
        jdbcTemplate.update("INSERT INTO USER_SKILL (user_id, skill_id) VALUES (?, ?)", dev2Id, frontendSkillId);

        // Dev2 lacks Backend skill -> rejected; Dev1 has Backend skill -> accepted
        assertFalse(projectService.assignUserToTask(task1Id, dev2Id));
        assertTrue(projectService.assignUserToTask(task1Id, dev1Id));

        // Dev1 lacks Frontend skill -> rejected; Dev2 has Frontend skill -> accepted
        assertFalse(projectService.assignUserToSubTask(subTask1Id, dev1Id));
        assertTrue(projectService.assignUserToSubTask(subTask1Id, dev2Id));

        Node projectNode = projectService.getProjectTree(projectId);
        Node subProjectNode = projectNode.getChildren().stream()
                .filter(n -> n.getItem().id() == subProject1Id)
                .findFirst()
                .orElseThrow();
        Node taskNode = subProjectNode.getChildren().get(0);

        assertNotNull(taskNode.getAssignedUser());
        assertEquals(dev1Id, taskNode.getAssignedUser().id());
        assertEquals("Developer One", taskNode.getAssignedUser().fullName());
        assertEquals(1, taskNode.getAssignedUser().skills().size());
        assertEquals("Backend", taskNode.getAssignedUser().skills().get(0).name());

        Node assignedSubTaskNode = taskNode.getChildren().stream()
                .filter(n -> n.getItem().id() == subTask1Id)
                .findFirst()
                .orElseThrow();
        assertNotNull(assignedSubTaskNode.getAssignedUser());
        assertEquals(dev2Id, assignedSubTaskNode.getAssignedUser().id());
        assertEquals("Frontend", assignedSubTaskNode.getAssignedUser().skills().get(0).name());

        // Unassigning (null userId) clears assignedUser
        assertTrue(projectService.assignUserToTask(task1Id, null));
        Node unassignedTaskNode = projectService.getProjectTree(projectId).getChildren().stream()
                .filter(n -> n.getItem().id() == subProject1Id)
                .findFirst().orElseThrow()
                .getChildren().get(0);
        assertNull(unassignedTaskNode.getAssignedUser());
    }

    @Test
    void dashboardMethodsReturnAssignedNodesUnassignedBacklogAndBottlenecks() {
        Integer leaderId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Leader'", Integer.class);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", leaderId);

        // Initially Task A1 + 2 SubTasks are all unassigned (3 items in backlog)
        List<Node> initialBacklog = projectService.getUnassignedTasks(session);
        assertEquals(3, initialBacklog.size());

        // Assign Task A1 to Leader -> Leader gets 1 node in findUsers, 2 subtasks remain in backlog
        assertTrue(projectService.assignUserToTask(task1Id, leaderId));

        List<Node> assignedNodes = projectService.findUsers(session);
        assertEquals(1, assignedNodes.size());
        assertEquals("Task A1", assignedNodes.get(0).getItem().title());

        assertEquals(2, projectService.getUnassignedTasks(session).size());

        // Different organization with no projects sees an empty backlog
        MockHttpSession otherOrgSession = new MockHttpSession();
        otherOrgSession.setAttribute("organization_id", 999);
        assertTrue(projectService.getUnassignedTasks(otherOrgSession).isEmpty());
        assertTrue(projectService.getUnassignedTasks(new MockHttpSession()).isEmpty());

        // Task A1 has end_date 2026-02-20 (< CURRENT_DATE) and status IN_PROGRESS -> appears in bottlenecks
        List<Task> bottlenecks = projectService.findBottleNecks(session);
        assertEquals(1, bottlenecks.size());
        assertEquals("Task A1", bottlenecks.get(0).title());
    }

    @Test
    void getUsersWithSkillsHandlesMissingSessionOrgAndRejectsCrossOrgAssignments() {
        assertTrue(projectService.getUsersWithSkills(new MockHttpSession()).isEmpty());

        MockHttpSession orgSession = new MockHttpSession();
        orgSession.setAttribute("organization_id", 1);
        assertEquals(1, projectService.getUsersWithSkills(orgSession).size());

        // Create second organization + user and verify cross-org assignment is blocked
        jdbcTemplate.update("INSERT INTO ORGANIZATION (name, cvr_number) VALUES ('Other Org', '99999999')");
        Integer org2Id = jdbcTemplate.queryForObject("SELECT id FROM ORGANIZATION WHERE name = 'Other Org'", Integer.class);
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (?, 'Outsider', 'outsider@otherorg.com', 'hash', 'Outsider User', 'EMPLOYEE')
                """, org2Id);
        Integer outsiderId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Outsider'", Integer.class);

        assertFalse(projectService.assignUserToTask(task1Id, outsiderId));
        assertFalse(projectService.assignUserToTask(99999, outsiderId));
    }

    @Test
    void getSkillsReturnsOrganizationSkillsAndEmptyWithoutSessionOrg() {
        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (1, 'Java'), (1, 'SQL')");

        assertTrue(projectService.getSkills(new MockHttpSession()).isEmpty());

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        List<Skill> skills = projectService.getSkills(session);
        assertEquals(2, skills.size());
    }

    @Test
    void processPlanItemCreatesAllFourLevelsAndRejectsInvalidInputs() {
        Integer leaderId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Leader'", Integer.class);
        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (1, 'Java')");
        Integer skillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'Java'", Integer.class);

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        // 1. PROJECT: rejects null PL or missing org in session, succeeds with valid inputs
        assertFalse(projectService.processPlanItem("PROJECT", null, "Bad Project",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 1), "Desc", null, null, null, null, session));
        assertFalse(projectService.processPlanItem("PROJECT", null, "No Org Project",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 1), "Desc", leaderId, null, null, null, new MockHttpSession()));
        assertTrue(projectService.processPlanItem("PROJECT", null, "Created Service Project",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 1), "Desc", leaderId, null, null, null, session));

        Integer createdProjectId = jdbcTemplate.queryForObject(
                "SELECT id FROM PROJECT WHERE name = 'Created Service Project'", Integer.class);
        assertNotNull(createdProjectId);

        // 2. SUB_PROJECT: rejects null parentId, succeeds under createdProjectId
        assertFalse(projectService.processPlanItem("SUB_PROJECT", null, "Orphan SubProject",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15), "Desc", null, null, null, null, session));
        assertTrue(projectService.processPlanItem("SUB_PROJECT", createdProjectId, "Created SubProject",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 15), "Desc", null, null, null, null, session));

        Integer createdSubProjectId = jdbcTemplate.queryForObject(
                "SELECT id FROM SUB_PROJECT WHERE name = 'Created SubProject'", Integer.class);
        assertNotNull(createdSubProjectId);

        // 3. TASK: rejects null parentId or null hours, succeeds with BigDecimal hours and skill
        assertFalse(projectService.processPlanItem("TASK", null, "Orphan Task",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 10), "Desc", null, new BigDecimal("5.25"), skillId, null, session));
        assertFalse(projectService.processPlanItem("TASK", createdSubProjectId, "No Hours Task",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 10), "Desc", null, null, skillId, null, session));
        assertTrue(projectService.processPlanItem("TASK", createdSubProjectId, "Created Task",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 10), "Desc", null, new BigDecimal("5.25"), skillId, null, session));

        Integer createdTaskId = jdbcTemplate.queryForObject(
                "SELECT id FROM TASK WHERE title = 'Created Task'", Integer.class);
        assertNotNull(createdTaskId);

        // 4. SUB_TASK: rejects null parentId or null hours, succeeds under createdTaskId
        assertFalse(projectService.processPlanItem("SUB_TASK", null, "Orphan SubTask",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 5), null, null, new BigDecimal("2.75"), null, null, session));
        assertFalse(projectService.processPlanItem("SUB_TASK", createdTaskId, "No Hours SubTask",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 5), null, null, null, null, null, session));
        assertTrue(projectService.processPlanItem("SUB_TASK", createdTaskId, "Created SubTask",
                LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 5), null, null, new BigDecimal("2.75"), skillId, null, session));

        // 5. Unknown type returns false
        assertFalse(projectService.processPlanItem("INVALID_TYPE", createdProjectId, "Unknown",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5), "Desc", leaderId, BigDecimal.ONE, null, null, session));

        Node createdTree = projectService.getProjectTree(createdProjectId);
        assertNotNull(createdTree);
        assertEquals(1, createdTree.getChildren().size());
        assertEquals(1, createdTree.getChildren().get(0).getChildren().size());
        assertEquals(1, createdTree.getChildren().get(0).getChildren().get(0).getChildren().size());
    }

    @Test
    void deletePlanItemDeletesAllTypesAndRejectsInvalidInputs() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        assertFalse(projectService.deletePlanItem(null, projectId, session));
        assertFalse(projectService.deletePlanItem("PROJECT", null, session));
        assertFalse(projectService.deletePlanItem("UNKNOWN", projectId, session));

        Integer subTaskId = jdbcTemplate.queryForObject("SELECT id FROM SUB_TASK WHERE title = 'SubTask A1-1'", Integer.class);
        assertTrue(projectService.deletePlanItem("SUB_TASK", subTaskId, session));
        assertEquals(1, projectService.getProjectTree(projectId).getChildren().get(0).getChildren().get(0).getChildren().size());

        assertTrue(projectService.deletePlanItem("TASK", task1Id, session));
        assertTrue(projectService.getProjectTree(projectId).getChildren().get(0).getChildren().isEmpty());

        assertTrue(projectService.deletePlanItem("SUB_PROJECT", subProject1Id, session));
        assertEquals(1, projectService.getProjectTree(projectId).getChildren().size());

        assertTrue(projectService.deletePlanItem("PROJECT", projectId, session));
        assertNull(projectService.getProjectTree(projectId));
    }
}

package Repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import projectplanner.Model.Project;
import projectplanner.Model.SubProject;
import projectplanner.Model.SubTask;
import projectplanner.Model.Task;
import projectplanner.ProjectPlannerApplication;
import projectplanner.Repository.ProjectRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class ProjectRepositoryTest {

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int projectId;
    private int subProjectId;
    private int taskId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Chef', 'chef@testorganization.com', 'hash', 'Chef User', 'CHEF')
                """);
        Integer userId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Chef'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO PROJECT (organization_id, project_leader_id, name, description, start_date, end_date, status)
                VALUES (1, ?, 'Project Alpha', 'Main project', '2026-01-01', '2026-12-31', 'IN_PROGRESS')
                """, userId);
        projectId = jdbcTemplate.queryForObject("SELECT id FROM PROJECT WHERE name = 'Project Alpha'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_PROJECT (project_id, name, description, start_date, end_date, status)
                VALUES (?, 'SubProject 1', 'First subproject', '2026-01-01', '2026-06-30', 'IN_PROGRESS')
                """, projectId);
        subProjectId = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'SubProject 1'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO TASK (sub_project_id, title, description, estimated_hours, start_date, end_date, status)
                VALUES (?, 'Task 1', 'First task', 10.50, '2026-01-10', '2026-02-10', 'NOT_STARTED')
                """, subProjectId);
        taskId = jdbcTemplate.queryForObject("SELECT id FROM TASK WHERE title = 'Task 1'", Integer.class);

        jdbcTemplate.update("""
                INSERT INTO SUB_TASK (task_id, title, estimated_hours, start_date, end_date, status)
                VALUES (?, 'SubTask 1', 3.25, '2026-01-12', '2026-01-20', 'NOT_STARTED')
                """, taskId);
    }

    @Test
    void findAllProjectReturnsProjectsForOrganizationInSession() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        List<Project> projects = projectRepository.findAllProject(session);
        assertEquals(1, projects.size());
        assertEquals(projectId, projects.get(0).id());
        assertEquals("Project Alpha", projects.get(0).title());
        assertEquals(LocalDate.of(2026, 1, 1), projects.get(0).startDate());
        assertEquals(LocalDate.of(2026, 12, 31), projects.get(0).endDate());

        MockHttpSession otherOrgSession = new MockHttpSession();
        otherOrgSession.setAttribute("organization_id", 999);
        assertTrue(projectRepository.findAllProject(otherOrgSession).isEmpty());
    }

    @Test
    void findProjectByIdReturnsMappedProjectOrNullWhenMissing() {
        Project project = projectRepository.findProjectById(projectId);
        assertNotNull(project);
        assertEquals(projectId, project.id());
        assertEquals("Project Alpha", project.title());
        assertEquals(LocalDate.of(2026, 1, 1), project.startDate());
        assertEquals(LocalDate.of(2026, 12, 31), project.endDate());

        assertNull(projectRepository.findProjectById(9999));
    }

    @Test
    void findSubProjectsReturnsSubProjectsForProject() {
        List<SubProject> subProjects = projectRepository.findSubProjects(projectId);
        assertEquals(1, subProjects.size());
        SubProject subProject = subProjects.get(0);
        assertEquals(subProjectId, subProject.id());
        assertEquals(projectId, subProject.projectId());
        assertEquals("SubProject 1", subProject.title());

        assertTrue(projectRepository.findSubProjects(9999).isEmpty());
    }

    @Test
    void findTasksReturnsTasksJoinedAcrossSubProjects() {
        List<Task> tasks = projectRepository.findTasks(projectId);
        assertEquals(1, tasks.size());
        Task task = tasks.get(0);
        assertEquals(taskId, task.id());
        assertEquals(subProjectId, task.subProjectId());
        assertEquals("Task 1", task.title());
        assertEquals(new BigDecimal("10.50"), task.estimatedHours());

        assertTrue(projectRepository.findTasks(9999).isEmpty());
    }

    @Test
    void findSubTasksReturnsSubTasksJoinedAcrossTasksAndSubProjects() {
        List<SubTask> subTasks = projectRepository.findSubTasks(projectId);
        assertEquals(1, subTasks.size());
        SubTask subTask = subTasks.get(0);
        assertEquals(taskId, subTask.taskId());
        assertEquals("SubTask 1", subTask.title());
        assertEquals(new BigDecimal("3.25"), subTask.estimatedHours());

        assertTrue(projectRepository.findSubTasks(9999).isEmpty());
    }

    @Test
    void findUsersWithSkillsAndAssignToTaskAndSubTask() {
        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (1, 'Java'), (1, 'SQL')");
        Integer javaSkillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'Java'", Integer.class);
        Integer sqlSkillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'SQL'", Integer.class);
        Integer chefId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Chef'", Integer.class);

        jdbcTemplate.update("INSERT INTO USER_SKILL (user_id, skill_id) VALUES (?, ?), (?, ?)",
                chefId, javaSkillId, chefId, sqlSkillId);

        var users = projectRepository.findUsersWithSkillsByOrg(1);
        assertEquals(1, users.size());
        assertEquals(chefId, users.get(0).id());
        assertEquals(2, users.get(0).skills().size());
        assertTrue(users.get(0).hasSkill(javaSkillId));
        assertTrue(users.get(0).hasSkill(sqlSkillId));

        Integer subTaskId = jdbcTemplate.queryForObject("SELECT id FROM SUB_TASK WHERE title = 'SubTask 1'", Integer.class);
        assertEquals(1, projectRepository.assignUserToTask(taskId, chefId));
        assertEquals(1, projectRepository.assignUserToSubTask(subTaskId, chefId));

        Task updatedTask = projectRepository.findTasks(projectId).get(0);
        SubTask updatedSubTask = projectRepository.findSubTasks(projectId).get(0);
        assertEquals(chefId, updatedTask.assignedUserId());
        assertEquals(chefId, updatedSubTask.assignedUserId());
    }
}

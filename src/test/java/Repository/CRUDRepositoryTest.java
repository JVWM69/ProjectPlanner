package Repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import projectplanner.Model.Skill;
import projectplanner.ProjectPlannerApplication;
import projectplanner.Repository.CRUDRepository;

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
class CRUDRepositoryTest {

    @Autowired
    private CRUDRepository crudRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int leaderId;
    private int skillId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Chef', 'chef@testorganization.com', 'hash', 'Chef User', 'CHEF')
                """);
        leaderId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Chef'", Integer.class);

        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (1, 'Java & Spring')");
        skillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'Java & Spring'", Integer.class);
    }

    @Test
    void findSkillsReturnsSkillsScopedToSessionOrganization() {
        jdbcTemplate.update("INSERT INTO ORGANIZATION (name, cvr_number) VALUES ('Other Org', '99887766')");
        Integer otherOrgId = jdbcTemplate.queryForObject("SELECT id FROM ORGANIZATION WHERE name = 'Other Org'", Integer.class);
        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (?, 'Other Skill')", otherOrgId);

        assertTrue(crudRepository.findSkills(new MockHttpSession()).isEmpty());

        MockHttpSession org1Session = new MockHttpSession();
        org1Session.setAttribute("organization_id", 1);

        List<Skill> skills = crudRepository.findSkills(org1Session);
        assertEquals(1, skills.size());
        assertEquals(skillId, skills.get(0).id());
        assertEquals("Java & Spring", skills.get(0).name());
    }

    @Test
    void newProjectInsertsProjectForSessionOrganizationAndRejectsMissingSessionOrg() {
        assertFalse(crudRepository.newProject(
                "Missing Org",
                LocalDate.of(2026, 4, 1),
                LocalDate.of(2026, 5, 1),
                "Should not insert",
                leaderId,
                new MockHttpSession()
        ));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        assertTrue(crudRepository.newProject(
                "New CRUD Project",
                LocalDate.of(2026, 4, 1),
                LocalDate.of(2026, 5, 15),
                "Created via CRUDRepository",
                leaderId,
                session
        ));

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT * FROM PROJECT WHERE name = ?", "New CRUD Project"
        );
        assertEquals(1, row.get("organization_id"));
        assertEquals(leaderId, row.get("project_leader_id"));
        assertEquals("Created via CRUDRepository", row.get("description"));
        assertEquals("NOT_STARTED", row.get("status"));
    }

    @Test
    void newSubProjectTaskAndSubTaskInsertHierarchyAndRejectNullRequiredArguments() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        assertTrue(crudRepository.newProject(
                "Parent Project",
                LocalDate.of(2026, 4, 1),
                LocalDate.of(2026, 6, 30),
                "Parent",
                leaderId,
                session
        ));
        Integer projectId = jdbcTemplate.queryForObject(
                "SELECT id FROM PROJECT WHERE name = 'Parent Project'", Integer.class
        );

        // SubProject validation & insert
        assertFalse(crudRepository.newSubProject(null, "Invalid SP", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 5, 1), "Desc"));
        assertTrue(crudRepository.newSubProject(projectId, "CRUD SubProject", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 5, 1), "SP Desc"));

        Integer subProjectId = jdbcTemplate.queryForObject(
                "SELECT id FROM SUB_PROJECT WHERE name = 'CRUD SubProject'", Integer.class
        );
        assertNotNull(subProjectId);

        // Task validation & insert (with skill and without skill)
        assertFalse(crudRepository.newTask(null, "No Parent", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 10), "Desc", new BigDecimal("6.50"), skillId));
        assertFalse(crudRepository.newTask(subProjectId, "No Hours", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 10), "Desc", null, skillId));

        assertTrue(crudRepository.newTask(subProjectId, "CRUD Task With Skill", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 10), "Task Desc", new BigDecimal("6.50"), skillId));
        assertTrue(crudRepository.newTask(subProjectId, "CRUD Task No Skill", LocalDate.of(2026, 4, 3), LocalDate.of(2026, 4, 12), null, new BigDecimal("4.25"), null));

        Map<String, Object> taskRow = jdbcTemplate.queryForMap(
                "SELECT * FROM TASK WHERE title = ?", "CRUD Task With Skill"
        );
        Integer taskId = (Integer) taskRow.get("id");
        assertEquals(subProjectId, taskRow.get("sub_project_id"));
        assertEquals(skillId, taskRow.get("required_skill_id"));
        assertEquals(new BigDecimal("6.50"), taskRow.get("estimated_hours"));

        Map<String, Object> optionalSkillTaskRow = jdbcTemplate.queryForMap(
                "SELECT * FROM TASK WHERE title = ?", "CRUD Task No Skill"
        );
        assertNull(optionalSkillTaskRow.get("required_skill_id"));

        // SubTask validation & insert
        assertFalse(crudRepository.newSubTask(null, "No Parent ST", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 5), new BigDecimal("2.25"), skillId));
        assertFalse(crudRepository.newSubTask(taskId, "No Hours ST", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 5), null, skillId));
        assertTrue(crudRepository.newSubTask(taskId, "CRUD SubTask", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 5), new BigDecimal("2.25"), null));

        Map<String, Object> subTaskRow = jdbcTemplate.queryForMap(
                "SELECT * FROM SUB_TASK WHERE title = ?", "CRUD SubTask"
        );
        assertEquals(taskId, subTaskRow.get("task_id"));
        assertNull(subTaskRow.get("required_skill_id"));
        assertEquals(new BigDecimal("2.25"), subTaskRow.get("estimated_hours"));
    }

    @Test
    void deleteMethodsRemoveItemsCascadeChildrenAndRespectOrgScope() {
        MockHttpSession org1Session = new MockHttpSession();
        org1Session.setAttribute("organization_id", 1);

        assertTrue(crudRepository.newProject("Delete Project", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 5, 1), "Desc", leaderId, org1Session));
        Integer projectId = jdbcTemplate.queryForObject("SELECT id FROM PROJECT WHERE name = 'Delete Project'", Integer.class);
        assertTrue(crudRepository.newSubProject(projectId, "Delete SP", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 20), "Desc"));
        Integer subProjectId = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'Delete SP'", Integer.class);
        assertTrue(crudRepository.newTask(subProjectId, "Delete Task", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 10), "Desc", new BigDecimal("4.00"), skillId));
        Integer taskId = jdbcTemplate.queryForObject("SELECT id FROM TASK WHERE title = 'Delete Task'", Integer.class);
        assertTrue(crudRepository.newSubTask(taskId, "Delete SubTask", LocalDate.of(2026, 4, 2), LocalDate.of(2026, 4, 5), new BigDecimal("2.00"), null));
        Integer subTaskId = jdbcTemplate.queryForObject("SELECT id FROM SUB_TASK WHERE title = 'Delete SubTask'", Integer.class);

        // Delete SubTask
        assertTrue(crudRepository.deleteSubTask(subTaskId));
        assertFalse(crudRepository.deleteSubTask(subTaskId));

        // Delete Task
        assertTrue(crudRepository.deleteTask(taskId));
        assertFalse(crudRepository.deleteTask(taskId));

        // Delete SubProject
        assertTrue(crudRepository.deleteSubProject(subProjectId));
        assertFalse(crudRepository.deleteSubProject(subProjectId));

        // Missing org session or wrong org cannot delete project
        assertFalse(crudRepository.deleteProject(projectId, new MockHttpSession()));
        MockHttpSession otherOrgSession = new MockHttpSession();
        otherOrgSession.setAttribute("organization_id", 999);
        assertFalse(crudRepository.deleteProject(projectId, otherOrgSession));

        // Valid org deletes project
        assertTrue(crudRepository.deleteProject(projectId, org1Session));
        assertFalse(crudRepository.deleteProject(projectId, org1Session));
    }
}

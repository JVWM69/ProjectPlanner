package projectplanner.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import projectplanner.Model.Node;
import projectplanner.Model.Skill;
import projectplanner.ProjectPlannerApplication;
import projectplanner.dto.UserDTO;
import projectplanner.service.ProjectService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class CRUDControllerTest {

    @Autowired
    private CRUDController crudController;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int leaderId;
    private int skillId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO `USER` (organization_id, username, email, password_hash, full_name, role)
                VALUES (1, 'Leader', 'leader@testorganization.com', 'hash', 'Project Leader', 'PL')
                """);
        leaderId = jdbcTemplate.queryForObject("SELECT id FROM `USER` WHERE username = 'Leader'", Integer.class);

        jdbcTemplate.update("INSERT INTO SKILL (organization_id, name) VALUES (1, 'Frontend & UI')");
        skillId = jdbcTemplate.queryForObject("SELECT id FROM SKILL WHERE name = 'Frontend & UI'", Integer.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void showAddPlanItemPopulatesModelWithTypeParentIdUsersAndSkills() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", leaderId);
        Model model = new ExtendedModelMap();

        String view = crudController.showAddPlanItem("TASK", 42, session, model);

        assertEquals("add-planitem", view);
        assertEquals("TASK", model.getAttribute("type"));
        assertEquals(42, model.getAttribute("parentId"));

        List<UserDTO> users = (List<UserDTO>) model.getAttribute("users");
        List<Skill> skills = (List<Skill>) model.getAttribute("skills");
        assertNotNull(users);
        assertNotNull(skills);
        assertEquals(1, users.size());
        assertEquals(leaderId, users.get(0).id());
        assertEquals(1, skills.size());
        assertEquals(skillId, skills.get(0).id());
    }

    @Test
    void addPlanItemCreatesAllFourLevelsEndToEndAndRedirectsToProject() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", leaderId);

        // 1. Create PROJECT
        String projectView = crudController.AddPlanItem(
                "PROJECT", null, session, new ExtendedModelMap(),
                "End-to-End Project",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 7, 1),
                "Project description",
                leaderId,
                null, null, null
        );
        assertEquals("redirect:/project", projectView);
        Integer projectId = jdbcTemplate.queryForObject(
                "SELECT id FROM PROJECT WHERE name = 'End-to-End Project'", Integer.class
        );
        assertNotNull(projectId);

        // 2. Create SUB_PROJECT under projectId
        String subProjectView = crudController.AddPlanItem(
                "SUB_PROJECT", projectId, session, new ExtendedModelMap(),
                "End-to-End SubProject",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 6, 1),
                "SubProject description",
                null, null, null, null
        );
        assertEquals("redirect:/project", subProjectView);
        Integer subProjectId = jdbcTemplate.queryForObject(
                "SELECT id FROM SUB_PROJECT WHERE name = 'End-to-End SubProject'", Integer.class
        );
        assertNotNull(subProjectId);

        // 3. Create TASK under subProjectId
        String taskView = crudController.AddPlanItem(
                "TASK", subProjectId, session, new ExtendedModelMap(),
                "End-to-End Task",
                LocalDate.of(2026, 5, 2),
                LocalDate.of(2026, 5, 15),
                "Task description",
                null, new BigDecimal("7.50"), skillId, null
        );
        assertEquals("redirect:/project", taskView);
        Integer taskId = jdbcTemplate.queryForObject(
                "SELECT id FROM TASK WHERE title = 'End-to-End Task'", Integer.class
        );
        assertNotNull(taskId);

        // 4. Create SUB_TASK under taskId
        String subTaskView = crudController.AddPlanItem(
                "SUB_TASK", taskId, session, new ExtendedModelMap(),
                "End-to-End SubTask",
                LocalDate.of(2026, 5, 3),
                LocalDate.of(2026, 5, 8),
                null,
                null, new BigDecimal("3.75"), null, null
        );
        assertEquals("redirect:/project", subTaskView);

        // Verify full 4-level tree built from created rows
        Node tree = projectService.getProjectTree(projectId);
        assertNotNull(tree);
        assertEquals("End-to-End Project", tree.getItem().title());
        assertEquals(1, tree.getChildren().size());
        Node spNode = tree.getChildren().get(0);
        assertEquals("End-to-End SubProject", spNode.getItem().title());
        assertEquals(1, spNode.getChildren().size());
        Node taskNode = spNode.getChildren().get(0);
        assertEquals("End-to-End Task", taskNode.getItem().title());
        assertEquals(1, taskNode.getChildren().size());
        assertEquals("End-to-End SubTask", taskNode.getChildren().get(0).getItem().title());
    }

    @Test
    @SuppressWarnings("unchecked")
    void addPlanItemReturnsFormViewAndRepopulatesModelOnFailure() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", leaderId);
        Model model = new ExtendedModelMap();

        // Missing projectLeaderId for PROJECT fails validation and re-renders form with dropdown data intact
        String view = crudController.AddPlanItem(
                "PROJECT", null, session, model,
                "Invalid Project",
                LocalDate.of(2026, 5, 1),
                LocalDate.of(2026, 6, 1),
                "Missing leader",
                null, null, null, null
        );

        assertEquals("add-planitem", view);
        assertEquals("PROJECT", model.getAttribute("type"));
        assertNull(model.getAttribute("parentId"));
        assertEquals(1, ((List<UserDTO>) model.getAttribute("users")).size());
        assertEquals(1, ((List<Skill>) model.getAttribute("skills")).size());
    }

    @Test
    void deletePlanItemDeletesItemsAndRedirectsToTreeOrProjectList() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", leaderId);

        crudController.AddPlanItem("PROJECT", null, session, new ExtendedModelMap(),
                "Delete Flow Project", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 7, 1),
                "Desc", leaderId, null, null, null);
        Integer projectId = jdbcTemplate.queryForObject("SELECT id FROM PROJECT WHERE name = 'Delete Flow Project'", Integer.class);

        crudController.AddPlanItem("SUB_PROJECT", projectId, session, new ExtendedModelMap(),
                "Delete Flow SP", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 6, 1),
                "Desc", null, null, null, null);
        Integer subProjectId = jdbcTemplate.queryForObject("SELECT id FROM SUB_PROJECT WHERE name = 'Delete Flow SP'", Integer.class);

        crudController.AddPlanItem("TASK", subProjectId, session, new ExtendedModelMap(),
                "Delete Flow Task", LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 10),
                "Desc", null, new BigDecimal("4.00"), skillId, null);
        Integer taskId = jdbcTemplate.queryForObject("SELECT id FROM TASK WHERE title = 'Delete Flow Task'", Integer.class);

        crudController.AddPlanItem("SUB_TASK", taskId, session, new ExtendedModelMap(),
                "Delete Flow SubTask", LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 5),
                null, null, new BigDecimal("2.00"), null, null);
        Integer subTaskId = jdbcTemplate.queryForObject("SELECT id FROM SUB_TASK WHERE title = 'Delete Flow SubTask'", Integer.class);

        assertEquals("redirect:/project/" + projectId, crudController.deletePlanItem("SUB_TASK", subTaskId, projectId, session));
        assertEquals("redirect:/project/" + projectId, crudController.deletePlanItem("TASK", taskId, projectId, session));
        assertEquals("redirect:/project/" + projectId, crudController.deletePlanItem("SUB_PROJECT", subProjectId, projectId, session));
        assertTrue(projectService.getProjectTree(projectId).getChildren().isEmpty());

        assertEquals("redirect:/project", crudController.deletePlanItem("PROJECT", projectId, projectId, session));
        assertNull(projectService.getProjectTree(projectId));
    }

    @Test
    void crudEndpointsRedirectToLoginWhenUserNotInSession() {
        MockHttpSession emptySession = new MockHttpSession();
        assertEquals("redirect:/login", crudController.showAddPlanItem("PROJECT", null, emptySession, new ExtendedModelMap()));
        assertEquals("redirect:/login", crudController.AddPlanItem("PROJECT", null, emptySession, new ExtendedModelMap(),
                "No Auth", LocalDate.of(2026, 5, 1), LocalDate.of(2026, 6, 1), "Desc", leaderId, null, null, null));
        assertEquals("redirect:/login", crudController.deletePlanItem("PROJECT", 1, 1, emptySession));
    }
}

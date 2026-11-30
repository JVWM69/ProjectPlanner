package projectplanner.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.ui.ModelMap;
import projectplanner.Model.Node;
import projectplanner.Model.Project;
import projectplanner.ProjectPlannerApplication;

import java.util.List;
import java.util.Map;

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
    void pickTreePopulatesModelWithProjectsMapAndReturnsProjectsView() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        ModelMap model = new ModelMap();

        String view = projectController.pickTree(session, model);

        assertEquals("projects", view);
        Object attribute = model.get("projects");
        assertNotNull(attribute);
        assertInstanceOf(Map.class, attribute);

        Map<Integer, List<Project>> projectsMap = (Map<Integer, List<Project>>) attribute;
        assertTrue(projectsMap.containsKey(projectId));
    }

    @Test
    void getTreePopulatesModelWithProjectTreeNodeAndReturnsProjectsView() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        ModelMap model = new ModelMap();

        String view = projectController.getTree(projectId, session, model);

        assertEquals("projects", view);
        Object attribute = model.get("projects");
        assertNotNull(attribute);
        assertInstanceOf(Node.class, attribute);

        Node projectNode = (Node) attribute;
        assertEquals(projectId, projectNode.getItem().id());
        assertEquals("Controller Project", projectNode.getItem().title());
        assertEquals(1, projectNode.getChildren().size());
        assertEquals("Phase 1", projectNode.getChildren().get(0).getItem().title());
    }
}

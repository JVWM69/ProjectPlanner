package projectplanner.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.ui.ModelMap;
import projectplanner.ProjectPlannerApplication;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class UserControllerTest {

    @Autowired
    private UserController userController;

    @Test
    void register() {
        ModelMap model = new ModelMap();
        String view = userController.register("William", "54321", "William@hotmail.com", "New Org", "87654321", model);

        assertEquals("login", view);
        assertEquals("William", model.get("username"));
    }

    @Test
    void registerFailureRedirectsToRoot() {
        ModelMap model = new ModelMap();
        String view = userController.register("", "", "", "", "", model);

        assertEquals("redirect:/", view);
        assertEquals("Username already taken", model.get("error"));
    }

    @Test
    void registerMember() {
        ModelMap model = new ModelMap();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        String view = userController.registerMember("Member1", "54321", "member1@hotmail.com", model, session);

        assertEquals("login", view);
        assertEquals("Member1", model.get("username"));
    }

    @Test
    void login() {
        ModelMap model = new ModelMap();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        userController.registerMember("William", "54321", "William@hotmail.com", model, session);

        MockHttpSession loginSession = new MockHttpSession();
        ModelMap loginModel = new ModelMap();
        String view = userController.login("William", "54321", "William@hotmail.com", loginSession, loginModel);

        assertEquals("redirect:/", view);
        assertEquals("William", loginModel.get("username"));
        assertNotNull(loginSession.getAttribute("user_id"));
        assertEquals(1, loginSession.getAttribute("organization_id"));
    }

    @Test
    void getLogin() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String view = userController.getLogin(response);

        assertEquals("login", view);
        assertEquals("public, max-age=300", response.getHeader("Cache-Control"));
    }

    @Test
    void getRegister() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String view = userController.getRegister(response);

        assertEquals("register", view);
        assertEquals("public, max-age=300", response.getHeader("Cache-Control"));
    }
}

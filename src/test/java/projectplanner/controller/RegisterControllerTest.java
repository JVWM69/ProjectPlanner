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
class RegisterControllerTest {

    @Autowired
    private RegisterController registerController;

    @Test
    void register() {
        ModelMap model = new ModelMap();
        String view = registerController.register("William", "54321", "New Org", "87654321", model);

        assertEquals("login", view);
        assertEquals("William", model.get("username"));
    }

    @Test
    void registerFailureRedirectsToRoot() {
        ModelMap model = new ModelMap();
        String view = registerController.register("", "", "", "", model);

        assertEquals("redirect:/", view);
        assertEquals("Registration failed", model.get("error"));
    }

    @Test
    void registerUser() {
        ModelMap model = new ModelMap();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", 1);
        String view = registerController.registerMember("Member1", "54321", model, session);
        String view = registerController.registerUser("User1", "54321", model, session);

        assertEquals("login", view);
        assertEquals("User1", model.get("username"));
    }

    @Test
    void registerUserFailureRedirectsToRoot() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        session.setAttribute("user_id", 1);

        ModelMap errorModel = new ModelMap();
        String view = registerController.registerUser("", "54321", errorModel, session);

        assertEquals("redirect:/", view);
        assertEquals("Registration failed", errorModel.get("error"));
    }

    @Test
    void getRegister() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String view = registerController.getRegister(response);

        assertEquals("register", view);
        assertEquals("public, max-age=300", response.getHeader("Cache-Control"));
    }

    @Test
    void getRegisterUser() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user_id", 1);
        String view = registerController.getRegisterMember(response, session);

        assertEquals("registerUser", view);
        assertEquals("public, max-age=300", response.getHeader("Cache-Control"));
        assertEquals("redirect:/login", registerController.getRegisterMember(response, new MockHttpSession()));
    }
}

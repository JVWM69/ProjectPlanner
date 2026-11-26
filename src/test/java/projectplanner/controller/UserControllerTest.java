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
        String view = userController.register("William", "54321", "New Org", "87654321", model);

        assertEquals("login", view);
        assertEquals("William", model.get("username"));
    }

    @Test
    void registerFailureRedirectsToRoot() {
        ModelMap model = new ModelMap();
        String view = userController.register("", "", "", "", model);

        assertEquals("redirect:/", view);
        assertEquals("Username already taken", model.get("error"));
    }

    @Test
    void registerMember() {
        ModelMap model = new ModelMap();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        String view = userController.registerMember("Member1", "54321", model, session);

        assertEquals("login", view);
        assertEquals("Member1", model.get("username"));
    }

    @Test
    void registerMemberFailureRedirectsToRoot() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        userController.registerMember("Member1", "54321", new ModelMap(), session);

        ModelMap duplicateModel = new ModelMap();
        String view = userController.registerMember("Member1", "54321", duplicateModel, session);

        assertEquals("redirect:/", view);
        assertEquals("Username already taken", duplicateModel.get("error"));
    }

    @Test
    void registerChefThenLoginAndRegisterMemberEndToEnd() {
        // 1. Register new organization + CHEF
        ModelMap registerModel = new ModelMap();
        assertEquals("login", userController.register("ChefJensen", "secret", "Acme Corp", null, registerModel));

        // 2. Log in as CHEF (populates organization_id and organization_name in session)
        MockHttpSession chefSession = new MockHttpSession();
        ModelMap loginModel = new ModelMap();
        String loginView = userController.login("ChefJensen", "secret", "chefjensen@acmecorp.com", chefSession, loginModel);
        assertEquals("redirect:/", loginView);
        assertEquals("Acme Corp", chefSession.getAttribute("organization_name"));
        assertNotNull(chefSession.getAttribute("organization_id"));

        // 3. Register an EMPLOYEE under the CHEF's organization session
        ModelMap memberModel = new ModelMap();
        String memberView = userController.registerMember("EmployeeJensen", "empPass", memberModel, chefSession);
        assertEquals("login", memberView);
        assertEquals("EmployeeJensen", memberModel.get("username"));
    }

    @Test
    void loginFailureRedirectsToRootWithoutSessionAttributes() {
        MockHttpSession loginSession = new MockHttpSession();
        ModelMap loginModel = new ModelMap();
        String view = userController.login("NonExistent", "wrong", "none@acmecorp.com", loginSession, loginModel);

        assertEquals("redirect:/", view);
        assertNull(loginSession.getAttribute("user_id"));
        assertNull(loginSession.getAttribute("organization_id"));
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

    @Test
    void getRegisterMemeber() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String view = userController.getRegisterMemeber(response);

        assertEquals("registerMember", view);
        assertEquals("public, max-age=300", response.getHeader("Cache-Control"));
    }
}

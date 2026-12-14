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
class LoginControllerTest {

    @Autowired
    private LoginController loginController;

    @Autowired
    private RegisterController registerController;

    @Test
    void getHome() {
        assertEquals("frontpage", loginController.getHome());
    }

    @Test
    void registerChefThenLoginAndRegisterUserEndToEnd() {
        // 1. Register new organization + CHEF
        ModelMap registerModel = new ModelMap();
        assertEquals("login", registerController.register("ChefJensen", "secret", "Acme Corp", null, registerModel));

        // 2. Log in as CHEF (populates organization_id and organization_name in session)
        MockHttpSession chefSession = new MockHttpSession();
        ModelMap loginModel = new ModelMap();
        String loginView = loginController.login("chefjensen@acmecorp.com", "secret", chefSession, loginModel);
        assertEquals("redirect:/dashboard", loginView);
        assertEquals("Acme Corp", chefSession.getAttribute("organization_name"));
        assertNotNull(chefSession.getAttribute("organization_id"));

        // 3. Register an EMPLOYEE under the CHEF's organization session
        ModelMap userModel = new ModelMap();
        String userView = registerController.registerUser("Employee Jensen", "EmployeeJensen", "empPass", userModel, chefSession);
        assertEquals("redirect:/dashboard", userView);
        assertEquals("EmployeeJensen", userModel.get("username"));
    }

    @Test
    void loginFailureRedirectsToRootWithoutSessionAttributes() {
        MockHttpSession loginSession = new MockHttpSession();
        ModelMap loginModel = new ModelMap();
        String view = loginController.login("none@acmecorp.com", "wrong", loginSession, loginModel);

        assertEquals("redirect:/", view);
        assertNull(loginSession.getAttribute("user_id"));
        assertNull(loginSession.getAttribute("organization_id"));
    }

    @Test
    void getLogin() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        String view = loginController.getLogin(response);

        assertEquals("login", view);
        assertEquals("public, max-age=300", response.getHeader("Cache-Control"));
    }

    @Test
    void logoutInvalidatesSessionAndRedirectsToRoot() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user_id", 1);

        String view = loginController.logout(session);

        assertEquals("redirect:/", view);
        assertTrue(session.isInvalid());
    }
}

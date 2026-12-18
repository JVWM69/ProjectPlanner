package projectplanner.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
    void registerAndLoginFlowWorksAndRejectsWrongPassword() {
        ModelMap registerModel = new ModelMap();
        assertEquals("login", registerController.register("ChefJensen", "secret", "Acme Corp", null, registerModel));

        MockHttpSession session = new MockHttpSession();
        String loginView = loginController.login("chefjensen@acmecorp.com", "secret", session, new ModelMap());
        assertEquals("redirect:/dashboard", loginView);
        assertNotNull(session.getAttribute("user_id"));

        MockHttpSession badSession = new MockHttpSession();
        String failedView = loginController.login("chefjensen@acmecorp.com", "wrong", badSession, new ModelMap());
        assertEquals("login", failedView);
        assertNull(badSession.getAttribute("user_id"));

        String logoutView = loginController.logout(session);
        assertEquals("redirect:/", logoutView);
        assertTrue(session.isInvalid());
    }

    @Test
    void registerUserRequiresLoginAndCreatesEmployee() {
        String unauthenticatedView = registerController.registerUser(
                "Employee Jensen", "EmployeeJensen", "empPass", "Java, SQL", new ModelMap(), new MockHttpSession());
        assertEquals("redirect:/login", unauthenticatedView);

        MockHttpSession chefSession = new MockHttpSession();
        chefSession.setAttribute("organization_id", 1);
        chefSession.setAttribute("user_id", 1);

        ModelMap model = new ModelMap();
        String createdView = registerController.registerUser(
                "Employee Jensen", "EmployeeJensen", "empPass", "Java, SQL", model, chefSession);
        assertEquals("redirect:/dashboard", createdView);
        assertEquals("EmployeeJensen", model.get("username"));
    }
}

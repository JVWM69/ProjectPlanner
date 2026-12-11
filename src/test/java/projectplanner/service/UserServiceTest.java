package projectplanner.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import projectplanner.ProjectPlannerApplication;
import projectplanner.exceptions.OrganizationAlreadyExistsException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Test
    void checkLogin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        userService.registerUserLogin("William", "54321", session);

        MockHttpSession loginSession = new MockHttpSession();
        int result = userService.checkLogin("william@testorganization.com", "54321", loginSession);
        assertEquals(1, result);
        assertNotNull(loginSession.getAttribute("user_id"));
        assertEquals(1, loginSession.getAttribute("organization_id"));
        assertEquals("Test Organization", loginSession.getAttribute("organization_name"));
    }

    @Test
    void checkLoginWrongPasswordReturnsMinusOne() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        userService.registerUserLogin("William", "54321", session);

        MockHttpSession loginSession = new MockHttpSession();
        int result = userService.checkLogin("william@testorganization.com", "wrongpass", loginSession);
        assertEquals(-1, result);
        assertNull(loginSession.getAttribute("user_id"));
    }

    @Test
    void registerLogin() {
        assertEquals(1, userService.registerLogin("William", "54321", "Alpha Org", "11223344"));
        assertThrows(OrganizationAlreadyExistsException.class,
                () -> userService.registerLogin("OtherUser", "54321", "Alpha Org", "11223344"));
    }

    @Test
    void registerLoginWithoutCvrNumberSucceeds() {
        assertEquals(1, userService.registerLogin("ChefSolo", "54321", "No CVR Org", null));
    }

    @Test
    void registerUserLogin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        assertEquals(1, userService.registerUserLogin("User1", "54321", session));
        assertEquals(1, userService.registerUserLogin("User1", "54321", session));
        assertEquals(-1, userService.registerUserLogin("", "54321", session));
    }
}

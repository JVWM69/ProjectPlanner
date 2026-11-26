package projectplanner.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import projectplanner.ProjectPlannerApplication;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class TimeCalculationServiceTest {

    @Autowired
    private TimeCalculationService timeCalculationService;

    @Test
    void checkLogin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        timeCalculationService.registerMemberLogin("William", "54321", session);

        MockHttpSession loginSession = new MockHttpSession();
        int result = timeCalculationService.checkLogin("william@testorganization.com", "54321", loginSession);
        assertEquals(1, result);
        assertNotNull(loginSession.getAttribute("user_id"));
        assertEquals(1, loginSession.getAttribute("organization_id"));
        assertEquals("Test Organization", loginSession.getAttribute("organization_name"));
    }

    @Test
    void checkLoginWrongPasswordReturnsMinusOne() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        timeCalculationService.registerMemberLogin("William", "54321", session);

        MockHttpSession loginSession = new MockHttpSession();
        int result = timeCalculationService.checkLogin("william@testorganization.com", "wrongpass", loginSession);
        assertEquals(-1, result);
        assertNull(loginSession.getAttribute("user_id"));
    }

    @Test
    void registerLogin() {
        assertEquals(1, timeCalculationService.registerLogin("William", "54321", "Alpha Org", "11223344"));
        assertEquals(0, timeCalculationService.registerLogin("OtherUser", "54321", "Alpha Org", "11223344"));
    }

    @Test
    void registerLoginWithoutCvrNumberSucceeds() {
        assertEquals(1, timeCalculationService.registerLogin("ChefSolo", "54321", "No CVR Org", null));
    }

    @Test
    void registerMemberLogin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        assertEquals(1, timeCalculationService.registerMemberLogin("Member1", "54321", session));
        assertEquals(1, timeCalculationService.registerMemberLogin("Member1", "54321", session));
        assertEquals(-1, timeCalculationService.registerMemberLogin("", "54321", session));
    }
}

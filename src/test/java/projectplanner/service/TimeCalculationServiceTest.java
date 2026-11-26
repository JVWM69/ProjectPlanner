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
        timeCalculationService.registerMemberLogin("William", "54321", "William@hotmail.com", session);

        MockHttpSession loginSession = new MockHttpSession();
        int result = timeCalculationService.checkLogin("William", "54321", loginSession, "William@hotmail.com");
        assertEquals(1, result);
        assertNotNull(loginSession.getAttribute("user_id"));
        assertEquals(1, loginSession.getAttribute("organization_id"));
    }

    @Test
    void registerLogin() {
        int result = timeCalculationService.registerLogin("William", "54321", "William@hotmail.com", "Alpha Org", "11223344");
        assertEquals(1, result);
    }

    @Test
    void registerMemberLogin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        int result = timeCalculationService.registerMemberLogin("Member1", "54321", "member1@hotmail.com", session);
        assertEquals(1, result);
    }
}

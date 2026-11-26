package Repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import projectplanner.ProjectPlannerApplication;
import projectplanner.Repository.UserRepository;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void loginCheck() {
        String email = "William@hotmail.com";
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        // Register first so the password is stored as a BCrypt hash in H2
        userRepository.registerMemberCheck("William", "54321", email, session);

        MockHttpSession loginSession = new MockHttpSession();
        int result = userRepository.loginCheck("William", "54321", loginSession, email);
        assertEquals(1, result);
        assertNotNull(loginSession.getAttribute("user_id"));
        assertEquals(1, loginSession.getAttribute("organization_id"));
    }

    @Test
    void loginCheckWrongPasswordReturnsMinusOne() {
        String email = "William@hotmail.com";
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        userRepository.registerMemberCheck("William", "54321", email, session);

        MockHttpSession loginSession = new MockHttpSession();
        int result = userRepository.loginCheck("William", "wrongpassword", loginSession, email);
        assertEquals(-1, result);
        assertNull(loginSession.getAttribute("user_id"));
    }

    @Test
    void registerCheck() {
        String email = "William@hotmail.com";
        int result = userRepository.registerCheck("William", "54321", email, "New Organization", "87654321");
        assertEquals(1, result);
    }

    @Test
    void registerCheckDuplicateOrganizationReturnsZero() {
        String email = "William@hotmail.com";
        // 'Test Organization' already exists in h2init.sql
        int result = userRepository.registerCheck("William", "54321", email, "Test Organization", "12345678");
        assertEquals(0, result);
    }

    @Test
    void registerMemberCheck() {
        String email = "employee@hotmail.com";
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        int result = userRepository.registerMemberCheck("Employee1", "54321", email, session);
        assertEquals(1, result);
    }

    @Test
    void registerMemberCheckDuplicateUsernameReturnsMinusOne() {
        String email = "employee@hotmail.com";
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        userRepository.registerMemberCheck("Employee1", "54321", email, session);

        int duplicateResult = userRepository.registerMemberCheck("Employee1", "54321", "other@hotmail.com", session);
        assertEquals(-1, duplicateResult);
    }
}

package Repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.jdbc.Sql;
import projectplanner.ProjectPlannerApplication;
import projectplanner.Repository.UserRepository;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = ProjectPlannerApplication.class)
@Sql(
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD,
        scripts = {"classpath:h2init.sql"}
)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void loginCheck() {
        MockHttpSession registerSession = new MockHttpSession();
        registerSession.setAttribute("organization_id", 1);
        userRepository.registerMemberCheck("William", "54321", registerSession);

        MockHttpSession loginSession = new MockHttpSession();
        int result = userRepository.loginCheck("william@testorganization.com", "54321", loginSession);
        assertEquals(1, result);
        assertNotNull(loginSession.getAttribute("user_id"));
        assertEquals(1, loginSession.getAttribute("organization_id"));
        assertEquals("Test Organization", loginSession.getAttribute("organization_name"));

        MockHttpSession caseInsensitiveSession = new MockHttpSession();
        assertEquals(1, userRepository.loginCheck("  WILLIAM@TestOrganization.COM  ", "54321", caseInsensitiveSession));
    }

    @Test
    void loginCheckWrongPasswordReturnsMinusOne() {
        MockHttpSession registerSession = new MockHttpSession();
        registerSession.setAttribute("organization_id", 1);
        userRepository.registerMemberCheck("William", "54321", registerSession);

        MockHttpSession loginSession = new MockHttpSession();
        int result = userRepository.loginCheck("william@testorganization.com", "wrongpassword", loginSession);
        assertEquals(-1, result);
        assertNull(loginSession.getAttribute("user_id"));
        assertNull(loginSession.getAttribute("organization_id"));
    }

    @Test
    void loginCheckUnknownUserReturnsMinusOne() {
        MockHttpSession loginSession = new MockHttpSession();
        int result = userRepository.loginCheck("ghost@testorganization.com", "54321", loginSession);
        assertEquals(-1, result);
        assertNull(loginSession.getAttribute("user_id"));
    }

    @Test
    void registerCheckInsertsOrgWithGeneratedIdAndChefEmail() {
        int result = userRepository.registerCheck("William", "54321", "New Organization", "87654321");
        assertEquals(1, result);

        Map<String, Object> userRow = jdbcTemplate.queryForMap(
                "SELECT * FROM `USER` WHERE username = ?", "William"
        );
        Integer newOrgId = jdbcTemplate.queryForObject(
                "SELECT id FROM ORGANIZATION WHERE name = ?", Integer.class, "New Organization"
        );
        assertNotNull(newOrgId);
        assertEquals(newOrgId, userRow.get("organization_id"));
        assertEquals("william@neworganization.com", userRow.get("email"));
        assertEquals("CHEF", userRow.get("role"));
    }

    @Test
    void registerCheckWithNullCvrNumberSucceeds() {
        int result = userRepository.registerCheck("ChefNoCvr", "54321", "Solo Org", null);
        assertEquals(1, result);

        Map<String, Object> orgRow = jdbcTemplate.queryForMap(
                "SELECT * FROM ORGANIZATION WHERE name = ?", "Solo Org"
        );
        assertNull(orgRow.get("cvr_number"));

        String email = jdbcTemplate.queryForObject(
                "SELECT email FROM `USER` WHERE username = ?", String.class, "ChefNoCvr"
        );
        assertEquals("chefnocvr@soloorg.com", email);
    }

    @Test
    void registerCheckBlankCvrOrMissingFieldsReturnsMinusOne() {
        assertEquals(-1, userRepository.registerCheck("William", "54321", "Valid Org", "   "));
        assertEquals(-1, userRepository.registerCheck("", "54321", "Valid Org", "12345678"));
        assertEquals(-1, userRepository.registerCheck("William", "", "Valid Org", "12345678"));
        assertEquals(-1, userRepository.registerCheck("William", "54321", "   ", "12345678"));
    }

    @Test
    void registerCheckDuplicateOrganizationReturnsZeroButDuplicateUsernameSucceeds() {
        // 'Test Organization' already exists in h2init.sql
        assertEquals(0, userRepository.registerCheck("William", "54321", "Test Organization", "12345678"));

        // Register a valid user, then register a new org with the same username -> both succeed with unique emails
        assertEquals(1, userRepository.registerCheck("William", "54321", "First Org", "11111111"));
        assertEquals(1, userRepository.registerCheck("William", "54321", "Second Org", "22222222"));

        String firstEmail = jdbcTemplate.queryForObject(
                "SELECT email FROM `USER` u JOIN ORGANIZATION o ON u.organization_id = o.id WHERE o.name = ?",
                String.class, "First Org"
        );
        String secondEmail = jdbcTemplate.queryForObject(
                "SELECT email FROM `USER` u JOIN ORGANIZATION o ON u.organization_id = o.id WHERE o.name = ?",
                String.class, "Second Org"
        );
        assertEquals("william@firstorg.com", firstEmail);
        assertEquals("william@secondorg.com", secondEmail);
    }

    @Test
    void registerMemberCheckCreatesEmployeeWithGeneratedEmail() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        int result = userRepository.registerMemberCheck("Employee1", "54321", session);
        assertEquals(1, result);

        Map<String, Object> userRow = jdbcTemplate.queryForMap(
                "SELECT * FROM `USER` WHERE username = ?", "Employee1"
        );
        assertEquals(1, userRow.get("organization_id"));
        assertEquals("employee1@testorganization.com", userRow.get("email"));
        assertEquals("EMPLOYEE", userRow.get("role"));
        assertEquals("Test Organization", session.getAttribute("organization_name"));
    }

    @Test
    void registerMemberCheckDuplicateUsernameGeneratesUniqueEmailAndBothCanLogin() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);
        assertEquals(1, userRepository.registerMemberCheck("Employee1", "pass1", session));
        assertEquals(1, userRepository.registerMemberCheck("Employee1", "pass2", session));

        MockHttpSession login1 = new MockHttpSession();
        MockHttpSession login2 = new MockHttpSession();
        assertEquals(1, userRepository.loginCheck("employee1@testorganization.com", "pass1", login1));
        assertEquals(1, userRepository.loginCheck("employee12@testorganization.com", "pass2", login2));
        assertNotEquals(login1.getAttribute("user_id"), login2.getAttribute("user_id"));
    }

    @Test
    void registerMemberCheckWithoutOrganizationInSessionReturnsMinusOne() {
        MockHttpSession emptySession = new MockHttpSession();
        assertEquals(-1, userRepository.registerMemberCheck("Employee1", "54321", emptySession));
    }

    @Test
    void generateEmailNormalizesWhitespaceAndCase() {
        assertEquals(
                "jensen@companyname.com",
                userRepository.generateEmail("  Jensen  ", "  Company Name  ")
        );
    }

    @Test
    void generateEmailAppendsIncrementingNumberOnCollisions() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        assertEquals("jensen@testorganization.com", userRepository.generateEmail("Jensen", "Test Organization"));

        // 1st Jensen takes jensen@testorganization.com
        userRepository.registerMemberCheck("Jensen", "54321", session);
        assertEquals("jensen2@testorganization.com", userRepository.generateEmail("Jensen", "Test Organization"));

        // 2nd Jensen takes jensen2@testorganization.com -> next should be jensen3@...
        userRepository.registerMemberCheck("Jensen", "54321", session);
        assertEquals("jensen3@testorganization.com", userRepository.generateEmail("Jensen", "Test Organization"));
    }

    @Test
    void generateEmailDoesNotFalseMatchLongerUsernamePrefix() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("organization_id", 1);

        // 'jensenberg@testorganization.com' starts with 'jensen', but 'jensen@testorganization.com' is still free
        userRepository.registerMemberCheck("Jensenberg", "54321", session);
        assertEquals("jensen@testorganization.com", userRepository.generateEmail("Jensen", "Test Organization"));
    }
}

package projectplanner.Repository;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;

@Repository
public class UserRepository {
    @Autowired
    private final JdbcTemplate db;

    public UserRepository(JdbcTemplate db) {
        this.db = db;
    }

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public int loginCheck(String email, String password, HttpSession session) {
        // first we make sure email and password aren't empty
        if (!conditionCheck(email, password)) return -1;

        // we look up the user by email and join organization so we also get the org name right away
        String sql = "SELECT u.*, o.name AS org_name FROM `USER` u JOIN ORGANIZATION o ON u.organization_id = o.id WHERE u.email = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, email.trim().toLowerCase());

        // if user wasn't found or the hashed password doesn't match we reject the login
        if (rows.size() != 1 || !passwordEncoder.matches(password, (String) rows.get(0).get("password_hash"))) {
            System.out.println("wrong password");
            return -1;
        }
        // login worked so we save user id and org info in the session for later requests
        int userId = (int) rows.get(0).get("id");
        int orgId = (int) rows.get(0).get("organization_id");
        session.setAttribute("user_id", userId);
        session.setAttribute("organization_id", orgId);
        session.setAttribute("organization_name", rows.get(0).get("org_name"));

        return 1;
    }
    @Transactional
    public int registerCheck(String username, String password, String name, String registrationNumber) {
        System.out.println("repo called" + " " + username);
        if (!organizationCheck(name, registrationNumber) || !conditionCheck(username, password)) return -1;
        // we check if an organization with that name already exists and return 0 if its taken
        String sql = "SELECT * FROM ORGANIZATION WHERE name = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, name);

        if (!rows.isEmpty()) {
            return 0;
        }

        // we insert the new organization and use KeyHolder so we can grab the auto generated id right after
        KeyHolder keyHolder = new GeneratedKeyHolder();
        db.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO ORGANIZATION (name, registration_number) VALUES (?, ?)",
                    new String[]{"id"}
            );
            ps.setString(1, name);
            ps.setString(2, registrationNumber);
            return ps;
        }, keyHolder);

        // now we hash the password generate their work email and create the first user as CEO
        int orgId = keyHolder.getKey().intValue();
        String secureHash = passwordEncoder.encode(password);
        String email = generateEmail(username, name);
        String insertUser = "INSERT INTO `USER` (organization_id, username, password_hash, email, full_name, role) VALUES (?, ?, ?, ?, ?, ?)";
        db.update(insertUser, orgId, username, secureHash, email, username, "CEO");
        return 1;
    }
    @Transactional
    public int registerUserCheck(String username, String password, HttpSession session) {
        System.out.println("repo user called" + " " + username);

        if (!conditionCheck(username, password)) return -1;
        // we check that whoever is adding a user is actually logged into an organization
        Object orgIdObj = session.getAttribute("organization_id");
        if (orgIdObj == null) return -1;
        int orgId = (int) orgIdObj;

        // if org name wasn't in session yet we quickly fetch it from db so we can build the email domain
        String orgName = (String) session.getAttribute("organization_name");
        if (orgName == null) {
            orgName = db.queryForObject("SELECT name FROM ORGANIZATION WHERE id = ?", String.class, orgId);
            session.setAttribute("organization_name", orgName);
        }
        String secureHash = passwordEncoder.encode(password);
        String email = generateEmail(username, orgName);
        String insert = "INSERT INTO `USER` (organization_id, username, password_hash, email, full_name, role) VALUES (?, ?, ?, ?, ?, ?)";
        db.update(insert, orgId, username, secureHash, email, username, "EMPLOYEE");
        return 1;
    }

    private boolean conditionCheck(String input, String password) {
        // helper to make sure neither username/email nor password is null or just spaces
        if (input == null || input.trim().isEmpty()) {
            System.out.println("input");
            return false;
        }
        if (password == null || password.trim().isEmpty()) {
            System.out.println("password");
            return false;
        }
        return true;
    }

    private boolean organizationCheck(String name, String registrationNumber) {
        // organization name has to be filled out while registration number can be null if not provided
        if (name == null || name.trim().isEmpty()) {
            System.out.println("name");
            return false;
        }
        if (registrationNumber != null && registrationNumber.trim().isEmpty()) {
            System.out.println("registrationNumber");
            return false;
        }
        return true;
    }

    public String generateEmail(String username, String orgName) {
        // we strip spaces and make everything lowercase to turn username + org into username@org.com
        String cleanUser = username.trim().toLowerCase().replaceAll("\\s+", "");
        String cleanOrg = orgName.trim().toLowerCase().replaceAll("\\s+", "");
        String domain = "@" + cleanOrg + ".com";

        List<String> existingEmails = db.queryForList(
                "SELECT email FROM `USER` WHERE email LIKE ?",
                String.class,
                cleanUser + "%" + domain
        );

        // if someone in the org already has that email we keep bumping the number on the end like jensen2 jensen3 etc
        String email = cleanUser + domain;
        int suffix = 2;
        while (existingEmails.contains(email)) {
            email = cleanUser + suffix + domain;
            suffix++;
        }
        return email;
    }
}

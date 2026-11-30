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
        if (!conditionCheck(email, password)) return -1;

        String sql = "SELECT u.*, o.name AS org_name FROM `USER` u JOIN ORGANIZATION o ON u.organization_id = o.id WHERE u.email = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, email.trim().toLowerCase());

        if (rows.size() != 1 || !passwordEncoder.matches(password, (String) rows.get(0).get("password_hash"))) {
            System.out.println("wrong password");
            return -1;
        }
        int userId = (int) rows.get(0).get("id");
        int orgID = (int) rows.get(0).get("organization_id");
        session.setAttribute("user_id", userId);
        session.setAttribute("organization_id", orgID);
        session.setAttribute("organization_name", rows.get(0).get("org_name"));

        return 1;
    }
    @Transactional
    public int registerCheck(String username, String password, String name, String cvr_number) {
        System.out.println("repo called" + " " + username);
        if (!OrgCheck(name, cvr_number) || !conditionCheck(username, password)) return -1;
        String sql = "SELECT * FROM ORGANIZATION WHERE name = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, name);

        if (!rows.isEmpty()) {
            return 0;
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        db.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO ORGANIZATION (name, cvr_number) VALUES (?, ?)",
                    new String[]{"id"}
            );
            ps.setString(1, name);
            ps.setString(2, cvr_number);
            return ps;
        }, keyHolder);

        int orgId = keyHolder.getKey().intValue();
        String secureHash = passwordEncoder.encode(password);
        String email = generateEmail(username, name);
        String insertUser = "INSERT INTO `USER` (organization_id, username, password_hash, email, full_name, role) VALUES (?, ?, ?, ?, ?, ?)";
        db.update(insertUser, orgId, username, secureHash, email, username, "CHEF");
        return 1;
    }
    @Transactional
    public int registerMemberCheck(String username, String password, HttpSession session) {
        System.out.println("repo member called" + " " + username);

        if (!conditionCheck(username, password)) return -1;
        Object orgIdObj = session.getAttribute("organization_id");
        if (orgIdObj == null) return -1;
        int orgId = (int) orgIdObj;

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

    private boolean OrgCheck(String name, String cvr_number) {
        if (name == null || name.trim().isEmpty()) {
            System.out.println("name");
            return false;
        }
        if (cvr_number != null && cvr_number.trim().isEmpty()) {
            System.out.println("cvr_number");
            return false;
        }
        return true;
    }

    public String generateEmail(String username, String orgName) {
        String cleanUser = username.trim().toLowerCase().replaceAll("\\s+", "");
        String cleanOrg = orgName.trim().toLowerCase().replaceAll("\\s+", "");
        String domain = "@" + cleanOrg + ".com";

        List<String> existingEmails = db.queryForList(
                "SELECT email FROM `USER` WHERE email LIKE ?",
                String.class,
                cleanUser + "%" + domain
        );

        String email = cleanUser + domain;
        int suffix = 2;
        while (existingEmails.contains(email)) {
            email = cleanUser + suffix + domain;
            suffix++;
        }
        return email;
    }
}

package projectplanner.Repository;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Repository;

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

    public int loginCheck(String username, String password, HttpSession session, String email) {
        if (!conditionCheck(username, password, email)) return -1;

        String sql = "SELECT u.*, o.name AS org_name FROM `USER` u JOIN ORGANIZATION o ON u.organization_id = o.id WHERE u.username = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, username);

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

    public int registerCheck(String username, String password, String name, String cvr_number) {
        System.out.println("repo called" + " " + username);
        if (!OrgCheck(name, cvr_number) || !conditionCheck(username, password, "Check")) return -1;
        String sql = "SELECT * FROM ORGANIZATION WHERE name = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, name);
        String userSql = "SELECT * FROM `USER` WHERE username = ?";
        List<Map<String, Object>> userRows = db.queryForList(userSql, username);

        if (!rows.isEmpty() || !userRows.isEmpty()) {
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

    public int registerMemberCheck(String username, String password, HttpSession session) {
        System.out.println("repo member called" + " " + username);

        if (!conditionCheck(username, password, "Check")) return -1;
        Object orgIdObj = session.getAttribute("organization_id");
        if (orgIdObj == null) return -1;
        int orgId = (int) orgIdObj;

        String sql = "SELECT * FROM `USER` WHERE username = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, username);
        if (rows.isEmpty()) {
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
        System.out.println("rows found!!");
        return -1;
    }

    private boolean conditionCheck(String username, String password, String email) {
        if (username == null || username.trim().isEmpty()) {
            System.out.println("username");
            return false;
        }
        if (password == null || password.trim().isEmpty()) {
            System.out.println("password");
            return false;
        }
        if (email == null || email.trim().isEmpty()) {
            System.out.println("email");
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

package projectplanner.Repository;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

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

    public int loginCheck(String username, String password, HttpSession session,String email) {
        if(!conditionCheck(username, password,email)) return -1;

        String sql = "SELECT * FROM `USER` WHERE username = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, username);

        if (rows.size() != 1 || !passwordEncoder.matches(password, (String) rows.get(0).get("password_hash"))) {
            System.out.println("wrong password");
            return -1;
        }
        int userId = (int) rows.get(0).get("id");
        int orgID = (int) rows.get(0).get("organization_id");
        session.setAttribute("user_id", userId);
        session.setAttribute("organization_id", orgID);


        return 1;

    }

    public int registerCheck(String username, String password, String email,String name, String cvr_number){
        System.out.println("repo called" + " " + username);
        if (!OrgCheck(name,cvr_number) || !conditionCheck(username,password,email)) return -1;
        String sql = "SELECT * FROM ORGANIZATION WHERE name = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, name);
        String userSql = "SELECT * FROM `USER` WHERE username = ?";
        List<Map<String, Object>> userRows = db.queryForList(userSql, username);
        String secureHash = passwordEncoder.encode(password);
        if (rows.isEmpty() && userRows.isEmpty() && cvr_number != null) {
            String insert = "INSERT INTO ORGANIZATION (name,cvr_number) VALUES (?, ?)";
            db.update(insert, name, cvr_number);
            int orgId = (int) db.queryForList(sql, name).get(0).get("id");
            String insertUser = "INSERT INTO `USER` (organization_id, username, password_hash, email, full_name, role) VALUES (?, ?, ?, ?, ?, ?)";
            db.update(insertUser, orgId, username, secureHash, email, username, "CHEF");
            return 1;
        }else if (rows.isEmpty() && userRows.isEmpty()){
            String insert = "INSERT INTO ORGANIZATION (name) VALUES (?)";
            db.update(insert, name);
            int orgId = (int) db.queryForList(sql, name).get(0).get("id");
            String insertUser = "INSERT INTO `USER` (organization_id, username, password_hash, email, full_name, role) VALUES (?, ?, ?, ?, ?, ?)";
            db.update(insertUser, orgId, username, secureHash, email, username, "CHEF");
            return 1;
        }

        return 0;
    }

    public int registerMemberCheck(String username, String password, String email,HttpSession session) {
        System.out.println("repo member called" + " " + username);

        if(!conditionCheck(username, password,email)) return -1;

        String sql = "SELECT * FROM `USER` WHERE username = ?";
        List<Map<String, Object>> rows = db.queryForList(sql, username);
        String secureHash = passwordEncoder.encode(password);
        if (rows.isEmpty()) {
            String insert = "INSERT INTO `USER` (organization_id, username, password_hash, email, full_name, role) VALUES (?, ?, ?, ?, ?, ?)";
            db.update(insert, session.getAttribute("organization_id"), username, secureHash, email, username, "EMPLOYEE");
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

    private boolean OrgCheck(String name,String cvr_number) {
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
}

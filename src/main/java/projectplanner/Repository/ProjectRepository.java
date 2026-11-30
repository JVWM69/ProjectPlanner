package projectplanner.Repository;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import projectplanner.Model.Project;
import projectplanner.Model.Skill;
import projectplanner.Model.SubProject;
import projectplanner.Model.SubTask;
import projectplanner.Model.Task;
import projectplanner.dto.UserDTO;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ProjectRepository {
    public record AssignmentRequirement(int organizationId, Integer requiredSkillId) {}

    private final JdbcTemplate db;

    public ProjectRepository(JdbcTemplate db) {
        this.db = db;
    }

    public List<Project> findAllProject(HttpSession session) {
        String sql = "SELECT id, name AS title, start_date, end_date FROM PROJECT WHERE organization_id = ?";
        return db.query(sql, DataClassRowMapper.newInstance(Project.class), session.getAttribute("organization_id"));
    }

    public Project findProjectById(int projectId) {
        String sql = "SELECT id, name AS title, start_date, end_date FROM PROJECT WHERE id = ?";
        List<Project> projects = db.query(sql, DataClassRowMapper.newInstance(Project.class), projectId);
        return projects.isEmpty() ? null : projects.get(0);
    }

    public List<SubProject> findSubProjects(int projectId) {
        String sql = "SELECT id, project_id, name AS title FROM SUB_PROJECT WHERE project_id = ?";
        return db.query(sql, DataClassRowMapper.newInstance(SubProject.class), projectId);
    }

    public List<Task> findTasks(int projectId) {
        String sql = """
                SELECT t.id, t.sub_project_id, t.title, t.estimated_hours, t.assigned_user_id, t.required_skill_id
                FROM TASK t
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                WHERE sp.project_id = ?
                """;
        return db.query(sql, DataClassRowMapper.newInstance(Task.class), projectId);
    }

    public List<SubTask> findSubTasks(int projectId) {
        String sql = """
                SELECT st.id, st.task_id, st.title, st.estimated_hours, st.assigned_user_id, st.required_skill_id
                FROM SUB_TASK st
                JOIN TASK t ON st.task_id = t.id
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                WHERE sp.project_id = ?
                """;
        return db.query(sql, DataClassRowMapper.newInstance(SubTask.class), projectId);
    }

    public List<UserDTO> findUsersWithSkillsByOrg(int organizationId) {
        String sql = """
                SELECT u.id, u.organization_id, u.username, u.full_name, u.role, u.daily_capacity_hours,
                       s.id AS skill_id, s.name AS skill_name
                FROM `USER` u
                LEFT JOIN USER_SKILL us ON u.id = us.user_id
                LEFT JOIN SKILL s ON us.skill_id = s.id
                WHERE u.organization_id = ?
                """;
        Map<Integer, UserDTO> usersById = db.query(sql, this::extractUsersWithSkills, organizationId);
        return usersById == null ? List.of() : new ArrayList<>(usersById.values());
    }

    public UserDTO findUserWithSkillsById(int userId) {
        String sql = """
                SELECT u.id, u.organization_id, u.username, u.full_name, u.role, u.daily_capacity_hours,
                       s.id AS skill_id, s.name AS skill_name
                FROM `USER` u
                LEFT JOIN USER_SKILL us ON u.id = us.user_id
                LEFT JOIN SKILL s ON us.skill_id = s.id
                WHERE u.id = ?
                """;
        Map<Integer, UserDTO> usersById = db.query(sql, this::extractUsersWithSkills, userId);
        return usersById == null ? null : usersById.get(userId);
    }

    public Map<Integer, UserDTO> findAssignedUsersForProject(int projectId) {
        if (db == null) return Map.of();
        String sql = """
                SELECT u.id, u.organization_id, u.username, u.full_name, u.role, u.daily_capacity_hours,
                       s.id AS skill_id, s.name AS skill_name
                FROM `USER` u
                LEFT JOIN USER_SKILL us ON u.id = us.user_id
                LEFT JOIN SKILL s ON us.skill_id = s.id
                WHERE u.id IN (
                    SELECT t.assigned_user_id FROM TASK t
                    JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                    WHERE sp.project_id = ? AND t.assigned_user_id IS NOT NULL
                    UNION
                    SELECT st.assigned_user_id FROM SUB_TASK st
                    JOIN TASK t ON st.task_id = t.id
                    JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                    WHERE sp.project_id = ? AND st.assigned_user_id IS NOT NULL
                )
                """;
        Map<Integer, UserDTO> usersById = db.query(sql, this::extractUsersWithSkills, projectId, projectId);
        return usersById == null ? Map.of() : usersById;
    }

    public AssignmentRequirement findTaskRequirement(int taskId) {
        String sql = """
                SELECT p.organization_id, t.required_skill_id
                FROM TASK t
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                JOIN PROJECT p ON sp.project_id = p.id
                WHERE t.id = ?
                """;
        List<AssignmentRequirement> rows = db.query(sql, DataClassRowMapper.newInstance(AssignmentRequirement.class), taskId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public AssignmentRequirement findSubTaskRequirement(int subTaskId) {
        String sql = """
                SELECT p.organization_id, st.required_skill_id
                FROM SUB_TASK st
                JOIN TASK t ON st.task_id = t.id
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                JOIN PROJECT p ON sp.project_id = p.id
                WHERE st.id = ?
                """;
        List<AssignmentRequirement> rows = db.query(sql, DataClassRowMapper.newInstance(AssignmentRequirement.class), subTaskId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public int assignUserToTask(int taskId, Integer userId) {
        String sql = "UPDATE TASK SET assigned_user_id = ? WHERE id = ?";
        return db.update(sql, userId, taskId);
    }

    public int assignUserToSubTask(int subTaskId, Integer userId) {
        String sql = "UPDATE SUB_TASK SET assigned_user_id = ? WHERE id = ?";
        return db.update(sql, userId, subTaskId);
    }

    private Map<Integer, UserDTO> extractUsersWithSkills(ResultSet rs) throws SQLException {
        Map<Integer, UserDTO> usersById = new LinkedHashMap<>();
        while (rs.next()) {
            int userId = rs.getInt("id");
            UserDTO user = usersById.get(userId);
            if (user == null) {
                user = new UserDTO(
                        userId,
                        rs.getInt("organization_id"),
                        rs.getString("username"),
                        rs.getString("full_name"),
                        rs.getString("role"),
                        rs.getBigDecimal("daily_capacity_hours"),
                        new ArrayList<>()
                );
                usersById.put(userId, user);
            }
            Integer skillId = rs.getObject("skill_id", Integer.class);
            if (skillId != null) {
                user.skills().add(new Skill(skillId, rs.getString("skill_name")));
            }
        }
        return usersById;
    }
}

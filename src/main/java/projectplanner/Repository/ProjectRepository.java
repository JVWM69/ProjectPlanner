package projectplanner.Repository;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import projectplanner.Model.*;
import projectplanner.dto.UserDTO;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class ProjectRepository {
    // small helper record used when checking what org and skill a task or subtask requires
    public record AssignmentRequirement(int organizationId, Integer requiredSkillId) {}

    private final JdbcTemplate db;

    public ProjectRepository(JdbcTemplate db) {
        this.db = db;
    }

    public List<Project> findAllProject(HttpSession session) {
        // we grab all projects belonging to the logged in organization and map name to title so it fits our Project record
        String sql = "SELECT id, name AS title, start_date, end_date FROM PROJECT WHERE organization_id = ?";
        return db.query(sql, DataClassRowMapper.newInstance(Project.class), session.getAttribute("organization_id"));
    }

    public List<PlanItem> findUnassignedTasksByOrg(int organizationId) {
        String taskSql = """
                SELECT t.id, t.sub_project_id, t.title, t.estimated_hours, t.assigned_user_id, t.required_skill_id
                FROM TASK t
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                JOIN PROJECT p ON sp.project_id = p.id
                WHERE p.organization_id = ? AND t.assigned_user_id IS NULL
                """;
        List<Task> tasks = db.query(taskSql, DataClassRowMapper.newInstance(Task.class), organizationId);

        String subTaskSql = """
                SELECT st.id, st.task_id, st.title, st.estimated_hours, st.assigned_user_id, st.required_skill_id
                FROM SUB_TASK st
                JOIN TASK t ON st.task_id = t.id
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                JOIN PROJECT p ON sp.project_id = p.id
                WHERE p.organization_id = ? AND st.assigned_user_id IS NULL
                """;
        List<SubTask> subTasks = db.query(subTaskSql, DataClassRowMapper.newInstance(SubTask.class), organizationId);

        List<PlanItem> items = new ArrayList<>(tasks);
        items.addAll(subTasks);
        return items;
    }

    public List<PlanItem> findAllTasksByAssigned(Object userId) {
        if (userId == null) {
            List<Task> tasks = db.query(
                    "SELECT id, sub_project_id, title, estimated_hours, assigned_user_id, required_skill_id FROM TASK WHERE assigned_user_id IS NULL",
                    DataClassRowMapper.newInstance(Task.class)
            );
            List<SubTask> subTasks = db.query(
                    "SELECT id, task_id, title, estimated_hours, assigned_user_id, required_skill_id FROM SUB_TASK WHERE assigned_user_id IS NULL",
                    DataClassRowMapper.newInstance(SubTask.class)
            );
            List<PlanItem> items = new ArrayList<>(tasks);
            items.addAll(subTasks);
            return items;
        }


        String taskSql = """
            SELECT id, sub_project_id, title, estimated_hours, assigned_user_id, required_skill_id
            FROM TASK
            WHERE assigned_user_id = ?
            """;
        List<Task> tasks = db.query(taskSql, DataClassRowMapper.newInstance(Task.class), userId);

        String subTaskSql = """
            SELECT id, task_id, title, estimated_hours, assigned_user_id, required_skill_id
            FROM SUB_TASK
            WHERE assigned_user_id = ?
            """;
        List<SubTask> subTasks = db.query(subTaskSql, DataClassRowMapper.newInstance(SubTask.class), userId);

        List<PlanItem> items = new ArrayList<>(tasks);
        items.addAll(subTasks);
        return items;
    }

    public List<Task> findBottleneckTasks(HttpSession session) {
        String sql = """
            SELECT t.id, t.sub_project_id, t.title, t.estimated_hours, t.assigned_user_id, t.required_skill_id
            FROM TASK t
            JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
            JOIN PROJECT p ON sp.project_id = p.id
            WHERE p.organization_id = ?
              AND t.status <> 'COMPLETED'
              AND (t.actual_hours > t.estimated_hours OR t.end_date < CURRENT_DATE)
            """;
        return db.query(sql, DataClassRowMapper.newInstance(Task.class), session.getAttribute("organization_id"));
    }

    public Project findProjectById(int projectId) {
        String sql = "SELECT id, name AS title, start_date, end_date FROM PROJECT WHERE id = ?";
        List<Project> projects = db.query(sql, DataClassRowMapper.newInstance(Project.class), projectId);
        // if no project was found we return null otherwise we grab the first one
        return projects.isEmpty() ? null : projects.get(0);
    }

    public List<SubProject> findSubProjects(int projectId) {
        String sql = "SELECT id, project_id, name AS title FROM SUB_PROJECT WHERE project_id = ?";
        return db.query(sql, DataClassRowMapper.newInstance(SubProject.class), projectId);
    }

    public List<Task> findTasks(int projectId) {
        // we join sub_project so we can get every task for the whole project in 1 query instead of looping
        String sql = """
                SELECT t.id, t.sub_project_id, t.title, t.estimated_hours, t.assigned_user_id, t.required_skill_id
                FROM TASK t
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                WHERE sp.project_id = ?
                """;
        return db.query(sql, DataClassRowMapper.newInstance(Task.class), projectId);
    }

    public List<SubTask> findSubTasks(int projectId) {
        // same idea here we join through task and sub_project so 1 single query gets all subtasks in the project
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
        // we use left join on user_skill and skill so users with 0 skills still get returned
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
        // fetches a single user along with all their skills so we can check if they qualify for a task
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
        // we use union to find all user ids assigned on either tasks or subtasks for this project in 1 go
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
        // joins up to project so we know both what skill the task needs and what organization owns it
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
        // same check as above just starting from sub_task and joining up to project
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
        // updates the assigned user on task and also works if userId is null when unassigning
        String sql = "UPDATE TASK SET assigned_user_id = ? WHERE id = ?";
        return db.update(sql, userId, taskId);
    }

    public int assignUserToSubTask(int subTaskId, Integer userId) {
        String sql = "UPDATE SUB_TASK SET assigned_user_id = ? WHERE id = ?";
        return db.update(sql, userId, subTaskId);
    }

    private Map<Integer, UserDTO> extractUsersWithSkills(ResultSet rs) throws SQLException {
        // since a user with 3 skills shows up as 3 rows in the join we put them in a map by userId
        // that way we only create the UserDTO once and just keep adding skills to their skill list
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
            // if the user actually has a skill on this row we add it to their list
            Integer skillId = rs.getObject("skill_id", Integer.class);
            if (skillId != null) {
                user.skills().add(new Skill(skillId, rs.getString("skill_name")));
            }
        }
        return usersById;
    }
}

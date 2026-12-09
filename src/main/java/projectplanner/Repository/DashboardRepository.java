package projectplanner.Repository;

import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public class DashboardRepository {

    public record UserSummaryRow(int id, String username, String fullName, String role) {}

    public record ProjectRow(
            int id,
            String name,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            String status
    ) {}

    public record SubProjectRow(
            int id,
            int projectId,
            String name,
            String description,
            LocalDate startDate,
            LocalDate endDate,
            String status
    ) {}

    public record TaskRow(
            int id,
            int subProjectId,
            String subProjectName,
            Integer assignedUserId,
            String assignedUserName,
            String title,
            String description,
            BigDecimal estimatedHours,
            BigDecimal actualHours,
            LocalDate startDate,
            LocalDate endDate,
            String status
    ) {}

    private final JdbcTemplate db;

    public DashboardRepository(JdbcTemplate db) {
        this.db = db;
    }

    public UserSummaryRow findUserByIdAndOrg(int userId, int organizationId) {
        String sql = """
                SELECT id, username, full_name, role
                FROM `USER`
                WHERE id = ? AND organization_id = ?
                """;
        List<UserSummaryRow> rows = db.query(sql, DataClassRowMapper.newInstance(UserSummaryRow.class), userId, organizationId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<ProjectRow> findProjectsByOrg(int organizationId) {
        // active IN_PROGRESS projects come first so the dashboard defaults to the current project
        String sql = """
                SELECT id, name, description, start_date, end_date, status
                FROM PROJECT
                WHERE organization_id = ?
                ORDER BY CASE status
                             WHEN 'IN_PROGRESS' THEN 0
                             WHEN 'NOT_STARTED' THEN 1
                             ELSE 2
                         END,
                         start_date ASC,
                         id ASC
                """;
        return db.query(sql, DataClassRowMapper.newInstance(ProjectRow.class), organizationId);
    }

    public List<SubProjectRow> findSubProjectsByProject(int projectId) {
        String sql = """
                SELECT id, project_id, name, description, start_date, end_date, status
                FROM SUB_PROJECT
                WHERE project_id = ?
                ORDER BY start_date ASC, id ASC
                """;
        return db.query(sql, DataClassRowMapper.newInstance(SubProjectRow.class), projectId);
    }

    public List<TaskRow> findTasksByProject(int projectId) {
        // single joined query grabs every task in the project with its subproject and assignee
        String sql = """
                SELECT t.id,
                       t.sub_project_id,
                       sp.name AS sub_project_name,
                       t.assigned_user_id,
                       u.full_name AS assigned_user_name,
                       t.title,
                       t.description,
                       t.estimated_hours,
                       t.actual_hours,
                       t.start_date,
                       t.end_date,
                       t.status
                FROM TASK t
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                LEFT JOIN `USER` u ON t.assigned_user_id = u.id
                WHERE sp.project_id = ?
                ORDER BY t.end_date ASC, t.id ASC
                """;
        return db.query(sql, DataClassRowMapper.newInstance(TaskRow.class), projectId);
    }
}

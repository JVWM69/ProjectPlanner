package projectplanner.Repository;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import projectplanner.Model.Project;
import projectplanner.Model.SubProject;
import projectplanner.Model.SubTask;
import projectplanner.Model.Task;

import java.util.List;

@Repository
public class ProjectRepository {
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
                SELECT t.id, t.sub_project_id, t.title, t.estimated_hours
                FROM TASK t
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                WHERE sp.project_id = ?
                """;
        return db.query(sql, DataClassRowMapper.newInstance(Task.class), projectId);
    }

    public List<SubTask> findSubTasks(int projectId) {
        String sql = """
                SELECT st.id, st.task_id, st.title, st.estimated_hours
                FROM SUB_TASK st
                JOIN TASK t ON st.task_id = t.id
                JOIN SUB_PROJECT sp ON t.sub_project_id = sp.id
                WHERE sp.project_id = ?
                """;
        return db.query(sql, DataClassRowMapper.newInstance(SubTask.class), projectId);
    }
}

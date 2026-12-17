package projectplanner.Repository;

import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import projectplanner.Model.Skill;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public class CRUDRepository {
    private final JdbcTemplate db;

    public CRUDRepository(JdbcTemplate db) {
        this.db = db;
    }

    public List<Skill> findSkills(HttpSession session) {
        Object orgId = session.getAttribute("organization_id");
        if (orgId == null) return List.of();
        return db.query("SELECT id, name FROM SKILL WHERE organization_id = ?", DataClassRowMapper.newInstance(Skill.class), orgId);
    }

    public boolean newProject(String name, LocalDate startDate, LocalDate endDate, String description, int projectLeaderId, HttpSession session){
        Object orgId = session.getAttribute("organization_id");
        if (orgId == null) return false;
        String insert = "INSERT INTO PROJECT (organization_id,project_leader_id,name,description,start_date,end_date) VALUES (?,?,?,?,?,?)";
        db.update(insert,orgId,projectLeaderId,name,description,startDate,endDate);
        return true;
    }

    public boolean newSubProject(Integer parentId, String name, LocalDate startDate, LocalDate endDate, String description){
        if (parentId == null) return false;
        String insert = "INSERT INTO SUB_PROJECT (project_id,name,description,start_date,end_date) VALUES (?,?,?,?,?)";
        db.update(insert,parentId,name,description,startDate,endDate);
        return true;
    }

    public boolean newTask(Integer parentId, String title, LocalDate startDate, LocalDate endDate, String description, BigDecimal estimatedHours, Integer requiredSkillId){
        if (parentId == null || estimatedHours == null) return false;
        String insert = "INSERT INTO TASK (sub_project_id,required_skill_id,title,description,estimated_hours,start_date,end_date) VALUES (?,?,?,?,?,?,?)";
        db.update(insert,parentId,requiredSkillId,title,description,estimatedHours,startDate,endDate);
        return true;
    }

    public boolean newSubTask(Integer parentId, String title, LocalDate startDate, LocalDate endDate, BigDecimal estimatedHours, Integer requiredSkillId){
        if (parentId == null || estimatedHours == null) return false;
        String insert = "INSERT INTO SUB_TASK (task_id,required_skill_id,title,estimated_hours,start_date,end_date) VALUES (?,?,?,?,?,?)";
        db.update(insert,parentId,requiredSkillId,title,estimatedHours,startDate,endDate);
        return true;
    }

    public boolean deleteProject(int id, HttpSession session) {
        Object orgId = session.getAttribute("organization_id");
        if (orgId == null) return false;
        return db.update("DELETE FROM PROJECT WHERE id = ? AND organization_id = ?", id, orgId) > 0;
    }

    public boolean deleteSubProject(int id) {
        return db.update("DELETE FROM SUB_PROJECT WHERE id = ?", id) > 0;
    }

    public boolean deleteTask(int id) {
        return db.update("DELETE FROM TASK WHERE id = ?", id) > 0;
    }

    public boolean deleteSubTask(int id) {
        return db.update("DELETE FROM SUB_TASK WHERE id = ?", id) > 0;
    }
}

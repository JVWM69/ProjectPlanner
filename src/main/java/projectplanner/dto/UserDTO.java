package projectplanner.dto;

import projectplanner.Model.Skill;

import java.math.BigDecimal;
import java.util.List;

public record UserDTO(
        int id,
        int organizationId,
        String username,
        String fullName,
        String role,
        BigDecimal dailyCapacityHours,
        List<Skill> skills
) {
    public boolean hasSkill(Integer requiredSkillId) {

        if (requiredSkillId == null) {
            return true;
        }
        // we use stream to parallel check all the skills at once, we use anyMatch to return true the moment one is found
        return skills != null && skills.stream().anyMatch(skill -> skill.id() == requiredSkillId);
    }
}

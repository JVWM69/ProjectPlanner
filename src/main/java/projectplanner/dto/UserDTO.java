package projectplanner.dto;

import projectplanner.Model.Skill;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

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

    public String formattedSkills() {
        if (skills == null || skills.isEmpty()) {
            return "No skills listed";
        }
        return skills.stream()
                .map(Skill::name)
                .collect(Collectors.joining(", "));
    }


}

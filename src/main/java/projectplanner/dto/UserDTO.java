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
        // We iterate through the users skills sequentially and return true immediately if a match is found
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

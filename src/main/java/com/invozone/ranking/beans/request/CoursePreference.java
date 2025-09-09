package com.invozone.ranking.beans.request;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


import java.util.List;

@Data
public class CoursePreference {
    @NotNull @NotEmpty
    private int courseid;
    private int amountOfExperience;
    private List<ExperiencePreference> experiencepreferences;

    public CoursePreference(@Min(1) int courseid, int amountOfExperience, List<ExperiencePreference> experiencepreferences) {
        this.courseid = courseid;
        this.amountOfExperience =  amountOfExperience;
        this.experiencepreferences = experiencepreferences;
    }
}

package com.invozone.ranking.beans.request;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


import java.util.List;

@Data

public class Users {
    @NotNull @NotEmpty
    private int userid;
    private List<CoursePreference> coursepreferences;
    private List<ScheduledExperience> scheduledexperiences;

}

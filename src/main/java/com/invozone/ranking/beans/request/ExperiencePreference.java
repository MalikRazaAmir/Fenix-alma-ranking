package com.invozone.ranking.beans.request;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


import java.util.List;


@Data

public class ExperiencePreference {
    @NotNull @NotEmpty
    private int experienceid;
    private int rank;
    private List<AudiencePreference> audiencepreferences;
}

package com.invozone.ranking.beans.request;

import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class Courses {
    @Min(1)
    private int courseid;
    private int amountofexperiences;
}


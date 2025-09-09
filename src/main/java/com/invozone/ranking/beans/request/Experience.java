package com.invozone.ranking.beans.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


import java.util.List;

@Data

public class Experience {

    @NotNull @NotEmpty
    private int experienceid;
    @NotNull @NotEmpty
    private int courseid;
    private List<Site> sites;

}

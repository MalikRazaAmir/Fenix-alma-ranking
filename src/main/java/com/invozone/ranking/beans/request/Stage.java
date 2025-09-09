package com.invozone.ranking.beans.request;


import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;


@Data
public class Stage {

    private int id;
    private String audienceranktype;
    @NotNull
    private String courseids;

    private String audiencerankperexperience; //  types of payloads
    @NotNull @NotEmpty
    private String respectcapacities;
    private int preferredexperiencesonly;
    private List<Requirement> requirements;
    private List<Users> users;
    private List<Experience> experiences;


}
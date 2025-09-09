package com.invozone.ranking.beans.request;


import lombok.Data;

@Data
public class ScheduledExperience {
    private String experienceaudienceid;
    private int experienceid;
    private long startdate;
    private long enddate;
}

package com.invozone.ranking.beans.response;
import lombok.Data;

import java.util.List;

@Data
public class CourseAllocated {

    private int courseid;
    private List<ExperienceAllocated> experiencesallocated;

    public CourseAllocated(int courseid, List<ExperienceAllocated> experiencesallocated) {
        this.courseid = courseid;
        this.experiencesallocated= experiencesallocated;
    }
}

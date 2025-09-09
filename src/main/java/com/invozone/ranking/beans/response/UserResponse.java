package com.invozone.ranking.beans.response;
import lombok.Data;

import java.util.List;

@Data
public class UserResponse {
    private int userid;
    private List<CourseAllocated> courseallocated;

    public UserResponse(int userid, List<CourseAllocated> courseallocated) {
        this.userid = userid;
        this.courseallocated = courseallocated;
    }
}

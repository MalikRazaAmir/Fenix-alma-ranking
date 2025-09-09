package com.invozone.ranking.beans.response;
import com.invozone.ranking.beans.request.Users;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Data
public class Stage {
    private long id;
    private String audienceranktype;
    private String courseids;
    private String respectcapacities;
    private List<UserResponse> users;
}

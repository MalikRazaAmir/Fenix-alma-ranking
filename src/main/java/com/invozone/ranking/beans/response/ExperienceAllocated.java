package com.invozone.ranking.beans.response;


import lombok.Data;

@Data
public class ExperienceAllocated {
    private Integer experienceid;
    private Integer blockid;
    private Integer siteid;
    private Integer rankid;
    private Integer instructorid;
    private Integer audiencePrefRankId;// Nullable field



    public ExperienceAllocated(Integer experienceid, Integer blockid, Integer siteid, Integer rankid, Integer instructorid,Integer audiencePrefRankId) {
        this.experienceid = experienceid;
        this.blockid = blockid;
        this.siteid = siteid;
        this.rankid = rankid;
        this.instructorid = instructorid;
        this.audiencePrefRankId =audiencePrefRankId;
    }

    public ExperienceAllocated() {

    }
}

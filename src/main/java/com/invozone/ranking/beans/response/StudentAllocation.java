package com.invozone.ranking.beans.response;

import lombok.*;




@Data
public class StudentAllocation {
    private int userid;
    private int courseid;
    private int experienceid;
    private Integer blockid;
    private Integer siteid;
    private Integer rankid;
    private Integer instructorid;
    private Integer audiencePrefRankId;

    public StudentAllocation(int userid, int courseid, int experienceid, Integer blockid, Integer siteid, Integer rankid,Integer audiencePrefRankId) {
        this.userid = userid;
        this.courseid = courseid;
        this.experienceid = experienceid;
        this.blockid = blockid;
        this.siteid = siteid;
        this.rankid = rankid;
        this.audiencePrefRankId=audiencePrefRankId;
    }

    public StudentAllocation(int userid, int courseid, int experienceid, Integer blockid, Integer siteid, Integer rankid, Integer instructorid,Integer audiencePrefRankId) {
        this.userid = userid;
        this.courseid = courseid;
        this.experienceid = experienceid;
        this.blockid = blockid;
        this.siteid = siteid;
        this.rankid = rankid;
        this.instructorid = instructorid;
        this.audiencePrefRankId=audiencePrefRankId;
    }

    @Override
    public String toString() {
        return "StudentAllocation{" +
                "userid=" + userid +
                ", courseId=" + courseid +
                ", experienceId=" + experienceid +
                ", blockId=" + blockid +
                ", siteId=" + siteid +
                ", instructorId=" + instructorid +
                ", audiencePrefRankId=" + audiencePrefRankId +
                '}';
    }
}

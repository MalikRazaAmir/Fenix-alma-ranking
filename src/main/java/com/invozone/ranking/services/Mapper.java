package com.invozone.ranking.services;
//
//import com.fasterxml.jackson.core.JsonProcessingException;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.invozone.ranking.beans.response.Stage;
//import com.invozone.ranking.beans.response.WebhookResponse;
//import org.springframework.stereotype.Service;
//
//@Service
//public class Mapper {
//
//
//    public WebhookResponse mapToWebhookResponse(Schedule schedule) {
//        WebhookResponse response = new WebhookResponse();
//        Stage stage = new Stage();
//        try {
//            stage.setId(schedule.getStageId());
//
//            //stage.setCourseids(schedule.setCourses());
//
//            stage.setUsers(schedule.getUsers());
//            response.setStage(stage);
//            return response;
//        } catch (Exception e) {
//            e.printStackTrace();
//            throw new RuntimeException("Failed to map JSON to OptimizedSchedule", e);
//        }
//    }
//
//

import com.invozone.ranking.beans.request.WebhookPayload;
import com.invozone.ranking.beans.response.*;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class  Mapper{
    public WebhookResponse studentAllocationConverter(List<StudentAllocation> allocation, WebhookPayload payload) {
        WebhookResponse response = new WebhookResponse();
        List<UserResponse> result = new ArrayList<>();
        Map<Integer, Map<Integer, List<ExperienceAllocated>>> allocatonDetails = allocation.stream()
                .collect(Collectors.groupingBy(
                        StudentAllocation::getUserid,
                        Collectors.groupingBy(
                                StudentAllocation::getCourseid,
                                Collectors.mapping(sa -> new ExperienceAllocated(
                                        sa.getExperienceid(),
                                        sa.getBlockid(),
                                        sa.getSiteid(),
                                        sa.getRankid(),
                                        sa.getInstructorid(),
                                        sa.getAudiencePrefRankId()
                                ), Collectors.toList())
                        )
                ));
        for(Map.Entry<Integer, Map<Integer, List<ExperienceAllocated>>> userMap : allocatonDetails.entrySet()){
            List<CourseAllocated> courseAllocated = new ArrayList<>();
            int userId = userMap.getKey();
            for(Map.Entry<Integer, List<ExperienceAllocated>> courseMap : userMap.getValue().entrySet()){
                List<ExperienceAllocated> expDetails = new ArrayList<>();
                int courseId = courseMap.getKey();
                List<ExperienceAllocated> details = courseMap.getValue();
                 for(ExperienceAllocated exp : details){

                     if(exp.getExperienceid()!=-1 && exp.getBlockid()!=-1 && exp.getSiteid()!=-1){
                         expDetails.add(new ExperienceAllocated(exp.getExperienceid(),exp.getBlockid(),exp.getSiteid(),exp.getRankid(),exp.getInstructorid(),exp.getAudiencePrefRankId()));
                     }else{
                         expDetails.add(new ExperienceAllocated());
                     }

                 }
                courseAllocated.add(new CourseAllocated(courseId,expDetails));
            }
            result.add(new UserResponse(userId,courseAllocated));
        }

         setMiscData(result,payload,response);
        return response;
    }


    private void setMiscData(List<UserResponse>  users, WebhookPayload payload, WebhookResponse response) {

        Stage stage = new Stage();
        com.invozone.ranking.beans.request.Stage requestStage = payload.getStage();

        stage.setId(requestStage.getId());
        stage.setCourseids(requestStage.getCourseids());
        stage.setAudienceranktype(requestStage.getAudienceranktype());
        stage.setRespectcapacities(requestStage.getRespectcapacities());
        stage.setUsers(users);
        response.setStage(stage);
        response.setWebhookurl(payload.getWebhookurl());
        response.setWstoken(payload.getWstoken());

    }


}
package com.invozone.ranking.services;

import com.invozone.ranking.beans.request.*;
import com.invozone.ranking.beans.response.StudentAllocation;
import com.invozone.ranking.beans.response.UserResponse;
import com.invozone.ranking.beans.response.WebhookResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class RankingService {

    @Autowired
    Mapper mapper;

    private final RestTemplate restTemplate;
    private final FenixAlmaRankingAlgoApplication fenixAlmaRankingAlgoApplication;

    private final FenixAlmaRankingAlgoApplicationOp fenixAlmaRankingAlgoApplicationOp;

    // Constructor-based dependency injection
    public RankingService(RestTemplate restTemplate, FenixAlmaRankingAlgoApplication fenixAlmaRankingAlgoApplication, FenixAlmaRankingAlgoApplication fenixAlmaRankingAlgoApplication1, FenixAlmaRankingAlgoApplicationOp fenixAlmaRankingAlgoApplicationOp) {
        this.restTemplate = restTemplate;
        this.fenixAlmaRankingAlgoApplication = fenixAlmaRankingAlgoApplication;
        this.fenixAlmaRankingAlgoApplicationOp=fenixAlmaRankingAlgoApplicationOp;
    }


    public  WebhookResponse callToAlgoV1(WebhookPayload payload) {

        // validation should be done here. then call algorithm to process
        System.out.println("calling scheduling algorithm...");

        // Call the processPayload method
        List<StudentAllocation> result = fenixAlmaRankingAlgoApplication.processPayload(payload);

        WebhookResponse userResponse = mapper.studentAllocationConverter(result,payload);
        sendFinalResponseToWebUrl(userResponse.getWebhookurl(),userResponse);
        return userResponse;

    }

    public  WebhookResponse callToAlgoV2(WebhookPayload payload) {

        // validation should be done here. then call algorithm to process
        System.out.println("calling scheduling algorithm...");

        // Call the processPayload method
        List<StudentAllocation> result = fenixAlmaRankingAlgoApplicationOp.processPayload(payload);

        WebhookResponse userResponse = mapper.studentAllocationConverter(result,payload);
        sendFinalResponseToWebUrl(userResponse.getWebhookurl(),userResponse);
        return userResponse;

    }
    private void sendFinalResponseToWebUrl(String webhookurl, WebhookResponse sessionFinalResponse) {
        System.out.println(sessionFinalResponse);
        try {
            restTemplate.postForEntity(webhookurl, sessionFinalResponse, WebhookResponse.class);
        }catch(Exception ex){
            System.out.println(ex);
        }
    }
}

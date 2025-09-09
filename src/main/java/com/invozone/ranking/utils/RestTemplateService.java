package com.invozone.ranking.utils;

import com.invozone.ranking.beans.response.WebhookResponse;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;

public class RestTemplateService {

    public void sendPayload(WebhookResponse responsePayload) {
        // Create the RestTemplate instance
        RestTemplate restTemplate = new RestTemplate();

        // Define the target URL
        String targetUrl = responsePayload.getWebhookurl();


        // Prepare headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        // Create the request entity with headers and body
        HttpEntity<WebhookResponse> requestEntity = new HttpEntity<>(responsePayload, headers);

        // Make the POST request and get the response
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    targetUrl,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            // Handle the response
            System.out.println("Response Status Code: " + response.getStatusCodeValue());
            System.out.println("Response Body: " + response.getBody());
        } catch (Exception e) {
            System.err.println("An error occurred: " + e.getMessage());
        }
    }
}

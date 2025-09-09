package com.invozone.ranking.controller;

import com.invozone.ranking.beans.request.WebhookPayload;
import com.invozone.ranking.beans.response.WebhookResponse;
import com.invozone.ranking.services.RankingService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
public class RankingController {

    private static final Logger logger = LoggerFactory.getLogger(RankingController.class);
    private final RankingService rankingService;


    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;

    }

    @CrossOrigin(origins = "*")
    @PostMapping("/api/v1/rankingAlgorithm")
    public ResponseEntity<?> createScheduleV1(@Valid @RequestBody WebhookPayload payload) {
        try {
            WebhookResponse WebhookResponse = rankingService.callToAlgoV1(payload);
            return ResponseEntity.ok(WebhookResponse);
        } catch (IllegalArgumentException e) {
            logger.error("Invalid input: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Invalid input: " + e.getMessage());

        } catch (Exception e) {
            logger.error("Unexpected error: {}", e.getMessage());
            return ResponseEntity.status(500).body("Internal server error: " + e.getMessage());
        }
    }

    @PostMapping("/api/v2/rankingAlgorithm")
    public ResponseEntity<?> createScheduleV2(@Valid @RequestBody WebhookPayload payload) {
        try {
            WebhookResponse WebhookResponse = rankingService.callToAlgoV2(payload);
            return ResponseEntity.ok(WebhookResponse);
        } catch (IllegalArgumentException e) {
            logger.error("Invalid input: {}", e.getMessage());
            return ResponseEntity.badRequest().body("Invalid input: " + e.getMessage());

        } catch (Exception e) {
            logger.error("Unexpected error: {}", e.getMessage());
            return ResponseEntity.status(500).body("Internal server error: " + e.getMessage());
        }
    }


    @GetMapping("/")
    public String hello() {
        return "Experince Ranking Algorithm working.....";
    }


}


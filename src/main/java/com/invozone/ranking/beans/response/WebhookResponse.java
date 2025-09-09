package com.invozone.ranking.beans.response;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter

public class WebhookResponse {

    private String webhookurl;
    private String wstoken;
    private Stage stage;
}

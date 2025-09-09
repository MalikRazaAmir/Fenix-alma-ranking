package com.invozone.ranking.beans.request;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;



@Data
public class WebhookPayload {
    @NotNull @NotEmpty
    private String webhookurl;
    @NotNull @NotEmpty
    private String wstoken;
    @NotNull
    private Stage stage;
}

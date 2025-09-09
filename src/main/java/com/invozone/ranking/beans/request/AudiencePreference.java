package com.invozone.ranking.beans.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


@Data
public class AudiencePreference {
    private Integer blockid;
    private Integer siteid;
    @NotNull @NotEmpty
    @Min(1)
    private int rank;
    public Integer instructorid; // Optional field, use Integer instead of int

}

package com.invozone.ranking.beans.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;



@Data
public class HeaderData {
    @NotNull @NotEmpty
    private String multi;
    private String type;


}

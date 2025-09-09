package com.invozone.ranking.beans.request;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


import java.util.List;

@Data

public class Site {
    @NotNull @NotEmpty
    private int siteid;
    private List<Block> blocks;

}

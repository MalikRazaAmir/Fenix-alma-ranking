package com.invozone.ranking.beans.request;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;



@Data

public class Block {
    @NotNull @NotEmpty
    private int blockid;
    private int capacityid;   //for returning response
    private long startdate;
    private long enddate;
    @NotNull @NotEmpty
    private int capacity;
    private int instructorid;
}


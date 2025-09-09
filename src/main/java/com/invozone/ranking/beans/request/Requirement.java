package com.invozone.ranking.beans.request;
import lombok.Data;


import java.util.List;


@Data
public class Requirement {

    private HeaderData headerdata;
    private List<Courses> courses;

}

package com.invozone.ranking.utils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class ConvertUnixToDate {
    public static LocalDate convertTimeStampToDate(long unixTimestamp){
        return Instant.ofEpochSecond(unixTimestamp).atZone(ZoneId.systemDefault()).toLocalDate();
//        return Instant.ofEpochSecond(unixTimestamp).atZone(ZoneId.of("America/Chicago")).toLocalDate();
    }
    public static LocalDateTime convertTimeStampToDateTime(long unixTimestamp){
        return Instant.ofEpochSecond(unixTimestamp).atZone(ZoneId.systemDefault()).toLocalDateTime();
//        return Instant.ofEpochSecond(unixTimestamp).atZone(ZoneId.of("America/Chicago")).toLocalDateTime();
    }
}


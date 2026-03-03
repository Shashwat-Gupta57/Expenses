package org.flexstudios.expenses;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale; // Added for Locale
import java.util.TimeZone; // Added for TimeZone

public class TimeStampManager {

    /**
     * Gets the current system time in milliseconds (UTC).
     * @return long timestamp
     */
    public long getLocalTime(){
        return System.currentTimeMillis();
    }

    /**
     * Converts a UTC millisecond timestamp into a readable String.
     * Hardcoded to IST (Indian Standard Time).
     *
     * @param utcMillis The raw long value
     * @return Formatted string (e.g., "03 Mar 2024, 10:30 PM")
     */
    public static String formatTimestamp(long utcMillis) {
        // Use standard java.util.Date
        Date date = new Date(utcMillis);

        // Define format using java.util.Locale.ENGLISH to keep it consistent
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH);

        // Set the display timezone to IST using standard java.util.TimeZone
        sdf.setTimeZone(TimeZone.getTimeZone("GMT+5:30"));

        return sdf.format(date);
    }
}
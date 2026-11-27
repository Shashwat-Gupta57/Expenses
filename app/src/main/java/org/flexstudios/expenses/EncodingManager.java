package org.flexstudios.expenses;

import java.util.ArrayList;
import java.util.Map;

public class EncodingManager {
    public static final String FIELD_SEP = "\uE335";
    public static final String PART_SEP = "\uE334";
    public static final String COMMENT_SEP = "\uE333";
    public static final String COMMENT_FIELD_SEP = "\uE332";

    public static String serializeExpense(Expense e) {
        StringBuilder sb = new StringBuilder();
        sb.append(e.name).append(FIELD_SEP);
        sb.append(e.payer).append(FIELD_SEP);
        sb.append(e.amount).append(FIELD_SEP);
        sb.append(e.expenseStamp).append(FIELD_SEP);

        StringBuilder partBuilder = new StringBuilder();
        boolean firstPart = true;
        for (Map.Entry<String, Double> entry : e.getParticipants().entrySet()) {
            if (!firstPart) partBuilder.append(PART_SEP);
            partBuilder.append(entry.getKey()).append("+").append(entry.getValue());
            firstPart = false;
        }
        sb.append(partBuilder.toString()).append(FIELD_SEP);

        StringBuilder commBuilder = new StringBuilder();
        boolean firstComm = true;
        for (Expense.Comment c : e.getComments()) {
            if (!firstComm) commBuilder.append(COMMENT_SEP);
            commBuilder.append(c.sender).append(COMMENT_FIELD_SEP)
                       .append(c.text).append(COMMENT_FIELD_SEP)
                       .append(c.timestamp);
            firstComm = false;
        }
        sb.append(commBuilder.toString()).append(FIELD_SEP);
        
        sb.append(e.paidOn).append(FIELD_SEP);
        // Appended last so older app versions (which read only fields 0-6) keep working.
        sb.append(e.description != null ? e.description : "");

        return sb.toString();
    }

    public static Expense deserializeExpense(String s) {
        if (s == null || s.isEmpty()) return null;
        String[] fields = s.split(FIELD_SEP, -1);
        if (fields.length < 4) return null;

        String name = fields[0];
        String payer = fields[1];
        double amount;
        long stamp;
        try {
            amount = Double.parseDouble(fields[2]);
            stamp = Long.parseLong(fields[3]);
        } catch (NumberFormatException ex) { return null; }

        Expense e = new Expense(stamp, name, "", payer, amount);
        
        if (fields.length > 4 && !fields[4].isEmpty()) {
            String[] parts = fields[4].split(PART_SEP);
            for (String part : parts) {
                String[] kv = part.split("\\+");
                if (kv.length == 2) {
                    try {
                        e.addParticipant(kv[0], Double.parseDouble(kv[1]));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }

        if (fields.length > 5 && !fields[5].isEmpty()) {
            String[] comms = fields[5].split(COMMENT_SEP);
            for (String comm : comms) {
                String[] cFields = comm.split(COMMENT_FIELD_SEP);
                if (cFields.length == 3) {
                    try {
                        e.getComments().add(new Expense.Comment(
                            cFields[0],
                            cFields[1],
                            Long.parseLong(cFields[2])
                        ));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        
        if (fields.length > 6 && !fields[6].isEmpty()) {
            try {
                e.paidOn = Long.parseLong(fields[6]);
            } catch (NumberFormatException ignored) {}
        }

        if (fields.length > 7) e.description = fields[7];

        return e;
    }

    // New Trip Metadata logic
    public static String serializeTripMetadata(Trip trip) {
        // Format: Name|Description|Creator|Timestamp|Icon
        return clean(trip.Name) + "|" + clean(trip.Description) + "|" + trip.Creator + "|" + System.currentTimeMillis() + "|" + (trip.icon != null ? trip.icon : "Default");
    }

    // "|" is the metadata separator; one inside a name or description would shift every later field.
    private static String clean(String s) {
        return s == null ? "" : s.replace("|", "/");
    }

    public static void parseTripMetadata(Trip trip, String metadata) {
        if (metadata == null || metadata.isEmpty()) return;
        String[] parts = metadata.split("\\|");
        if (parts.length > 0) trip.Name = parts[0];
        if (parts.length > 1) trip.Description = parts[1];
        if (parts.length > 2) trip.Creator = parts[2];
        // parts[3] is timestamp, ignore
        if (parts.length > 4) trip.icon = parts[4];
        else trip.icon = "Default";
    }
}
package org.flexstudios.expenses;

import java.util.Map;

public class EncodingManager {
    public static final String FIELD_SEP = "\uE335";
    public static final String PART_SEP = "\uE334";

    public static String serializeExpense(Expense e) {
        StringBuilder sb = new StringBuilder();
        // Format: description\uE335payer\uE335amount\uE335timestamp\uE335participant1+amt\uE334participant2+amt
        sb.append(e.name).append(FIELD_SEP);
        sb.append(e.payer).append(FIELD_SEP);
        sb.append(e.amount).append(FIELD_SEP);
        sb.append(e.expenseStamp).append(FIELD_SEP);

        boolean first = true;
        for (Map.Entry<String, Double> entry : e.participants.entrySet()) {
            if (!first) sb.append(PART_SEP);
            sb.append(entry.getKey()).append("+").append(entry.getValue());
            first = false;
        }
        return sb.toString();
    }

    public static Expense deserializeExpense(String s) {
        if (s == null || s.isEmpty()) return null;
        String[] fields = s.split(FIELD_SEP);
        if (fields.length < 4) return null;

        String name = fields[0];
        String payer = fields[1];
        double amount = Double.parseDouble(fields[2]);
        long stamp = Long.parseLong(fields[3]);

        Expense e = new Expense(stamp, name, "", payer, amount);
        if (fields.length > 4) {
            String participantsData = fields[4];
            String[] parts = participantsData.split(PART_SEP);
            for (String part : parts) {
                String[] kv = part.split("\\+");
                if (kv.length == 2) {
                    try {
                        e.addParticipant(kv[0], Double.parseDouble(kv[1]));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return e;
    }
}
package org.flexstudios.expenses;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Expense implements Serializable {
    private static final long serialVersionUID = 1L;
    public long expenseStamp; //timestamp cum expenseID     ***Unique across the trip
    public long paidOn;       // The date the expense actually occurred
    public String description;
    public String name;
    public String payer;
    public HashMap<String,Double> participants;
    public double amount;
    public List<Comment> comments = new ArrayList<>();

    public static class Comment implements Serializable {
        public String sender;
        public String text;
        public long timestamp;

        public Comment(String sender, String text, long timestamp) {
            this.sender = sender;
            this.text = text;
            this.timestamp = timestamp;
        }
    }

    public Expense(long ExpenseStamp, String Name, String Description, String Payer, double totalAmt){
        name = Name;
        description = Description;
        expenseStamp = ExpenseStamp;
        paidOn = ExpenseStamp; // Default to added on timestamp
        payer = Payer;
        amount = totalAmt;
        this.participants = new HashMap<>();
        this.comments = new ArrayList<>();
    }

    public List<Comment> getComments() {
        if (comments == null) comments = new ArrayList<>();
        return comments;
    }

    public HashMap<String, Double> getParticipants() {
        if (participants == null) participants = new HashMap<>();
        return participants;
    }

    public void addParticipant(String id, double amt){
        getParticipants().put(id, amt);
    }

    public void removeParticipant(String id){
        getParticipants().remove(id);
    }
}
package org.flexstudios.expenses;

import java.io.Serializable;
import java.util.HashMap;

public class Expense implements Serializable {
    private static final long serialVersionUID = 1L;
    public long expenseStamp; //timestamp cum expenseID     ***Unique across the trip
    public String description;
    public String name;
    public String payer;
    public HashMap<String,Double> participants;
    public double amount;

    public Expense(long ExpenseStamp, String Name, String Description, String Payer, double totalAmt){
        name = Name;
        description = Description;
        expenseStamp = ExpenseStamp;
        payer = Payer;
        amount = totalAmt;
        this.participants = new HashMap<>();
    }
    public void addParticipant(String id, double amt){
        participants.put(id, amt);
    }

    public void removeParticipant(String id){
        participants.remove(id);
    }
}
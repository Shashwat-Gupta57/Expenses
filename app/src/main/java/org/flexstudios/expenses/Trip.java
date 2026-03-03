package org.flexstudios.expenses;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Trip implements Serializable {
    private static final long serialVersionUID = 1L;
    public String Name;
    public String Description;
    public String Creator;
    public String startDate;
    public String endDate;
    public List<String> participants;
    public List<Expense> expenses;

    public Trip(String name, String description, String creator) {
        this.Name = name;
        this.Description = description;
        this.Creator = creator;
        this.participants = new ArrayList<>();
        this.expenses = new ArrayList<>();
        // Add creator as the first participant
        this.participants.add(creator);
    }
}
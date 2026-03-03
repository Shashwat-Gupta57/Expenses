package org.flexstudios.expenses;

import android.content.Context;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class Heart {
    public static String userID;
    public static List<Trip> trips = new ArrayList<>();
    public static Trip currentTrip;
    private static final String FILE_NAME = "trips.dat";

    public static void saveTrips(Context context) {
        try (FileOutputStream fos = context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE);
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(trips);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public static void loadTrips(Context context) {
        File file = new File(context.getFilesDir(), FILE_NAME);
        if (file.exists()) {
            try (FileInputStream fis = context.openFileInput(FILE_NAME);
                 ObjectInputStream ois = new ObjectInputStream(fis)) {
                trips = (List<Trip>) ois.readObject();
            } catch (IOException | ClassNotFoundException e) {
                e.printStackTrace();
                trips = new ArrayList<>();
            }
        }
    }
}
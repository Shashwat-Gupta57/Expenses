package org.flexstudios.expenses;

import java.util.LinkedHashMap;
import java.util.Map;

public class IconManager {

    private static final Map<String, Integer> iconMap = new LinkedHashMap<>();

    static {
        iconMap.put("None", R.drawable.ic_trip_none);
        iconMap.put("Plane", R.drawable.ic_trip_plane);
        iconMap.put("Food", R.drawable.ic_trip_food);
        iconMap.put("Work", R.drawable.ic_trip_work);
        iconMap.put("Hike", R.drawable.ic_trip_hike);
        iconMap.put("Shopping", R.drawable.ic_trip_shopping);
        iconMap.put("Car", R.drawable.ic_trip_car);
        iconMap.put("Train", R.drawable.ic_trip_train);
        iconMap.put("Beach", R.drawable.ic_trip_beach);
        iconMap.put("Hotel", R.drawable.ic_trip_hotel);
        iconMap.put("Bus", R.drawable.ic_trip_bus);
        iconMap.put("Cafe", R.drawable.ic_trip_cafe);
        iconMap.put("Home", R.drawable.ic_trip_home);
    }

    public static int getIconResId(String iconName) {
        Integer resId = iconMap.get(iconName);
        return (resId != null) ? resId : R.drawable.ic_trip_none; // Return default if not found
    }

    public static Map<String, Integer> getAllIcons() {
        return iconMap;
    }
}
package com.example.bookingmovietickets;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

public class MapUtils {

    /** Hàm tĩnh dùng chung toàn cục cho mọi tính năng chỉ đường / bắt đầu đi trong ứng dụng */
    public static void launchGoogleMapsNavigation(Context context, double lat, double lng) {
        if (context == null || lat == 0 || lng == 0) {
            Toast.makeText(context, "Không có tọa độ rạp để dẫn đường", Toast.LENGTH_SHORT).show();
            return;
        }

        Uri navUri = Uri.parse("google.navigation:q=" + lat + "," + lng + "&mode=d");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, navUri);
        mapIntent.setPackage("com.google.android.apps.maps");

        if (mapIntent.resolveActivity(context.getPackageManager()) != null) {
            context.startActivity(mapIntent);
        } else {
            Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + lat + "," + lng);
            Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
            context.startActivity(webIntent);
        }
    }
}

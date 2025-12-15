package com.example.gpsmaps;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import org.osmdroid.config.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.content.ContentValues;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.OutputStream;


import android.graphics.Color;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.VolumeShaper;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Overlay;


public class MainActivity extends AppCompatActivity implements LocationListener{

    private static String TAG ="2022";
    private static final int MY_PERMISSION_ACCES_FINE_LOCATION =1;
    private static final int MY_PERMISSION_ACCES_COARSE_LOCATION =2;
    private TextView bestprovider;
    private TextView longitude;
    private TextView latitude;
    private TextView archivaldata;
    private LocationManager locationManager;
    private Criteria criteria;
    private Location location;
    private String bp;
    private int amount;
    private MapView osm;
    private MapController mapController;
    SwipeRefreshLayout swipeRefreshLayout;
    private TextView text_network;
    private TextView text_gps;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        swipeRefreshLayout = findViewById(R.id.refreshLayout);
        text_network = findViewById(R.id.text_network);
        swipeRefreshLayout.setOnRefreshListener(() -> {
            swipeRefreshLayout.setRefreshing(false);
            boolean connection = isNetworkAvailable();
            if(connection){
                text_network.setText("internet connect");
                text_network.setTextColor(Color.GREEN);
            }
            else{
                text_network.setText("no internet");
                text_network.setTextColor(Color.RED);
            }
        });
        text_gps = findViewById(R.id.text_gps);
        swipeRefreshLayout.setColorSchemeColors(Color.YELLOW);
        bestprovider = findViewById(R.id.bestprovider);
        longitude=findViewById(R.id.longitude);
        latitude = findViewById(R.id.latitude);
        archivaldata = findViewById(R.id.archival_data);

        criteria = new Criteria();
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        bp = locationManager.getBestProvider(criteria, true);
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, MY_PERMISSION_ACCES_FINE_LOCATION);
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, MY_PERMISSION_ACCES_COARSE_LOCATION);
            return;
        }
        location = locationManager.getLastKnownLocation(bp);
        locationManager.requestLocationUpdates(
                ""+bp,
                500,
                0.5f,
                (LocationListener) this
        );

        bestprovider.setText("Best provider:" + bp);
        longitude.setText("Longitude: " + location.getLongitude());
        latitude.setText("Latitude: " + location.getLatitude());
        archivaldata.setText("Measurement readings: \n\n");
        Log.d("GPSA", bp+ " "+ location.getLongitude()+ " "+ location.getLatitude());

        osm = findViewById(R.id.osm);
        Context context = getApplicationContext();
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context));

        osm.setTileSource(TileSourceFactory.MAPNIK);
        osm.setBuiltInZoomControls(true);
        osm.setMultiTouchControls(true);

        mapController = (MapController) osm.getController();
        mapController.setZoom(12);

        GeoPoint geoPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
        mapController.setCenter(geoPoint);
        mapController.animateTo(geoPoint);
        addMarkerToMap(geoPoint);
        osm.setMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                Log.d("GPSA", "onScroll()");
                return false;
            }
            @Override
            public boolean onZoom(ZoomEvent event) {
                Log.d("GPSA", "onZoom()");
                return false;
            }
        });
        checkGpsStatus();

    }
    private void checkGpsStatus() {
        LocationManager lm =
                (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        boolean isGpsEnabled =
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER);

        if (isGpsEnabled) {
            text_gps.setText("GPS ON");
            text_gps.setTextColor(Color.GREEN);
        } else {
            text_gps.setText("GPS OFF");
            text_gps.setTextColor(Color.RED);
        }
    }


    private void addMarkerToMap(GeoPoint center) {
        Marker marker = new Marker(osm);
        marker.setPosition(center);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setTitle("My position");
        Drawable drawable = ContextCompat.getDrawable(this, R.drawable.pin);
        Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
        Bitmap scaledBitmap = Bitmap.createScaledBitmap(
                bitmap,
                64,
                64,
                true
        );

        Drawable scaledDrawable = new BitmapDrawable(
                getResources(),
                scaledBitmap
        );

        marker.setIcon(scaledDrawable);

        osm.getOverlays().clear();
        osm.getOverlays().add(marker);
        osm.invalidate();
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.menu_sms) {
            sendSms();
            return true;
        }
        if (item.getItemId() == R.id.menu_save) {
            saveMapScreenshot();
            return true;
        }
        if (item.getItemId() == R.id.menu_share) {
            shareResults();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void sendSms() {
        String msg = "Latitude: " + location.getLatitude()
                + " Longitude: " + location.getLongitude();

        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("smsto:"));
        intent.putExtra("sms_body", msg);
        startActivity(intent);
    }

    private void shareResults() {
        String text =
                "GPS position:\n" +
                        "Latitude: " + location.getLatitude() + "\n" +
                        "Longitude: " + location.getLongitude();

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(intent, "Udostępnij przez"));
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager =
                (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);

        if (connectivityManager == null) return false;

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            NetworkCapabilities capabilities =
                    connectivityManager.getNetworkCapabilities(connectivityManager.getActiveNetwork());
            if (capabilities == null) return false;

            return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
        } else {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
    }


    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch(requestCode){
            case MY_PERMISSION_ACCES_FINE_LOCATION:{
                if (permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_FINE_LOCATION)
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Log.d("GPSA", "uprawnień" + requestCode + " "+ permissions[0]+grantResults[0]);
                    Log.d(TAG, "Permissions ACCES_FINE_LOCATION was granted");
                    Toast.makeText(this, "Permissions ACCES_FINE_LOCATION was granted", Toast.LENGTH_SHORT).show();
                    this.recreate();
                }else{
                    Log.d(TAG, "Permissions ACCES_FINE_LOCATION denied");
                    Toast.makeText(this, "Permissions ACCES_FINE_LOCATION denied", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            case MY_PERMISSION_ACCES_COARSE_LOCATION: {
                if(permissions[0].equalsIgnoreCase(Manifest.permission.ACCESS_COARSE_LOCATION)
                && grantResults[0]== PackageManager.PERMISSION_GRANTED){
                    Log.d("GPSA", "uprawnienia" + requestCode + " " + permissions[0] + grantResults[0]);
                    Log.d(TAG, "Prmission ACCESS_COARSE_LOCATION was granted");
                    Toast.makeText(this, "Permissions ACCES_COARSE_LOCATION was granted", Toast.LENGTH_SHORT).show();
                    this.recreate();
                }else{
                    Log.d(TAG, "Prmission ACCESS_COARSE_LOCATION denied");
                    Toast.makeText(this, "Permissions ACCES_COARSE_LOCATION denied", Toast.LENGTH_SHORT).show();
                }
                break;
            }
            default: Log.d(TAG, "Another permissions");
        }
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        checkGpsStatus();
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            return;
        }
        bp = locationManager.getBestProvider(criteria, true);
        if (bp == null) return;
        Location lastLocation = locationManager.getLastKnownLocation(bp);
        if (lastLocation == null) return;
        // aktualizacja tekstów
        bestprovider.setText("Best provider: " + bp);
        longitude.setText("Longitude: " + lastLocation.getLongitude());
        latitude.setText("Latitude: " + lastLocation.getLatitude());

        archivaldata.setText(
                archivaldata.getText().toString()
                        + lastLocation.getLongitude()
                        + " "
                        + lastLocation.getLatitude()
                        + "\n"
        );

        amount++;
        Log.d("GPSA", amount + " pomiar: "
                + bp + " "
                + lastLocation.getLongitude() + " "
                + lastLocation.getLatitude());

        GeoPoint geoPoint = new GeoPoint(
                lastLocation.getLatitude(),
                lastLocation.getLongitude()
        );

        mapController.animateTo(geoPoint);
        addMarkerToMap(geoPoint);
    }
    private void saveMapScreenshot() {

        Bitmap bitmap = Bitmap.createBitmap(
                osm.getWidth(),
                osm.getHeight(),
                Bitmap.Config.ARGB_8888
        );

        Canvas canvas = new Canvas(bitmap);
        osm.draw(canvas);

        String fileName = "map_" + System.currentTimeMillis() + ".png";

        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(
                MediaStore.Images.Media.RELATIVE_PATH,
                Environment.DIRECTORY_PICTURES + "/GPSMaps"
        );

        Uri uri = getContentResolver().insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                values
        );

        try {
            OutputStream out = getContentResolver().openOutputStream(uri);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            Toast.makeText(this, "Mapa zapisana w Galerii", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Błąd zapisu mapy", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkGpsStatus();
    }

}
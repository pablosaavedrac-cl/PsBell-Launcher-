package com.psbell.launcher;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.media.MediaMetadata;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    private static final int REQUEST_WALLPAPER = 301;
    private static final String PREFS = "psbell_launcher";
    private static final String KEY_CITY = "city";
    private static final String KEY_COLUMNS = "home_columns";
    private static final String KEY_ROWS = "home_rows";
    private static final String KEY_ICON_SIZE = "icon_size";
    private static final String KEY_FAVORITES = "favorites";
    private static final String KEY_WALLPAPER = "wallpaper_uri";

    private final Handler handler = new Handler();
    private TextView clock, date, weatherIcon, weatherTemp, weatherDesc, weatherCity;
    private TextView trackTitle, trackArtist, playButton;
    private String city = "Temuco";
    private LinearLayout root;
    private ScrollView homeScroll;
    private MediaSessionManager mediaManager;
    private MediaController mediaController;
    private MediaController.Callback mediaCallback;
    private BroadcastReceiver mediaReceiver;

    private int homeColumns = 4;
    private int homeRows = 5;
    private int iconSize = 58;
    private ArrayList<String> favorites = new ArrayList<>();
    private Uri wallpaperUri;

    private final String[] defaultFavorites = {
        "YouTube", "Spotify", "Netflix", "Steam",
        "WhatsApp", "Telegram", "Discord", "Play Store"
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(83,111,158));
        getWindow().setNavigationBarColor(Color.rgb(36,54,79));
        getWindow().getDecorView().setSystemUiVisibility(0);

        loadPreferences();
        buildHome();
        updateClock();
        handler.post(clockTick);
        loadWeather();
        setupMedia();
    }

    private void loadPreferences() {
        android.content.SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        city = p.getString(KEY_CITY, "Temuco");
        homeColumns = p.getInt(KEY_COLUMNS, 4);
        homeRows = p.getInt(KEY_ROWS, 5);
        iconSize = p.getInt(KEY_ICON_SIZE, 58);

        String saved = p.getString(KEY_FAVORITES, null);
        favorites.clear();
        if (saved == null) {
            favorites.addAll(Arrays.asList(defaultFavorites));
        } else if (!saved.trim().isEmpty()) {
            favorites.addAll(Arrays.asList(saved.split("\\n")));
        }

        String uri = p.getString(KEY_WALLPAPER, null);
        if (uri != null) {
            try {
                wallpaperUri = Uri.parse(uri);
            } catch (Exception ignored) {}
        }
    }

    private void savePreferences() {
        StringBuilder saved = new StringBuilder();
        for (String item : favorites) {
            if (saved.length() > 0) saved.append("\n");
            saved.append(item);
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
            .putString(KEY_CITY, city)
            .putInt(KEY_COLUMNS, homeColumns)
            .putInt(KEY_ROWS, homeRows)
            .putInt(KEY_ICON_SIZE, iconSize)
            .putString(KEY_FAVORITES, saved.toString())
            .apply();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshMedia();
    }

    private final Runnable clockTick = new Runnable() {
        public void run() {
            if (clock != null) updateClock();
            handler.postDelayed(this, 30000);
        }
    };

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void buildHome() {
        homeScroll = new ScrollView(this);
        homeScroll.setFillViewport(true);
        homeScroll.setClipToPadding(false);

        root = column();
        root.setPadding(dp(22), dp(24), dp(22), dp(22));
        root.setBackgroundResource(R.drawable.home_background);
        homeScroll.addView(root);
        setContentView(homeScroll);

        applySavedWallpaper();

        homeScroll.setOnLongClickListener(v -> {
            showCustomization();
            return true;
        });
        root.setOnLongClickListener(v -> {
            showCustomization();
            return true;
        });
        homeScroll.setLongClickable(true);
        root.setLongClickable(true);

        LinearLayout top = row();
        top.setGravity(Gravity.TOP);

        LinearLayout timeBlock = column();
        clock = text("09:24", 54, Color.WHITE, false);
        clock.setShadowLayer(dp(3),0,dp(2),0x55000000);
        date = text("Viernes, 4 de diciembre", 15, Color.WHITE, false);
        date.setShadowLayer(dp(2),0,dp(1),0x55000000);
        timeBlock.addView(clock);
        timeBlock.addView(date);
        top.addView(timeBlock, new LinearLayout.LayoutParams(0,-2,1));

        LinearLayout weather = column();
        weather.setPadding(dp(15),dp(14),dp(15),dp(14));
        weather.setBackgroundResource(R.drawable.card_glass);
        weather.setGravity(Gravity.CENTER);
        weather.setOnClickListener(v -> chooseCity());

        weatherIcon = text("🌤️",29,Color.WHITE,false);
        weather.addView(weatherIcon);
        weatherTemp = text("--°",26,Color.rgb(50,65,82),true);
        weather.addView(weatherTemp);
        weatherDesc = text("Consultando…",11,Color.rgb(65,78,94),false);
        weather.addView(weatherDesc);
        weatherCity = text(city,11,Color.rgb(65,78,94),true);
        weather.addView(weatherCity);
        top.addView(weather,new LinearLayout.LayoutParams(dp(122),dp(150)));
        root.addView(top);

        TextView hint = text("Tu espacio, a tu ritmo",14,Color.WHITE,true);
        hint.setShadowLayer(dp(2),0,dp(1),0x55000000);
        LinearLayout.LayoutParams hintP = new LinearLayout.LayoutParams(-2,-2);
        hintP.topMargin = dp(22);
        root.addView(hint,hintP);

        TextView search = text("⌕     Buscar aplicaciones",16,Color.rgb(77,91,108),false);
        search.setPadding(dp(18),dp(14),dp(18),dp(14));
        search.setBackground(bg(0xEFFFFFFF,28));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,dp(52));
        sp.topMargin = dp(12);
        root.addView(search,sp);
        search.setOnClickListener(v -> showDrawer());

        // Reproductor multimedia
        LinearLayout media = row();
        media.setPadding(dp(14),dp(12),dp(12),dp(12));
        media.setBackground(bg(0xDFFFFFFF,25));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1,dp(82));
        mp.topMargin = dp(16);
        root.addView(media,mp);

        TextView album = text("♫",30,Color.WHITE,true);
        album.setGravity(Gravity.CENTER);
        album.setBackground(bg(0xFF526F9E,18));
        media.addView(album,new LinearLayout.LayoutParams(dp(56),dp(56)));

        LinearLayout meta = column();
        meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.setPadding(dp(12),0,dp(4),0);
        trackTitle = text("Nada reproduciéndose",13,Color.rgb(43,57,73),true);
        trackArtist = text("Abre tu reproductor favorito",11,Color.rgb(91,104,120),false);
        meta.addView(trackTitle);
        meta.addView(trackArtist);
        media.addView(meta,new LinearLayout.LayoutParams(0,-2,1));

        LinearLayout controls = row();
        TextView prev = text("|◀",19,Color.rgb(54,75,104),true);
        prev.setGravity(Gravity.CENTER);
        prev.setOnClickListener(v -> mediaAction(0));
        controls.addView(prev,new LinearLayout.LayoutParams(dp(34),dp(48)));
        playButton = text("▶",22,Color.rgb(54,75,104),true);
        playButton.setGravity(Gravity.CENTER);
        playButton.setOnClickListener(v -> mediaAction(1));
        controls.addView(playButton,new LinearLayout.LayoutParams(dp(42),dp(48)));
        TextView next = text("▶|",19,Color.rgb(54,75,104),true);
        next.setGravity(Gravity.CENTER);
        next.setOnClickListener(v -> mediaAction(2));
        controls.addView(next,new LinearLayout.LayoutParams(dp(34),dp(48)));
        media.addView(controls);
        media.setOnClickListener(v -> openMediaSettingsIfNeeded());

        LinearLayout section = row();
        section.setGravity(Gravity.CENTER_VERTICAL);
        section.setPadding(0,dp(22),0,dp(12));
        TextView appsTitle = text("Favoritos",19,Color.rgb(43,57,73),true);
        section.addView(appsTitle,new LinearLayout.LayoutParams(0,-2,1));
        TextView all = text("Ver todas  ›",13,Color.rgb(65,91,125),true);
        section.addView(all);
        all.setOnClickListener(v -> showDrawer());
        root.addView(section);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(homeColumns);
        grid.setRowCount(homeRows);
        grid.setUseDefaultMargins(false);
        int tileHeight = Math.max(dp(88), dp(iconSize + 47));

        int maxSlots = homeColumns * homeRows;
        for (int index = 0; index < favorites.size() && index < maxSlots; index++) {
            String name = favorites.get(index);
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED,1f),
                GridLayout.spec(GridLayout.UNDEFINED,1f)
            );
            gp.width = 0;
            gp.height = tileHeight;
            grid.addView(appTile(name),gp);
        }
        root.addView(grid);

        TextView note = text("Mantén pulsada una zona vacía para personalizar",11,0xCCFFFFFF,false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1,-2);
        np.topMargin = dp(10);
        root.addView(note,np);

        LinearLayout dock = row();
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(dp(8),dp(10),dp(8),dp(10));
        dock.setBackground(bg(0xCFFFFFFF,30));
        for (String n : new String[]{"Teléfono","Mensajes","Chrome","Cámara"}) {
            View tile = appTile(n);
            dock.addView(tile,new LinearLayout.LayoutParams(0,dp(72),1));
        }
        LinearLayout.LayoutParams dockP = new LinearLayout.LayoutParams(-1,-2);
        dockP.topMargin = dp(16);
        root.addView(dock,dockP);
    }

    private void showCustomization() {
        String[] options = {
            "Distribución de iconos",
            "Tamaño de iconos",
            "Editar aplicaciones favoritas",
            "Cambiar fondo de pantalla",
            "Restablecer fondo original"
        };
        new AlertDialog.Builder(this)
            .setTitle("Personalizar PsBell")
            .setItems(options,(dialog,which) -> {
                if (which == 0) chooseGrid();
                else if (which == 1) chooseIconSize();
                else if (which == 2) editFavorites();
                else if (which == 3) chooseWallpaper();
                else resetWallpaper();
            })
            .setNegativeButton("Cerrar",null)
            .show();
    }

    private void chooseGrid() {
        String[] options = {"4 × 5", "5 × 5", "5 × 6"};
        int checked = homeColumns == 4 ? 0 : (homeRows == 5 ? 1 : 2);
        new AlertDialog.Builder(this)
            .setTitle("Distribución de iconos")
            .setSingleChoiceItems(options,checked,(d,which) -> {
                homeColumns = which == 0 ? 4 : 5;
                homeRows = which == 2 ? 6 : 5;
                savePreferences();
                d.dismiss();
                rebuildHome();
            })
            .setNegativeButton("Cancelar",null)
            .show();
    }

    private void chooseIconSize() {
        String[] options = {"Pequeño", "Mediano", "Grande"};
        int checked = iconSize <= 50 ? 0 : (iconSize >= 65 ? 2 : 1);
        new AlertDialog.Builder(this)
            .setTitle("Tamaño de iconos")
            .setSingleChoiceItems(options,checked,(d,which) -> {
                iconSize = which == 0 ? 48 : (which == 1 ? 58 : 68);
                savePreferences();
                d.dismiss();
                rebuildHome();
            })
            .setNegativeButton("Cancelar",null)
            .show();
    }

    private void editFavorites() {
        List<ResolveInfo> apps = getInstalledApps();
        ArrayList<String> labels = new ArrayList<>();
        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(getPackageManager()).toString();
            if (!labels.contains(label)) labels.add(label);
        }

        Collections.sort(labels,String.CASE_INSENSITIVE_ORDER);
        String[] choices = labels.toArray(new String[0]);
        boolean[] checked = new boolean[choices.length];
        for (int i=0;i<choices.length;i++) checked[i] = favorites.contains(choices[i]);

        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Aplicaciones favoritas")
            .setMultiChoiceItems(choices,checked,(d,which,isChecked) -> checked[which] = isChecked)
            .setPositiveButton("Guardar",(d,which) -> {
                favorites.clear();
                int maxSlots = homeColumns * homeRows;
                for (int i=0;i<choices.length;i++) {
                    if (checked[i] && favorites.size() < maxSlots) favorites.add(choices[i]);
                }
                if (favorites.size() >= maxSlots) {
                    Toast.makeText(this,"Se guardaron hasta " + maxSlots + " favoritos según tu cuadrícula",Toast.LENGTH_LONG).show();
                }
                savePreferences();
                rebuildHome();
            })
            .setNegativeButton("Cancelar",null)
            .create();
        dialog.show();
    }

    private void chooseWallpaper() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent,REQUEST_WALLPAPER);
    }

    private void resetWallpaper() {
        wallpaperUri = null;
        getSharedPreferences(PREFS,MODE_PRIVATE).edit().remove(KEY_WALLPAPER).apply();
        if (root != null) root.setBackgroundResource(R.drawable.home_background);
        Toast.makeText(this,"Fondo original restaurado",Toast.LENGTH_SHORT).show();
    }

    private void applySavedWallpaper() {
        if (wallpaperUri == null || root == null) return;
        try {
            InputStream in = getContentResolver().openInputStream(wallpaperUri);
            if (in == null) return;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            in.close();
            in = getContentResolver().openInputStream(wallpaperUri);
            BitmapFactory.decodeStream(in,null,bounds);
            in.close();

            int sample = 1;
            while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            in = getContentResolver().openInputStream(wallpaperUri);
            Bitmap bitmap = BitmapFactory.decodeStream(in,null,opts);
            in.close();
            if (bitmap != null) {
                BitmapDrawable drawable = new BitmapDrawable(getResources(),bitmap);
                drawable.setGravity(Gravity.FILL);
                root.setBackground(drawable);
            }
        } catch (Exception e) {
            Toast.makeText(this,"No se pudo cargar el fondo guardado",Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if (requestCode == REQUEST_WALLPAPER && resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {}
                wallpaperUri = uri;
                getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString(KEY_WALLPAPER,uri.toString()).apply();
                applySavedWallpaper();
            }
        }
    }

    private void rebuildHome() {
        String currentCity = city;
        buildHome();
        city = currentCity;
        updateClock();
        loadWeather();
        refreshMedia();
    }

    private List<ResolveInfo> getInstalledApps() {
        PackageManager pm = getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        return pm.queryIntentActivities(query,0);
    }

    // Iconos dibujados de forma sencilla para las aplicaciones favoritas y el dock.
    private class PsBellIconView extends View {
        private final String label;
        private final Paint p = new Paint(3);

        PsBellIconView(String label) {
            super(MainActivity.this);
            this.label = label;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            float s = Math.min(w,h), r = s * .27f;
            p.setColor(iconColor(label));
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect((w-s)/2,(h-s)/2,(w+s)/2,(h+s)/2,r,r,p);
            p.setColor(Color.WHITE);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            p.setTextSize(s*.48f);
            String mark = iconMark(label);
            Paint.FontMetrics fm = p.getFontMetrics();
            float y = h/2-(fm.ascent+fm.descent)/2;
            c.drawText(mark,w/2,y,p);
            if (label.equals("Spotify")) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(s*.035f);
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int i=0;i<3;i++) {
                    c.drawArc(w*.27f,h*.34f+i*s*.085f,w*.73f,h*.63f+i*s*.085f,205,130,false,p);
                }
            }
            if (label.equals("Play Store")) {
                p.setStyle(Paint.Style.FILL);
                Path t = new Path();
                t.moveTo(w*.43f,h*.32f);
                t.lineTo(w*.68f,h*.5f);
                t.lineTo(w*.43f,h*.68f);
                t.close();
                p.setColor(0xFF34A853);
                c.drawPath(t,p);
            }
        }
    }

    private int iconColor(String n) {
        switch(n) {
            case "YouTube": return 0xFFE53935;
            case "Spotify": return 0xFF1DB954;
            case "Netflix": return 0xFF202124;
            case "Steam": return 0xFF2367A8;
            case "WhatsApp": case "Teléfono": return 0xFF20B86A;
            case "Telegram": return 0xFF2AABEE;
            case "Discord": return 0xFF6574E8;
            case "Play Store": return 0xFFF8FAFC;
            case "Mensajes": return 0xFF4B8CEB;
            case "Chrome": return 0xFFF2B632;
            case "Cámara": return 0xFF566477;
            default: return 0xFF718096;
        }
    }

    private String iconMark(String n) {
        switch(n) {
            case "YouTube": return "▶";
            case "Spotify": return "";
            case "Netflix": return "N";
            case "Steam": return "⚙";
            case "WhatsApp": return "◔";
            case "Telegram": return "➤";
            case "Discord": return "◕";
            case "Play Store": return "";
            case "Teléfono": return "☎";
            case "Mensajes": return "●";
            case "Chrome": return "◉";
            case "Cámara": return "◎";
            default: return "•";
        }
    }

    private View appTile(String label) {
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(3),dp(4),dp(3),dp(2));
        PsBellIconView icon = new PsBellIconView(label);
        tile.addView(icon,new LinearLayout.LayoutParams(dp(iconSize),dp(iconSize)));
        TextView name = text(label,11,Color.rgb(45,58,75),true);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1,-2);
        np.topMargin = dp(5);
        tile.addView(name,np);
        DrawableResult result = findApp(label);
        tile.setOnClickListener(v -> launch(result.packageName,label));
        return tile;
    }

    private static class DrawableResult {
        String packageName;
    }

    private DrawableResult findApp(String label) {
        DrawableResult r = new DrawableResult();
        PackageManager pm = getPackageManager();
        String[][] candidates = {
            {"YouTube","com.google.android.youtube"},
            {"Spotify","com.spotify.music"},
            {"Netflix","com.netflix.mediaclient"},
            {"Steam","com.valvesoftware.android.steam.community"},
            {"WhatsApp","com.whatsapp"},
            {"Telegram","org.telegram.messenger"},
            {"Discord","com.discord"},
            {"Play Store","com.android.vending"},
            {"Teléfono","com.google.android.dialer"},
            {"Teléfono","com.android.phone"},
            {"Mensajes","com.google.android.apps.messaging"},
            {"Mensajes","com.android.mms"},
            {"Chrome","com.android.chrome"},
            {"Cámara","com.android.camera"},
            {"Cámara","com.google.android.GoogleCamera"}
        };
        for (String[] c : candidates) {
            if (c[0].equals(label)) {
                try {
                    pm.getApplicationInfo(c[1],0);
                    r.packageName = c[1];
                    return r;
                } catch(Exception ignored) {}
            }
        }
        for (ResolveInfo ri : getInstalledApps()) {
            if (ri.loadLabel(pm).toString().equalsIgnoreCase(label)) {
                r.packageName = ri.activityInfo.packageName;
                return r;
            }
        }
        return r;
    }

    private void launch(String pkg,String label) {
        if (pkg != null) {
            try {
                Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
                if (i != null) {
                    startActivity(i);
                    return;
                }
            } catch(Exception ignored) {}
        }
        Toast.makeText(this,"No encontré "+label+" en el teléfono",Toast.LENGTH_SHORT).show();
    }

    private void updateClock() {
        if (clock == null || date == null) return;
        java.text.SimpleDateFormat tf = new java.text.SimpleDateFormat("HH:mm",new Locale("es","CL"));
        java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("EEEE, d 'de' MMMM",new Locale("es","CL"));
        Date now = new Date();
        clock.setText(tf.format(now));
        String d = df.format(now);
        date.setText(Character.toUpperCase(d.charAt(0))+d.substring(1));
    }

    // Controles multimedia
    private void setupMedia() {
        mediaManager = (MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
        mediaReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context c,Intent i) { refreshMedia(); }
        };
        registerReceiver(mediaReceiver,new IntentFilter(PsBellMediaListener.ACTION_MEDIA_CHANGED),Context.RECEIVER_NOT_EXPORTED);
        mediaCallback = new MediaController.Callback() {
            @Override public void onPlaybackStateChanged(PlaybackState state) { updatePlayGlyph(state); }
            @Override public void onMetadataChanged(MediaMetadata metadata) { showMetadata(metadata); }
        };
        refreshMedia();
    }

    private void refreshMedia() {
        if (mediaManager == null || trackTitle == null) return;
        try {
            List<MediaController> sessions = mediaManager.getActiveSessions(new ComponentName(this,PsBellMediaListener.class));
            if (sessions != null && !sessions.isEmpty()) {
                MediaController next = sessions.get(0);
                if (mediaController != null) {
                    try { mediaController.unregisterCallback(mediaCallback); } catch(Exception ignored) {}
                }
                mediaController = next;
                mediaController.registerCallback(mediaCallback);
                showMetadata(mediaController.getMetadata());
                updatePlayGlyph(mediaController.getPlaybackState());
            } else {
                mediaController = null;
                trackTitle.setText("Nada reproduciéndose");
                trackArtist.setText("Activa acceso a notificaciones");
                playButton.setText("▶");
            }
        } catch(SecurityException e) {
            trackTitle.setText("Conectar reproductor");
            trackArtist.setText("Toca aquí para activar controles");
        }
    }

    private void showMetadata(MediaMetadata m) {
        if (m == null || trackTitle == null) return;
        String title = m.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (title != null) trackTitle.setText(title);
        if (artist != null) trackArtist.setText(artist);
    }

    private void updatePlayGlyph(PlaybackState s) {
        if (playButton != null) playButton.setText(s != null && s.getState() == PlaybackState.STATE_PLAYING ? "Ⅱ" : "▶");
    }

    private void mediaAction(int action) {
        if (mediaController == null) {
            openMediaSettingsIfNeeded();
            return;
        }
        try {
            MediaController.TransportControls t = mediaController.getTransportControls();
            if (action == 0) t.skipToPrevious();
            else if (action == 2) t.skipToNext();
            else {
                PlaybackState s = mediaController.getPlaybackState();
                if (s != null && s.getState() == PlaybackState.STATE_PLAYING) t.pause();
                else t.play();
            }
        } catch(Exception e) {
            Toast.makeText(this,"El reproductor no permite ese control",Toast.LENGTH_SHORT).show();
        }
    }

    private void openMediaSettingsIfNeeded() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch(Exception e) {
            Toast.makeText(this,"Activa el acceso a notificaciones para controlar música",Toast.LENGTH_LONG).show();
        }
    }

    // Cajón de aplicaciones
    private void showDrawer() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = getInstalledApps();
        Collections.sort(apps,(a,b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
        ArrayList<String> labels = new ArrayList<>();
        for (ResolveInfo ri : apps) labels.add(ri.loadLabel(pm).toString());

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Buscar aplicación");
        ListView list = new ListView(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,labels);
        list.setAdapter(adapter);

        LinearLayout box = column();
        box.setPadding(dp(18),dp(8),dp(18),dp(12));
        box.addView(search);
        box.addView(list,new LinearLayout.LayoutParams(-1,dp(440)));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Aplicaciones")
            .setView(box)
            .setNegativeButton("Cerrar",null)
            .create();

        list.setOnItemClickListener((p,v,pos,id) -> {
            String selected = adapter.getItem(pos);
            for (ResolveInfo ri : apps) {
                if (ri.loadLabel(pm).toString().equals(selected)) {
                    Intent launch = pm.getLaunchIntentForPackage(ri.activityInfo.packageName);
                    if (launch != null) startActivity(launch);
                    break;
                }
            }
            dialog.dismiss();
        });
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { adapter.getFilter().filter(s); }
            public void afterTextChanged(Editable e) {}
        });
        dialog.show();
    }

    private void chooseCity() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(city);
        input.setHint("Ej. Temuco");
        new AlertDialog.Builder(this)
            .setTitle("Ciudad del clima")
            .setMessage("Escribe tu ciudad para consultar el tiempo actual.")
            .setView(input)
            .setNegativeButton("Cancelar",null)
            .setPositiveButton("Guardar",(d,w) -> {
                String c = input.getText().toString().trim();
                if (!c.isEmpty()) {
                    city = c;
                    getSharedPreferences(PREFS,MODE_PRIVATE).edit().putString(KEY_CITY,city).apply();
                    weatherCity.setText(city);
                    loadWeather();
                }
            })
            .show();
    }

    private void loadWeather() {
        if (weatherDesc == null) return;
        weatherDesc.setText("Actualizando…");
        new Thread(() -> {
            try {
                String q = URLEncoder.encode(city,"UTF-8");
                URL gu = new URL("https://geocoding-api.open-meteo.com/v1/search?name="+q+"&count=1&language=es&format=json");
                JSONObject geo = new JSONObject(read(gu));
                JSONArray results = geo.optJSONArray("results");
                if (results == null || results.length() == 0) throw new Exception("Ciudad no encontrada");
                JSONObject place = results.getJSONObject(0);
                double lat = place.getDouble("latitude");
                double lon = place.getDouble("longitude");
                URL fu = new URL("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,weather_code&timezone=auto");
                JSONObject forecast = new JSONObject(read(fu)).getJSONObject("current");
                final String temp = Math.round(forecast.getDouble("temperature_2m"))+"°C";
                final int code = forecast.getInt("weather_code");
                final String desc = weatherText(code);
                final String icon = weatherIconFor(code);
                runOnUiThread(() -> {
                    if (weatherTemp != null) weatherTemp.setText(temp);
                    if (weatherDesc != null) weatherDesc.setText(desc);
                    if (weatherCity != null) weatherCity.setText(city);
                    if (weatherIcon != null) weatherIcon.setText(icon);
                });
            } catch(Exception e) {
                runOnUiThread(() -> { if (weatherDesc != null) weatherDesc.setText("Toca para configurar"); });
            }
        }).start();
    }

    private String read(URL url) throws Exception {
        HttpURLConnection c = (HttpURLConnection)url.openConnection();
        c.setConnectTimeout(7000);
        c.setReadTimeout(7000);
        c.setRequestProperty("User-Agent","PsBell-Launcher/1.3");
        try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] b = new byte[2048];
            int n;
            while ((n = in.read(b)) != -1) out.write(b,0,n);
            return out.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    private String weatherIconFor(int code) {
        if (code == 0) return "☀️";
        if (code <= 3) return "🌤️";
        if (code <= 48) return "🌫️";
        if (code <= 67) return "🌧️";
        if (code <= 77) return "❄️";
        if (code <= 82) return "🌦️";
        if (code <= 86) return "🌨️";
        return "⛈️";
    }

    private String weatherText(int code) {
        if (code == 0) return "Despejado";
        if (code <= 3) return "Parcialmente nublado";
        if (code <= 48) return "Niebla";
        if (code <= 67) return "Lluvia";
        if (code <= 77) return "Nieve";
        if (code <= 82) return "Chubascos";
        if (code <= 86) return "Nieve";
        return "Tormenta";
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(clockTick);
        if (mediaController != null && mediaCallback != null) {
            try { mediaController.unregisterCallback(mediaCallback); } catch(Exception ignored) {}
        }
        if (mediaReceiver != null) {
            try { unregisterReceiver(mediaReceiver); } catch(Exception ignored) {}
        }
    }
}

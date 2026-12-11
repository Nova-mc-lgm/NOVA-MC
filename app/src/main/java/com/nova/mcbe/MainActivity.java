package com.nova.mcbe;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.app.ProgressDialog;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int PICK_APK = 110;
    private static final int PICK_MOD = 111;
    private static final int PICK_TEXTURE = 112;
    private static final int PICK_SKIN = 113;
    private static final int PICK_CAPE = 114;
    private static final int REQUEST_UNKNOWN_APPS = 115;
    private static final int PICK_FORCE_COMPATIBLE = 116;
    private static final String APP_VERSION = "1.2.0";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final long MAX_PACK_UNCOMPRESSED_BYTES = 512L * 1024L * 1024L;
    private static final int MAX_MANIFEST_BYTES = 2 * 1024 * 1024;

    private final int BG = Color.rgb(8, 13, 24);
    private final int PANEL = Color.rgb(16, 26, 43);
    private final int CARD = Color.rgb(21, 34, 55);
    private final int CYAN = Color.rgb(16, 207, 255);
    private final int BLUE = Color.rgb(35, 116, 255);
    private final int WHITE = Color.rgb(235, 245, 255);
    private final int MUTED = Color.rgb(142, 163, 190);

    private LinearLayout root;
    private LinearLayout content;
    private String currentPage = "Home";
    private Uri pendingApk;
    private File libraryRoot;
    private int forceTargetPatch = 70;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        if (Build.VERSION.SDK_INT >= 29) {
            w.setNavigationBarContrastEnforced(false);
        }
        libraryRoot = new File(getFilesDir(), "nova-library");
        for (String folder : new String[]{"mods", "textures", "skins", "capes", "other"}) {
            new File(libraryRoot, folder).mkdirs();
        }
        buildShell();
        String requestedPage = getIntent().getStringExtra("nova_page");
        showPage(requestedPage == null ? "Home" : requestedPage);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String requestedPage = intent.getStringExtra("nova_page");
        if (requestedPage != null && content != null) showPage(requestedPage);
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(BG);

        LinearLayout sidebar = new LinearLayout(this);
        sidebar.setOrientation(LinearLayout.VERTICAL);
        sidebar.setPadding(dp(14), dp(14), dp(12), dp(12));
        sidebar.setBackground(round(PANEL, 20));
        LinearLayout.LayoutParams sideLp = new LinearLayout.LayoutParams(dp(188), -1);
        sideLp.setMargins(dp(12), dp(12), dp(8), dp(12));
        root.addView(sidebar, sideLp);

        LinearLayout brand = new LinearLayout(this);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        brand.addView(logo, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout brandText = new LinearLayout(this);
        brandText.setOrientation(LinearLayout.VERTICAL);
        TextView name = label("NOVA", 18, WHITE, true);
        TextView sub = label("MCBE LAUNCHER", 9, CYAN, true);
        brandText.addView(name);
        brandText.addView(sub);
        LinearLayout.LayoutParams brandTextLp = new LinearLayout.LayoutParams(0, -2, 1);
        brandTextLp.leftMargin = dp(8);
        brand.addView(brandText, brandTextLp);
        sidebar.addView(brand);

        TextView version = label("BEDROCK 26.60+  •  ARM64", 9, MUTED, true);
        version.setPadding(dp(8), dp(18), 0, dp(12));
        sidebar.addView(version);

        String[] pages = {"Home", "Mods", "Textures", "Skins & Capes", "Downloads", "Tools", "Library", "Settings"};
        for (String page : pages) {
            TextView nav = label(page, 13, page.equals(currentPage) ? CYAN : WHITE, true);
            nav.setGravity(Gravity.CENTER_VERTICAL);
            nav.setPadding(dp(13), 0, dp(8), 0);
            nav.setBackground(round(page.equals(currentPage) ? Color.rgb(17, 53, 78) : PANEL, 12));
            LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, dp(42));
            np.topMargin = dp(4);
            sidebar.addView(nav, np);
            nav.setOnClickListener(v -> showPage(page));
        }

        View spacer = new View(this);
        sidebar.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));
        TextView foot = label("NOVA  •  v" + APP_VERSION, 10, MUTED, false);
        foot.setPadding(dp(8), dp(10), 0, dp(4));
        sidebar.addView(foot);

        LinearLayout main = new LinearLayout(this);
        main.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mainLp = new LinearLayout.LayoutParams(0, -1, 1);
        mainLp.setMargins(dp(4), dp(12), dp(12), dp(12));
        root.addView(main, mainLp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView topTitle = label("YOUR BEDROCK WORKSPACE", 11, MUTED, true);
        top.addView(topTitle, new LinearLayout.LayoutParams(0, dp(34), 1));
        TextView chip = label("●  READY", 10, CYAN, true);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(12), 0, dp(12), 0);
        chip.setBackground(round(Color.rgb(13, 44, 60), 30));
        top.addView(chip, new LinearLayout.LayoutParams(-2, dp(30)));
        main.addView(top);

        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(8), dp(4), dp(20));
        scroller.addView(content);
        main.addView(scroller, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void showPage(String page) {
        currentPage = page;
        content.removeAllViews();
        addTitle(page, pageSubtitle(page));
        switch (page) {
            case "Home": showHome(); break;
            case "Mods": showMods(); break;
            case "Textures": showTextures(); break;
            case "Skins & Capes": showSkins(); break;
            case "Downloads": showDownloads(); break;
            case "Tools": showTools(); break;
            case "Library": showLibrary(); break;
            default: showSettings(); break;
        }
        refreshNavSelection();
    }

    private String pageSubtitle(String page) {
        switch (page) {
            case "Home": return "Launch your installed Bedrock build and manage add-ons.";
            case "Mods": return "Import and organize packs and loader files.";
            case "Textures": return "Keep resource packs and shader-related files in one place.";
            case "Skins & Capes": return "Store skin images and skin-pack files.";
            case "Downloads": return "Browse Bedrock add-on libraries in your browser.";
            case "Tools": return "Overlay access and device-side performance helpers.";
            case "Library": return "Files currently stored inside NOVA.";
            default: return "Launcher information and compatibility notes.";
        }
    }

    private void refreshNavSelection() {
        if (root == null) return;
        // The sidebar is the first child of root; refresh its navigation rows.
        LinearLayout side = (LinearLayout) root.getChildAt(0);
        for (int i = 0; i < side.getChildCount(); i++) {
            View v = side.getChildAt(i);
            if (v instanceof TextView) {
                TextView t = (TextView) v;
                String s = t.getText().toString();
                if (s.equals("Home") || s.equals("Mods") || s.equals("Textures") ||
                    s.equals("Skins & Capes") || s.equals("Downloads") || s.equals("Tools") ||
                    s.equals("Library") || s.equals("Settings")) {
                    boolean active = s.equals(currentPage);
                    t.setTextColor(active ? CYAN : WHITE);
                    t.setBackground(round(active ? Color.rgb(17, 53, 78) : PANEL, 12));
                }
            }
        }
    }

    private void showHome() {
        LinearLayout hero = card();
        hero.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow = label("NOVA MCBE  /  MOBILE EDITION", 10, CYAN, true);
        left.addView(eyebrow);
        TextView headline = label("Your game.\nYour setup.", 27, WHITE, true);
        headline.setPadding(0, dp(6), 0, dp(4));
        left.addView(headline);
        left.addView(label("Built for landscape play on Android.", 12, MUTED, false));
        TextView supported = label("TARGET  •  BEDROCK 26.60+  /  1.26.60+", 10, CYAN, true);
        supported.setPadding(0, dp(16), 0, 0);
        left.addView(supported);
        hero.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout right = new LinearLayout(this);
        right.setGravity(Gravity.CENTER);
        right.setOrientation(LinearLayout.VERTICAL);
        Button launch = button("LAUNCH GAME", CYAN, BG);
        right.addView(launch, new LinearLayout.LayoutParams(dp(170), dp(48)));
        launch.setOnClickListener(v -> chooseMinecraftApp());
        Button apk = button("IMPORT APK", BLUE, WHITE);
        LinearLayout.LayoutParams apkLp = new LinearLayout.LayoutParams(dp(170), dp(42));
        apkLp.topMargin = dp(8);
        right.addView(apk, apkLp);
        apk.setOnClickListener(v -> openPicker(PICK_APK, "Select a Minecraft APK"));
        hero.addView(right, new LinearLayout.LayoutParams(dp(190), -2));
        addCard(hero);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        addStat(row, "MOD FILES", countFiles("mods"), "Stored in your local library");
        addStat(row, "TEXTURES", countFiles("textures"), "Resource packs and shaders");
        addStat(row, "SKINS", countFiles("skins") + countFiles("capes"), "Skins and cape images");
        addCard(row);

        TextView quickTitle = label("QUICK ACTIONS", 12, WHITE, true);
        quickTitle.setPadding(0, dp(6), 0, dp(8));
        content.addView(quickTitle);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        addQuickAction(actions, "＋  Add mod", "Import .mcmod, .levimod, .mcaddon or .so", () -> openPicker(PICK_MOD, "Choose a mod file"));
        addQuickAction(actions, "◈  Add texture", "Import .mcpack or .mcaddon", () -> openPicker(PICK_TEXTURE, "Choose a texture pack"));
        addQuickAction(actions, "◉  Add skin", "Import a PNG or skin pack", () -> openPicker(PICK_SKIN, "Choose a skin image or pack"));
        addCard(actions);

        TextView note = label("NOVA organizes compatible content; it does not inject arbitrary native libraries into Minecraft or convert Java shaders into Bedrock shaders.", 11, MUTED, false);
        note.setPadding(dp(4), dp(12), dp(8), 0);
        content.addView(note);
    }

    private void showMods() {
        addInfoCard("MOD IMPORT", "Import .mcmod, .levimod, .mcaddon, .mcpack and .so files. NOVA stores them by type and displays what they need.");
        addActionButton("IMPORT MOD FILE", "Choose a mod file from device storage", CYAN, () -> openPicker(PICK_MOD, "Choose a mod file"));
        addActionButton("FORCE COMPATIBLE", "Adjust Bedrock pack manifest version metadata for 1.26.70+ or 1.26.60+", BLUE, () -> chooseForceCompatibleTarget());
        addInfoCard("FORCE COMPATIBLE LIMITS", "This only rewrites min_engine_version metadata inside valid .mcpack or .mcaddon archives. It may bypass a version check, but it cannot convert old scripts, APIs, shaders or native code. The original is kept unchanged.");
        addInfoCard("FORMAT STATUS", ".mcaddon and .mcpack can be handed to an installed Bedrock app for its normal import flow. .mcmod and .levimod need their matching loader. .so files are native libraries and cannot be loaded into another app just by copying them.");
        addInfoCard("LOADER DETECTION", loaderSummary());
        addFileList("mods");
    }

    private void showTextures() {
        addInfoCard("RESOURCE PACKS", "Import Bedrock .mcpack or .mcaddon files. If Minecraft is installed, NOVA can hand the selected pack to it for import.");
        addActionButton("IMPORT TEXTURE / SHADER PACK", "Select a .mcpack, .mcaddon or compatible pack", CYAN, () -> openPicker(PICK_TEXTURE, "Choose a texture pack"));
        addInfoCard("SHADER LOADER", "NOVA can organize and hand off Bedrock shader/resource packs. A compatible third-party renderer/loader must be installed for the exact Minecraft build; Java Iris shaders cannot be loaded directly.");
        addActionButton("OPEN SHADER / RESOURCE LIBRARY", "Browse compatible Bedrock packs", BLUE, () -> openUrl("https://mcpedl.com/category/texture-packs/"));
        addFileList("textures");
    }

    private void showSkins() {
        addInfoCard("SKIN MANAGER", "Save PNG skins or import skin-pack files. For a standalone PNG, use Minecraft's Dressing Room / Classic Skin import flow after saving it.");
        addActionButton("ADD SKIN", "Choose a PNG or skin-pack file", CYAN, () -> openPicker(PICK_SKIN, "Choose a skin image or pack"));
        addInfoCard("CAPE MANAGER", "Save cape artwork here for reference. Custom capes are controlled by Minecraft account and supported game features; a PNG alone cannot unlock or apply an account cape.");
        addActionButton("ADD CAPE IMAGE", "Choose a PNG image", BLUE, () -> openPicker(PICK_CAPE, "Choose a cape image"));
        addFileList("skins");
        addFileList("capes");
    }

    private void showDownloads() {
        addInfoCard("BEDROCK CONTENT", "Open a resource library, download a compatible pack, then return to NOVA and import the file from Downloads.");
        addActionButton("CHECK NOVA UPDATES", "Look for the latest APK release on GitHub", CYAN, this::checkForUpdates);
        addActionButton("OPEN MCPEDL ADD-ONS", "Browse Bedrock mods and add-ons", CYAN, () -> openUrl("https://mcpedl.com/category/mo/"));
        addActionButton("OPEN CURSEFORGE BEDROCK", "Browse Bedrock add-ons and packs", BLUE, () -> openUrl("https://www.curseforge.com/minecraft-bedrock/search?class=addons"));
        addInfoCard("INSTALL TIP", "Prefer .mcpack, .mcaddon and .mcworld files for normal Bedrock imports. Check the pack's listed game version before installing it.");
    }

    private void showTools() {
        addInfoCard("FLOATING PANEL", "Enable the overlay before launching Minecraft. Android will ask for the display-over-other-apps permission. You can drag the panel while playing.");
        addActionButton("ENABLE FLOATING PANEL", "Show NOVA quick access above other apps", CYAN, () -> enableOverlay());
        addActionButton("STOP FLOATING PANEL", "Remove the overlay from the screen", BLUE, () -> stopService(new Intent(this, OverlayService.class)));
        addInfoCard("PERFORMANCE DASHBOARD", performanceSummary());
        addActionButton("REFRESH PERFORMANCE INFO", "Refresh available RAM and NOVA storage information", BLUE, () -> { showPage("Tools"); });
        addInfoCard("MOD LOADER DETECTION", loaderSummary());
    }

    private void showLibrary() {
        addInfoCard("LOCAL LIBRARY", "Imported files are kept inside NOVA's private app storage. Removing NOVA clears this private library unless you export your files first.");
        addFileList("mods");
        addFileList("textures");
        addFileList("skins");
        addFileList("capes");
        addFileList("other");
    }

    private void showSettings() {
        addInfoCard("ABOUT NOVA", "NOVA MCBE " + APP_VERSION + " • ARM64-friendly Android launcher • Landscape-first • Android game category enabled.");
        addActionButton("GITHUB UPDATE SENSOR", "Check your GitHub Releases for a newer NOVA APK", CYAN, this::checkForUpdates);
        addActionButton("SET GITHUB REPOSITORY", "Set owner/repository, for example username/NOVA-MCBE", BLUE, this::configureGithubRepo);
        addInfoCard("BEDROCK TARGET", "Designed around Bedrock 26.60+ (also written as 1.26.60+ in some build/version labels), including 26.70. The launcher does not patch Minecraft or guarantee that third-party loaders support every build.");
        addInfoCard("APK IMPORT", "APK installation is handled by Android's package installer. Android may ask you to allow NOVA to install apps from this source.");
        addInfoCard("DATA", "Imported files stay in NOVA's private storage. Use the Android app settings to clear data or uninstall.");
    }

    private void addTitle(String title, String subtitle) {
        TextView h = label(title.toUpperCase(Locale.ROOT), 23, WHITE, true);
        h.setPadding(0, dp(12), 0, dp(4));
        content.addView(h);
        TextView s = label(subtitle, 11, MUTED, false);
        s.setPadding(0, 0, 0, dp(14));
        content.addView(s);
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(15), dp(16), dp(15));
        box.setBackground(round(CARD, 18));
        return box;
    }

    private void addCard(View view) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(12);
        content.addView(view, lp);
    }

    private void addInfoCard(String title, String desc) {
        LinearLayout c = card();
        c.addView(label(title, 11, CYAN, true));
        TextView body = label(desc, 12, WHITE, false);
        body.setPadding(0, dp(7), 0, 0);
        c.addView(body);
        addCard(c);
    }

    private void addActionButton(String title, String desc, int color, Runnable action) {
        LinearLayout c = card();
        c.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(label(title, 12, WHITE, true));
        TextView small = label(desc, 10, MUTED, false);
        small.setPadding(0, dp(5), 0, 0);
        texts.addView(small);
        c.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        Button go = button("OPEN", color, color == CYAN ? BG : WHITE);
        c.addView(go, new LinearLayout.LayoutParams(dp(82), dp(38)));
        go.setOnClickListener(v -> action.run());
        c.setOnClickListener(v -> action.run());
        addCard(c);
    }

    private void addStat(LinearLayout parent, String title, int count, String description) {
        LinearLayout c = card();
        c.setPadding(dp(13), dp(12), dp(10), dp(12));
        TextView t = label(title, 9, MUTED, true);
        c.addView(t);
        TextView n = label(String.valueOf(count), 24, CYAN, true);
        n.setPadding(0, dp(5), 0, 0);
        c.addView(n);
        TextView d = label(description, 9, MUTED, false);
        d.setPadding(0, dp(3), 0, 0);
        c.addView(d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.rightMargin = dp(8);
        parent.addView(c, lp);
    }

    private void addQuickAction(LinearLayout parent, String title, String desc, Runnable action) {
        LinearLayout c = card();
        c.setPadding(dp(13), dp(13), dp(12), dp(13));
        c.addView(label(title, 12, WHITE, true));
        TextView d = label(desc, 9, MUTED, false);
        d.setPadding(0, dp(6), 0, 0);
        c.addView(d);
        c.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.rightMargin = dp(8);
        parent.addView(c, lp);
    }

    private void addFileList(String folder) {
        File dir = new File(libraryRoot, folder);
        File[] files = dir.listFiles();
        LinearLayout c = card();
        c.addView(label(folder.toUpperCase(Locale.ROOT) + "  •  " + (files == null ? 0 : files.length), 10, CYAN, true));
        if (files == null || files.length == 0) {
            TextView empty = label("Nothing imported yet.", 10, MUTED, false);
            empty.setPadding(0, dp(7), 0, 0);
            c.addView(empty);
        } else {
            for (File file : files) {
                LinearLayout line = new LinearLayout(this);
                line.setGravity(Gravity.CENTER_VERTICAL);
                line.setOrientation(LinearLayout.HORIZONTAL);
                TextView item = label(file.getName(), 10, WHITE, false);
                line.addView(item, new LinearLayout.LayoutParams(0, dp(34), 1));
                TextView size = label(formatSize(file.length()), 9, MUTED, false);
                line.addView(size);
                c.addView(line);
                View divider = new View(this);
                divider.setBackgroundColor(Color.rgb(38, 53, 75));
                c.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));
            }
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        content.addView(c, lp);
    }

    private void openPicker(int requestCode, String title) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_TITLE, title);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(i, requestCode);
        } catch (ActivityNotFoundException e) {
            toast("No file picker is available on this device.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_UNKNOWN_APPS) {
            if (pendingApk != null && Build.VERSION.SDK_INT >= 26 && getPackageManager().canRequestPackageInstalls()) {
                installApk(pendingApk);
            }
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == PICK_APK) {
            pendingApk = uri;
            installApk(uri);
            return;
        }
        if (requestCode == PICK_FORCE_COMPATIBLE) {
            String pickedName = getDisplayName(uri);
            String pickedExt = extension(pickedName);
            if (!pickedExt.equals("mcpack") && !pickedExt.equals("mcaddon")) {
                toast("Force Compatible supports .mcpack and .mcaddon archives only. The original file was not changed.");
                return;
            }
            forceCompatiblePack(uri, pickedName, forceTargetPatch);
            return;
        }
        String name = getDisplayName(uri);
        String ext = extension(name);
        String folder = requestCode == PICK_MOD ? "mods" :
                requestCode == PICK_TEXTURE ? "textures" :
                requestCode == PICK_SKIN ? "skins" :
                requestCode == PICK_CAPE ? "capes" : "other";
        File saved = copyIntoLibrary(uri, folder, name);
        if (saved == null) {
            toast("Could not copy that file.");
            return;
        }
        toast("Saved: " + saved.getName());
        if (requestCode == PICK_MOD && isBedrockPack(ext)) {
            handToMinecraft(uri, ext);
        } else if (requestCode == PICK_TEXTURE && isBedrockPack(ext)) {
            handToMinecraft(uri, ext);
        } else if ((requestCode == PICK_SKIN || requestCode == PICK_CAPE) && isBedrockPack(ext)) {
            handToMinecraft(uri, ext);
        }
        showPage(currentPage);
    }


    private void chooseForceCompatibleTarget() {
        final String[] targets = {"Bedrock 1.26.70+", "Bedrock 1.26.60+"};
        new AlertDialog.Builder(this)
                .setTitle("Force pack compatibility")
                .setMessage("Choose the target version metadata to write into pack manifests. This changes the pack's minimum-engine version field only; it does not port unsupported code or guarantee that the pack works.")
                .setSingleChoiceItems(targets, forceTargetPatch == 70 ? 0 : 1, (dialog, which) -> forceTargetPatch = which == 0 ? 70 : 60)
                .setPositiveButton("CHOOSE PACK", (dialog, which) -> openPicker(PICK_FORCE_COMPATIBLE, "Choose .mcpack or .mcaddon"))
                .setNegativeButton("CANCEL", null)
                .show();
    }

    private void forceCompatiblePack(Uri source, String originalName, int targetPatch) {
        String ext = extension(originalName);
        if (!ext.equals("mcpack") && !ext.equals("mcaddon")) {
            toast("Choose a .mcpack or .mcaddon file.");
            return;
        }
        File modsDir = new File(libraryRoot, "mods");
        if (!modsDir.exists() && !modsDir.mkdirs()) {
            toast("Could not create the mods folder.");
            return;
        }
        String base = originalName;
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        String targetLabel = "1.26." + targetPatch;
        String outputName = base.replaceAll("[^a-zA-Z0-9._ -]", "_") + "_force_" + targetLabel + "." + ext;
        File output = new File(modsDir, outputName);
        if (output.exists()) output = new File(modsDir, System.currentTimeMillis() + "_" + outputName);
        try {
            int patched = rewritePackManifests(source, output, targetPatch);
            if (patched <= 0) {
                output.delete();
                toast("No valid pack manifest was found. The original file was left unchanged.");
                return;
            }
            toast("Created " + output.getName() + " • updated " + patched + " manifest(s). Test it in Minecraft; compatibility is not guaranteed.");
            showPage("Mods");
        } catch (Exception e) {
            output.delete();
            toast("Could not patch this archive. It may be damaged, encrypted, or not a supported Bedrock pack.");
        }
    }

    private int rewritePackManifests(Uri source, File output, int targetPatch) throws IOException {
        int changed = 0;
        long[] expanded = new long[]{0L};
        try (InputStream raw = getContentResolver().openInputStream(source)) {
            if (raw == null) throw new IOException("Unable to read selected file");
            try (ZipInputStream zin = new ZipInputStream(new BufferedInputStream(raw));
                 ZipOutputStream zout = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(output)))) {
                ZipEntry entry;
                byte[] buffer = new byte[16384];
                while ((entry = zin.getNextEntry()) != null) {
                    ZipEntry outEntry = new ZipEntry(entry.getName());
                    if (entry.getTime() > 0) outEntry.setTime(entry.getTime());
                    if (entry.getComment() != null) outEntry.setComment(entry.getComment());
                    zout.putNextEntry(outEntry);
                    if (!entry.isDirectory() && entry.getName().toLowerCase(Locale.ROOT).endsWith("manifest.json")) {
                        byte[] original = readEntryBounded(zin, expanded);
                        byte[] rewritten = patchManifestJson(original, targetPatch);
                        zout.write(rewritten);
                        if (!java.util.Arrays.equals(original, rewritten)) changed++;
                    } else if (!entry.isDirectory()) {
                        int n;
                        while ((n = zin.read(buffer)) > 0) {
                            expanded[0] += n;
                            if (expanded[0] > MAX_PACK_UNCOMPRESSED_BYTES) {
                                throw new IOException("Pack exceeds safe processing limit");
                            }
                            zout.write(buffer, 0, n);
                        }
                    }
                    zout.closeEntry();
                    zin.closeEntry();
                }
            }
        }
        return changed;
    }

    private byte[] readEntryBounded(InputStream in, long[] expanded) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) > 0) {
            expanded[0] += n;
            if (out.size() + n > MAX_MANIFEST_BYTES || expanded[0] > MAX_PACK_UNCOMPRESSED_BYTES) {
                throw new IOException("Manifest or pack exceeds safe processing limit");
            }
            out.write(buffer, 0, n);
        }
        return out.toByteArray();
    }

    private byte[] patchManifestJson(byte[] original, int targetPatch) {
        try {
            org.json.JSONObject manifest = new org.json.JSONObject(new String(original, StandardCharsets.UTF_8));
            org.json.JSONArray target = new org.json.JSONArray();
            target.put(1);
            target.put(26);
            target.put(targetPatch);
            org.json.JSONObject header = manifest.optJSONObject("header");
            if (header != null) {
                header.put("min_engine_version", target);
            } else {
                manifest.put("min_engine_version", target);
            }
            return manifest.toString(2).getBytes(StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            // Preserve malformed or non-Bedrock JSON entries without modifying them.
            return original;
        }
    }

    private void installApk(Uri uri) {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            try {
                Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + getPackageName()));
                startActivityForResult(settings, REQUEST_UNKNOWN_APPS);
            } catch (Exception e) {
                toast("Allow app installs for NOVA in Android settings.");
            }
            return;
        }
        try {
            Intent install = new Intent(Intent.ACTION_INSTALL_PACKAGE);
            install.setData(uri);
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(install);
        } catch (Exception e) {
            toast("Android could not open its package installer for this APK.");
        }
    }

    private File copyIntoLibrary(Uri uri, String folder, String name) {
        File destDir = new File(libraryRoot, folder);
        destDir.mkdirs();
        String safe = name == null ? "imported_file" : name.replaceAll("[^a-zA-Z0-9._ -]", "_");
        File dest = new File(destDir, safe);
        if (dest.exists()) dest = new File(destDir, System.currentTimeMillis() + "_" + safe);
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream out = new FileOutputStream(dest)) {
            if (in == null) return null;
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return dest;
        } catch (Exception e) {
            return null;
        }
    }

    private void handToMinecraft(Uri uri, String ext) {
        String mime = ext.equals("png") ? "image/png" : "application/octet-stream";
        Intent view = new Intent(Intent.ACTION_VIEW);
        view.setDataAndType(uri, mime);
        view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        String target = findKnownMinecraftPackage();
        if (target != null) view.setPackage(target);
        try {
            startActivity(Intent.createChooser(view, "Import into Minecraft"));
        } catch (Exception e) {
            toast("No compatible Minecraft app accepted this file. Try opening it from Downloads.");
        }
    }

    private String findKnownMinecraftPackage() {
        String[] known = {"com.mojang.minecraftpe", "com.mojang.minecraftpe.beta"};
        for (String p : known) {
            try {
                getPackageManager().getPackageInfo(p, 0);
                return p;
            } catch (Exception ignored) { }
        }
        return null;
    }

    private boolean isBedrockPack(String ext) {
        return ext.equals("mcpack") || ext.equals("mcaddon") || ext.equals("mcworld");
    }

    private void chooseMinecraftApp() {
        Intent query = new Intent(Intent.ACTION_MAIN, null);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> all = getPackageManager().queryIntentActivities(query, 0);
        ArrayList<ResolveInfo> candidates = new ArrayList<>();
        for (ResolveInfo ri : all) {
            String pkg = ri.activityInfo.packageName.toLowerCase(Locale.ROOT);
            String label = ri.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT);
            if (label.contains("minecraft") || label.contains("mcpe") || pkg.contains("minecraft") || pkg.contains("mclife")) {
                candidates.add(ri);
            }
        }
        if (candidates.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("No Bedrock app detected")
                    .setMessage("Install your Minecraft Bedrock APK first, then return here. NOVA can also list other launchable apps if your build uses a custom name.")
                    .setPositiveButton("Choose installed app", (d, w) -> chooseAnyLauncher(all))
                    .setNegativeButton("OK", null).show();
            return;
        }
        showAppChoices(candidates);
    }

    private void chooseAnyLauncher(List<ResolveInfo> apps) {
        if (apps == null || apps.isEmpty()) {
            toast("No launchable apps found.");
            return;
        }
        showAppChoices(apps);
    }

    private void showAppChoices(List<ResolveInfo> apps) {
        final ResolveInfo[] choices = apps.toArray(new ResolveInfo[0]);
        String[] labels = new String[choices.length];
        for (int i = 0; i < choices.length; i++) {
            labels[i] = choices[i].loadLabel(getPackageManager()).toString() + "\n" + choices[i].activityInfo.packageName;
        }
        new AlertDialog.Builder(this).setTitle("Choose game to launch").setItems(labels, (d, which) -> {
            ResolveInfo selected = choices[which];
            Intent launch = getPackageManager().getLaunchIntentForPackage(selected.activityInfo.packageName);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(launch); }
                catch (Exception e) { toast("That app could not be launched."); }
            }
        }).setNegativeButton("Cancel", null).show();
    }

    private void enableOverlay() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            try { startActivity(i); }
            catch (Exception e) { toast("Enable display-over-other-apps for NOVA in Settings."); }
            return;
        }
        try {
            Intent service = new Intent(this, OverlayService.class);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
            toast("Floating panel enabled. Launch your game now.");
        } catch (Exception e) {
            toast("Android blocked the floating panel service.");
        }
    }

    private String performanceSummary() {
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((android.app.ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
        StatFs fs = new StatFs(getFilesDir().getAbsolutePath());
        long free = fs.getAvailableBytes();
        return "Available system RAM: " + formatSize(mi.availMem) + "\nNOVA library storage used: " + formatSize(directorySize(libraryRoot)) +
                "\nDevice free storage: " + formatSize(free) + "\nLive Minecraft FPS is not exposed to ordinary launcher apps; this panel reports real device/storage information only.";
    }

    private long directorySize(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long n = 0; File[] children = f.listFiles();
        if (children != null) for (File child : children) n += directorySize(child);
        return n;
    }

    private String loaderSummary() {
        StringBuilder b = new StringBuilder();
        String[] exts = {"mcmod", "levimod", "so"};
        for (String ext : exts) {
            int count = countExtension(new File(libraryRoot, "mods"), ext);
            b.append(ext).append(": ").append(count).append(" file(s) stored; loader integration not verified\n");
        }
        b.append("NOVA detects file types but does not claim a loader is active unless a real compatible loader integration is added.");
        return b.toString();
    }

    private int countExtension(File dir, String ext) {
        File[] files = dir.listFiles(); int n = 0;
        if (files != null) for (File f : files) if (f.isFile() && extension(f.getName()).equals(ext)) n++;
        return n;
    }

    private void configureGithubRepo() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("owner/repository");
        input.setText(getSharedPreferences("updates", MODE_PRIVATE).getString("repo", ""));
        new AlertDialog.Builder(this).setTitle("GitHub update source")
                .setMessage("Enter your public GitHub repository, for example username/NOVA-MCBE.")
                .setView(input).setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE", (d, w) -> {
                    String repo = input.getText().toString().trim().replace("https://github.com/", "").replaceAll("/$", "");
                    if (!repo.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")) { toast("Enter owner/repository."); return; }
                    getSharedPreferences("updates", MODE_PRIVATE).edit().putString("repo", repo).apply();
                    toast("GitHub update source saved."); checkForUpdates();
                }).show();
    }

    private void checkForUpdates() {
        String repo = getSharedPreferences("updates", MODE_PRIVATE).getString("repo", "");
        if (repo.isEmpty()) { configureGithubRepo(); return; }
        Toast.makeText(this, "Checking GitHub Releases…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                URL url = new URL("https://api.github.com/repos/" + repo + "/releases/latest");
                c = (HttpURLConnection) url.openConnection();
                c.setRequestMethod("GET"); c.setConnectTimeout(10000); c.setReadTimeout(10000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "NOVA-MCBE-Android/" + APP_VERSION);
                if (c.getResponseCode() != 200) throw new IOException("GitHub returned HTTP " + c.getResponseCode());
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                try (InputStream in = c.getInputStream()) { byte[] buf = new byte[4096]; int n; while ((n=in.read(buf))!=-1) out.write(buf,0,n); }
                JSONObject release = new JSONObject(out.toString("UTF-8"));
                String tag = release.optString("tag_name", "").replaceFirst("^[vV]", "");
                String page = release.optString("html_url", "https://github.com/" + repo + "/releases");
                String notes = release.optString("body", "");
                String apkUrl = "";
                org.json.JSONArray assets = release.optJSONArray("assets");
                if (assets != null) for (int i=0;i<assets.length();i++) {
                    JSONObject a = assets.getJSONObject(i);
                    if (a.optString("name").toLowerCase(Locale.ROOT).endsWith(".apk")) { apkUrl = a.optString("browser_download_url"); break; }
                }
                final String latest = tag, releasePage = page, details = notes, download = apkUrl;
                mainHandler.post(() -> showUpdateResult(latest, releasePage, details, download));
            } catch (Exception e) {
                mainHandler.post(() -> new AlertDialog.Builder(this).setTitle("Update check failed")
                        .setMessage(e.getMessage() + "\nCheck that your GitHub repository is public and has a published Release.")
                        .setPositiveButton("OK", null).show());
            } finally { if (c != null) c.disconnect(); }
        }).start();
    }

    private void showUpdateResult(String latest, String page, String notes, String apk) {
        if (latest.isEmpty()) { toast("Latest GitHub release has no version tag."); return; }
        if (compareVersions(latest, APP_VERSION) <= 0) {
            new AlertDialog.Builder(this).setTitle("NOVA is up to date")
                    .setMessage("Installed: " + APP_VERSION + "\nLatest GitHub release: " + latest)
                    .setPositiveButton("OK", null).show();
            return;
        }
        AlertDialog.Builder dialog = new AlertDialog.Builder(this).setTitle("NOVA update available: " + latest)
                .setMessage("Installed: " + APP_VERSION + "\nLatest: " + latest + "\n\n" + notes)
                .setNegativeButton("LATER", null).setNeutralButton("RELEASE PAGE", (d,w) -> openUrl(page));
        if (!apk.isEmpty()) dialog.setPositiveButton("DOWNLOAD APK", (d,w) -> openUrl(apk));
        else dialog.setPositiveButton("VIEW RELEASE", (d,w) -> openUrl(page));
        dialog.show();
    }

    private int compareVersions(String a, String b) {
        String[] x=a.split("\\."), y=b.split("\\.");
        for(int i=0;i<Math.max(x.length,y.length);i++) {
            int p=i<x.length?parsePart(x[i]):0, q=i<y.length?parsePart(y[i]):0;
            if(p!=q) return Integer.compare(p,q);
        }
        return 0;
    }
    private int parsePart(String s) { try { return Integer.parseInt(s.replaceAll("[^0-9].*$", "")); } catch(Exception e) { return 0; } }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception e) { toast("No browser is available."); }
    }

    private int countFiles(String folder) {
        File dir = new File(libraryRoot, folder);
        File[] files = dir.listFiles();
        return files == null ? 0 : files.length;
    }

    private String getDisplayName(Uri uri) {
        String result = "imported_file";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) result = c.getString(idx);
            }
        } catch (Exception ignored) { }
        if (result == null || result.trim().isEmpty()) result = "imported_file";
        return result;
    }

    private String extension(String name) {
        if (name == null || !name.contains(".")) return "";
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String formatSize(long size) {
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", size / 1024.0);
        return String.format(Locale.ROOT, "%.1f MB", size / (1024.0 * 1024.0));
    }

    private TextView label(String text, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setIncludeFontPadding(false);
        return t;
    }

    private Button button(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(11);
        b.setTextColor(fg);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setAllCaps(false);
        b.setBackground(round(bg, 13));
        b.setPadding(dp(10), 0, dp(10), 0);
        return b;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}

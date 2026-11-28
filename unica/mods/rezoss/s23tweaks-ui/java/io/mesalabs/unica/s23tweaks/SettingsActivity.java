package io.mesalabs.unica.s23tweaks;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SettingsActivity extends Activity {
    private static final String SCRIPT = "/system/etc/s23-ultra-tweaks/tweaks.sh";
    private static final String[] IDS = {"airdrop", "wifi7", "battery", "features", "callrec", "india", "hotspot6g", "display", "logvideo", "vulkan", "colortone", "camextras", "tenbit", "cam24fps", "weather", "dual5g"};
    private static final String[] LABELS = {"AirDrop / Quick Share with Apple devices", "Wi-Fi 7 multi-link", "Battery health in Settings", "Extra One UI feature flags", "Call recording", "India carrier configuration", "6 GHz hotspot", "AOD wallpaper and brightness", "LOG video and LUTs", "Vulkan renderer", "Adaptive color tone", "Camera director view and horizontal lock", "Front camera 10-bit HDR", "24 fps video modes", "Lock-screen weather effect", "Dual 5G (DSDS)"};
    private static final String[] DETAILS = {"Uses the module’s S24 Wi-Fi driver and Mosey service; requires the matching firmware/kernel and supported Play services.", "Requires AirDrop and the module’s S24 supplicant. Actual MLO router negotiation is not confirmed by the module README.", "Adds the module’s reversible battery-auth view backed by the phone’s EFS values.", "Enables the module’s supported Settings and VoIP feature flags.", "Uses the module’s carrier-config change. India mode and call recording are mutually exclusive.", "Uses the module’s One UI 9 India carrier files. It is mutually exclusive with call recording.", "Offers 6 GHz tethering where the module and carrier/country policy allow it; WPA3 is required.", "Uses the module’s S23 AOD flags and brightness curve.", "Enables LOG capture and the module’s correction LUTs.", "Uses the module’s Vulkan renderer setting; a framework restart is needed.", "Enables Samsung’s existing Display controller and binds the module’s color-tone service.", "Enables the module’s camera features; horizontal lock is limited to ultrawide and about 20 degrees.", "Only available when the module’s camera-driver check passes.", "Only available for the supported Samsung Camera build and stock APK.", "Uses the module’s weather effect support and its small AICore compatibility stub if needed.", "Edits one modem policy file, with a backup and restore path. Requires dual-SIM DSDS."};
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Map<String, Switch> controls = new LinkedHashMap<>();
    private final Map<String, Boolean> available = new LinkedHashMap<>();
    private final Map<String, String> unavailableWhy = new LinkedHashMap<>();
    private LinearLayout content;
    private TextView status;
    private Button apply;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(20), dp(18), dp(20), dp(24));
        scroll.addView(content); setContentView(scroll);
        TextView title = new TextView(this); title.setText("S23 Ultra features"); title.setTextSize(24); title.setTypeface(null, Typeface.BOLD); content.addView(title);
        TextView intro = new TextView(this); intro.setText("These are the module’s documented stable features. Unavailable options stay disabled with the module’s reason. Applying restarts parts of Android and briefly drops Wi-Fi. Some deselected choices remain until reboot. Dual 5G changes a backed-up modem policy."); intro.setTextSize(14); intro.setPadding(0,dp(8),0,dp(12)); content.addView(intro);
        status = new TextView(this); status.setText("Checking this phone and firmware…"); content.addView(status);
        apply = new Button(this); apply.setText("Apply selected features"); apply.setEnabled(false); content.addView(apply);
        apply.setOnClickListener(v -> confirmApply());
        worker.execute(() -> loadProbe());
    }

    private void loadProbe() {
        try {
            JSONObject probe = new JSONObject(root("sh " + SCRIPT + " probe"));
            String picked = probe.optString("picked", "");
            boolean hasChoices = picked.trim().length() > 0;
            String sim = probe.optJSONObject("phone") == null ? "" : probe.optJSONObject("phone").optString("sim", "");
            String csc = probe.optJSONObject("phone") == null ? "" : probe.optJSONObject("phone").optString("csc", "");
            JSONArray tweaks = probe.getJSONArray("tweaks");
            for (int i=0;i<tweaks.length();i++) {
                JSONObject t=tweaks.getJSONObject(i); String id=t.getString("id");
                available.put(id,t.optBoolean("available")); unavailableWhy.put(id,t.optString("why", ""));
            }
            boolean indiaDefault = (sim.startsWith("404") || sim.startsWith("405")) && !"INS".equals(csc) && Boolean.TRUE.equals(available.get("india"));
            String defaults = "airdrop wifi7 battery features " + (indiaDefault ? "india" : "callrec") + " hotspot6g display logvideo vulkan colortone camextras tenbit cam24fps weather dual5g";
            String initial = hasChoices ? picked : availableOnly(defaults);
            runOnUiThread(() -> render(probe, initial));
        } catch (Exception e) { runOnUiThread(() -> { status.setText("Could not read module status. Root access and the embedded runtime are required.\n"+e.getMessage()); apply.setEnabled(false); }); }
    }

    private void render(JSONObject probe, String initial) {
        status.setText("Firmware " + probe.optJSONObject("phone").optString("firmware", "unknown") + " · Kernel " + probe.optJSONObject("phone").optString("kernel", "unknown") + "\nSaved: " + (initial.trim().isEmpty() ? "none" : initial));
        String[] group = {"Connectivity", "Battery and One UI", "Camera and display", "Other"};
        int[] starts = {0,2,7,14}; int[] ends={2,7,14,16};
        for(int g=0;g<group.length;g++) { TextView heading=new TextView(this); heading.setText(group[g]); heading.setTextSize(17); heading.setTypeface(null,Typeface.BOLD); heading.setPadding(0,dp(18),0,dp(4)); content.addView(heading);
            for(int i=starts[g];i<ends[g];i++) addSwitch(i, initial);
        }
        if(controls.containsKey("wifi7") && controls.get("wifi7").isChecked() && controls.containsKey("airdrop")) controls.get("airdrop").setChecked(true);
        apply.setEnabled(true);
    }

    private void addSwitch(int index, String initial) {
        String id=IDS[index]; Switch sw=new Switch(this); sw.setText(LABELS[index]); sw.setTextSize(16); sw.setPadding(0,dp(9),0,dp(2));
        boolean ok=Boolean.TRUE.equals(available.get(id)); sw.setEnabled(ok); boolean picked=contains(initial,id); if("callrec".equals(id) && Boolean.TRUE.equals(available.get("india")) && contains(initial,"india")) picked=false; sw.setChecked(ok && picked);
        TextView detail=new TextView(this); detail.setText(DETAILS[index] + (!ok ? "\nUnavailable: " + unavailableWhy.get(id) : "")); detail.setTextSize(12); detail.setPadding(0,0,0,dp(7));
        content.addView(sw); content.addView(detail); controls.put(id,sw);
        if ("callrec".equals(id)) sw.setOnCheckedChangeListener((b,on)->{ if(on && controls.containsKey("india")) controls.get("india").setChecked(false); });
        if ("india".equals(id)) sw.setOnCheckedChangeListener((b,on)->{ if(on && controls.containsKey("callrec")) controls.get("callrec").setChecked(false); });
        if ("airdrop".equals(id)) sw.setOnCheckedChangeListener((b,on)->{ if(!on && controls.containsKey("wifi7")) controls.get("wifi7").setChecked(false); });
        if ("wifi7".equals(id)) sw.setOnCheckedChangeListener((b,on)->{ if(on && controls.containsKey("airdrop")) controls.get("airdrop").setChecked(true); });
    }

    private void confirmApply() {
        List<String> selected=new ArrayList<>();
        for(String id:IDS) { Switch sw=controls.get(id); if(sw!=null && sw.isChecked()) selected.add(id); }
        if(selected.contains("wifi7") && !selected.contains("airdrop")) { controls.get("airdrop").setChecked(true); selected.add("airdrop"); }
        String choices=join(selected);
        if(choices.isEmpty()) { new AlertDialog.Builder(this).setTitle("Disable all module features?").setMessage("This restores reversible settings on the next apply; modem policy is restored by the module if Dual 5G was previously active.").setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->applyChoices(choices)).show(); return; }
        new AlertDialog.Builder(this).setTitle("Apply feature choices?").setMessage("The module will save these choices and apply its own implementation. Wi-Fi and Android may restart briefly. Continue?").setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->applyChoices(choices)).show();
    }

    private void applyChoices(String choices) {
        apply.setEnabled(false); apply.setText("Starting…");
        worker.execute(() -> {
            try {
                String shell;
                if (choices.isEmpty()) shell="mkdir -p /data/adb/s23tweaks; : > /data/adb/s23tweaks/choices; touch /data/adb/s23tweaks/autostart; /system/bin/nsenter -t 1 -m -- /system/bin/setsid /system/bin/sh "+SCRIPT+" apply '' </dev/null >/dev/null 2>&1 & echo 'apply started'";
                else shell="mkdir -p /data/adb/s23tweaks; printf '%s\\n' '"+choices+"' > /data/adb/s23tweaks/choices; touch /data/adb/s23tweaks/autostart; sh "+SCRIPT+" start '"+choices+"'";
                String result=root(shell);
                runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Module apply started").setMessage(result+"\nProgress: /data/adb/s23tweaks/tweaks.log").setPositiveButton("OK",(d,w)->finish()).show());
            } catch(Exception e) { runOnUiThread(()->{ apply.setEnabled(true); apply.setText("Apply selected features"); new AlertDialog.Builder(this).setTitle("Could not start module").setMessage(e.getMessage()).setPositiveButton("OK",null).show(); }); }
        });
    }

    private String root(String cmd) throws Exception {
        Process p=new ProcessBuilder("su","-c",cmd).redirectErrorStream(true).start();
        StringBuilder out=new StringBuilder(); try(BufferedReader r=new BufferedReader(new InputStreamReader(p.getInputStream()))) { String line; while((line=r.readLine())!=null) out.append(line).append('\n'); }
        if(!p.waitFor(20,java.util.concurrent.TimeUnit.SECONDS)) { p.destroyForcibly(); throw new Exception("Root command timed out"); }
        if(p.exitValue()!=0) throw new Exception(out.toString().trim()); return out.toString().trim();
    }
    private String availableOnly(String list) { List<String> out=new ArrayList<>(); for(String id:list.trim().split("\\s+")) if(Boolean.TRUE.equals(available.get(id))) out.add(id); return join(out); }
    private boolean contains(String list,String id) { for(String s:list.trim().split("\\s+")) if(id.equals(s)) return true; return false; }
    private String join(List<String> ids) { StringBuilder b=new StringBuilder(); for(String id:ids){ if(b.length()>0)b.append(' '); b.append(id);} return b.toString(); }
    private int dp(int value) { return (int)(value*getResources().getDisplayMetrics().density+0.5f); }
    @Override protected void onDestroy() { super.onDestroy(); worker.shutdownNow(); }
}

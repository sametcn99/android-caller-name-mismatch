package org.example.callerstudy;
import android.app.Activity;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract.*;
import android.widget.*;
import java.io.*;
import android.content.*;
import android.os.*;
import java.nio.file.*;
import org.json.*;
import java.security.MessageDigest;
import java.util.*;
public class Probe extends Activity {
  static final String READ = "android.permission.READ_CONTACTS";
  TextView tv;
  StringBuilder out = new StringBuilder("PROBE ");
  String stage = "start";
  public void onCreate(Bundle b) {
    super.onCreate(b);
    ScrollView sv = new ScrollView(this);
    tv = new TextView(this);
    tv.setPadding(36, 60, 36, 36);
    tv.setTextSize(16);
    sv.addView(tv);
    setContentView(sv);
    tv.setText("Checking contact matches...");
    if (checkSelfPermission(READ) != 0)
      requestPermissions(new String[] {READ}, 1);
    else if (("link".equals(op()) || "undo".equals(op())) && checkSelfPermission(WRITE) != 0)
      requestPermissions(new String[] {WRITE}, 1);
    else
      start();
  }
  public void onRequestPermissionsResult(int n, String[] p, int[] g) {
    super.onRequestPermissionsResult(n, p, g);
    if (checkSelfPermission(READ) == 0)
      start();
    else
      tv.setText("Read permission denied.");
  }
  void start() {
    new Thread(() -> {
      try {
        synchronized (Probe.class) {
          scan();
        }
      } catch (Exception e) {
        out.append(" error " + stage + " " + e.getClass().getSimpleName());
      }
      runOnUiThread(() -> tv.setText(out.toString()));
    }).start();
  }
  Cursor q(Uri uri, String cols, String where, String... args) {
    return getContentResolver().query(
        uri, cols.split(","), where, args.length == 0 ? null : args, null);
  }
  static String tr(String x) {
    if (x == null)
      return "";
    String n = x.replaceAll("[^0-9]", "");
    if (n.startsWith("0090"))
      n = n.substring(4);
    if (n.length() == 12 && n.startsWith("90"))
      n = n.substring(2);
    if (n.length() == 11 && n.startsWith("0"))
      n = n.substring(1);
    return n.matches("5[0-9]{9}") ? n : "";
  }
  static final String WRITE = "android.permission.WRITE_CONTACTS";
  String op() {
    String action = getIntent().getStringExtra("op");
    return action == null ? "audit" : action;
  }
  public static class Backup extends ContentProvider {
    public boolean onCreate() {
      return true;
    }
    public ParcelFileDescriptor openFile(Uri u, String mode) throws FileNotFoundException {
      if (Binder.getCallingUid() != 2000 || !"r".equals(mode))
        throw new SecurityException();
      return ParcelFileDescriptor.open(new File(getContext().getFilesDir(), "snapshot.json"),
          ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public String getType(Uri u) {
      return "application/json";
    }
    public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
      return null;
    }
    public Uri insert(Uri u, ContentValues v) {
      throw new SecurityException();
    }
    public int update(Uri u, ContentValues v, String s, String[] a) {
      throw new SecurityException();
    }
    public int delete(Uri u, String s, String[] a) {
      throw new SecurityException();
    }
  }
  static String hash(byte[] b) throws Exception {
    StringBuilder s = new StringBuilder();
    for (byte x : MessageDigest.getInstance("SHA-256").digest(b))
      s.append(String.format(Locale.ROOT, "%02x", x & 255));
    return s.toString();
  }
  void check(boolean ok, String why) {
    if (!ok)
      throw new IllegalStateException(stage = why);
  }
  JSONArray rows(Uri uri, String cols, String filter, String... args) throws Exception {
    JSONArray a = new JSONArray();
    try (Cursor c = q(uri, cols, filter, args)) {
      while (c.moveToNext()) {
        JSONObject o = new JSONObject();
        for (int i = 0; i < c.getColumnCount(); i++) {
          Object v = c.isNull(i)  ? JSONObject.NULL
              : c.getType(i) == 4 ? android.util.Base64.encodeToString(c.getBlob(i), 2)
                                  : c.getString(i);
          o.put(c.getColumnName(i), v);
        }
        a.put(o);
      }
    }
    return a;
  }
  String rawCols = "_id,account_type,account_name,contact_id,display_name,version,deleted,"
                   + "aggregation_mode,starred,sourceid";
  String dataCols =
      "_id,raw_contact_id,mimetype,is_primary,is_super_primary,data1,data2,data3,data4,data5,data6,"
      + "data7,data8,data9,data10,data11,data12,data13,data14,data15";
  JSONObject raw(String r) throws Exception {
    JSONArray a = rows(RawContacts.CONTENT_URI, rawCols, "_id=?", r);
    check(a.length() == 1 && a.getJSONObject(0).getInt("deleted") == 0, "inactive");
    return a.getJSONObject(0);
  }
  JSONArray rules(String w, String g) throws Exception {
    return rows(AggregationExceptions.CONTENT_URI, "raw_contact_id1,raw_contact_id2,type",
        "raw_contact_id1 IN (?,?) OR raw_contact_id2 IN (?,?)", w, g, w, g);
  }
  int prior(JSONArray a, String w, String g) throws Exception {
    int type = 0;
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      String x = o.getString("raw_contact_id1"), y = o.getString("raw_contact_id2");
      if ((x.equals(w) && y.equals(g)) || (x.equals(g) && y.equals(w)))
        type = o.getInt("type");
    }
    return type;
  }
  static final String M = "com.google.android.apps.tachyon";
  static final String G = "com.google", W = "com.whatsapp";
  String key(String n) throws Exception {
    if (n == null || !n.matches("[+0-9 ().-]+"))
      return "";
    String t = tr(n);
    if (n.trim().startsWith("+") && !n.trim().startsWith("+90"))
      t = "";
    if (!t.isEmpty())
      return "+90" + t;
    String v = android.telephony.PhoneNumberUtils.formatNumberToE164(n, "TR");
    return v == null ? "" : v;
  }
  Map<String, Set<String>> numbers() throws Exception {
    Map<String, Set<String>> z = new TreeMap<>();
    try (Cursor c = q(Data.CONTENT_URI, "raw_contact_id,data1", "mimetype=?",
             CommonDataKinds.Phone.CONTENT_ITEM_TYPE)) {
      while (c.moveToNext()) {
        String n = c.getString(1);
        if (n == null)
          continue;
        String k = key(n);
        if (!k.isEmpty())
          z.computeIfAbsent(k, e -> new TreeSet<>()).add(c.getString(0));
      }
    }
    return z;
  }
  JSONObject state(String w, String g, String k) throws Exception {
    JSONObject a = raw(w), b = raw(g);
    String x = a.getString("contact_id"), y = b.getString("contact_id");
    check(W.equals(a.getString("account_type")) && G.equals(b.getString("account_type"))
            && !x.equals(y),
        "sources");
    check(!b.optString("display_name", "").isEmpty(), "empty");
    JSONArray members =
        rows(RawContacts.CONTENT_URI, "_id,account_type,contact_id", "contact_id IN (?,?)", x, y);
    for (int i = 0; i < members.length(); i++) {
      JSONObject m = members.getJSONObject(i);
      String r = m.getString("_id");
      if (!r.equals(w) && !r.equals(g)) {
        if (M.equals(m.getString("account_type"))) {
          check(numbers().get(k).contains(r), "meet number");
        } else
          check(y.equals(m.getString("contact_id"))
                  && "org.telegram.messenger".equals(m.getString("account_type")),
              "member");
      }
    }
    JSONArray d = rows(Data.CONTENT_URI, "_id,raw_contact_id,data1,data4",
        "raw_contact_id IN (?,?) AND mimetype=?", w, g, CommonDataKinds.Phone.CONTENT_ITEM_TYPE);
    for (int i = 0; i < d.length(); i++) {
      JSONObject o = d.getJSONObject(i);
      if (w.equals(o.getString("raw_contact_id")))
        check(k.equals(key(o.getString("data1"))), "multi");
    }
    JSONArray rules = rules(w, g);
    check(rules.length() == 0, "existing rule");
    try (Cursor c = q(Contacts.CONTENT_URI, "display_name,name_raw_contact_id", "_id=?", y)) {
      check(c.moveToFirst() && g.equals(c.getString(1))
              && b.getString("display_name").equals(c.getString(0)),
          "title");
    }
    return new JSONObject()
        .put("wa", a)
        .put("google", b)
        .put("number", k)
        .put("members", members)
        .put("phones", d);
  }
  boolean valid(Set<String> rr, String w, String g) throws Exception {
    if (rr == null || w == null || g == null || !rr.contains(w) || !rr.contains(g))
      return false;
    String a = raw(w).getString("contact_id"), b = raw(g).getString("contact_id");
    for (String r : rr)
      if (!r.equals(w) && !r.equals(g)) {
        JSONObject o = raw(r);
        if (!M.equals(o.optString("account_type"))
            || !(a.equals(o.getString("contact_id")) || b.equals(o.getString("contact_id"))))
          return false;
      }
    return true;
  }
  // Count distinct lookup labels separately from card membership.
  JSONArray plan() throws Exception {
    JSONArray p = new JSONArray();
    Set<String> used = new HashSet<>();
    int multi = 0, diff = 0, skip = 0;
    for (Map.Entry<String, Set<String>> e : numbers().entrySet()) {
      if (e.getValue().size() < 2)
        continue;
      Set<String> cards = new HashSet<>();
      String w = null, g = null;
      for (String r : e.getValue()) {
        JSONObject a = raw(r);
        cards.add(a.getString("contact_id"));
        if (W.equals(a.optString("account_type")))
          w = r;
        if (G.equals(a.optString("account_type")))
          g = r;
      }
      if (cards.size() < 2)
        continue;
      multi++;
      Set<String> titles = new HashSet<>();
      try (
          Cursor c = q(Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(e.getKey())),
              "display_name", null)) {
        while (c.moveToNext()) titles.add(c.getString(0));
      }
      if (titles.size() < 2)
        continue;
      diff++;
      if (!valid(e.getValue(), w, g) || used.contains(g) || used.contains(w)) {
        skip++;
        continue;
      }
      try {
        p.put(state(w, g, e.getKey()));
        used.add(w);
        used.add(g);
      } catch (IllegalStateException ex) {
        out.append(" skip:" + stage);
        skip++;
      }
    }
    out.append(
        "\nmulti=" + multi + " diff=" + diff + " skipped=" + skip + " candidates=" + p.length());
    return p;
  }
  // Only this method writes to ContactsProvider. Both IDs refer to raw contacts.
  int set(String w, String g, int type) {
    ContentValues v = new ContentValues();
    v.put(AggregationExceptions.RAW_CONTACT_ID1, Long.valueOf(w));
    v.put(AggregationExceptions.RAW_CONTACT_ID2, Long.valueOf(g));
    v.put(AggregationExceptions.TYPE, type);
    return getContentResolver().update(AggregationExceptions.CONTENT_URI, v, null, null);
  }
  boolean verify(JSONObject item) throws Exception {
    JSONObject b = item.getJSONObject("google");
    String w = item.getJSONObject("wa").getString("_id"), g = b.getString("_id"),
           k = item.getString("number"), right = b.getString("display_name");
    String y = raw(g).getString("contact_id");
    if (!y.equals(raw(w).getString("contact_id")) || prior(rules(w, g), w, g) != 1)
      return false;
    JSONArray members = item.getJSONArray("members");
    for (int i = 0; i < members.length(); i++)
      if (!y.equals(raw(members.getJSONObject(i).getString("_id")).getString("contact_id")))
        return false;
    try (Cursor c = q(Contacts.CONTENT_URI, "display_name,name_raw_contact_id", "_id=?", y)) {
      if (!c.moveToFirst() || !g.equals(c.getString(1)) || !right.equals(c.getString(0)))
        return false;
    }
    for (String t : k.startsWith("+905") ? new String[] {k, "0" + k.substring(3), k.substring(3)}
                                         : new String[] {k}) {
      try (Cursor c = q(Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(t)),
               "contact_id,display_name", null)) {
        if (c.getCount() == 0)
          return false;
        while (c.moveToNext())
          if (!y.equals(c.getString(0)) || !right.equals(c.getString(1)))
            return false;
      }
    }
    return true;
  }
  void scan() throws Exception {
    if ("audit".equals(op())) {
      plan();
      out.append("\nEND");
      return;
    }
    check("org.example.callerstudy.repair".equals(getPackageName()), "repair build required");
    check(Arrays.asList("backup", "check", "link", "undo").contains(op()), "unknown operation");
    Path f = new File(getFilesDir(), "snapshot.json").toPath();
    // Never silently replace the snapshot that authorized a previous change.
    if ("backup".equals(op()) && !Files.exists(f)) {
      stage = "full";
      JSONObject all = new JSONObject()
                           .put("raw", rows(RawContacts.CONTENT_URI, rawCols, "deleted=0"))
                           .put("rules",
                               rows(AggregationExceptions.CONTENT_URI,
                                   "raw_contact_id1,raw_contact_id2,type", null))
                           .put("data", rows(Data.CONTENT_URI, dataCols, null))
                           .put("plan", plan());
      byte[] bytes = all.toString().getBytes("UTF-8");
      Files.write(f, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.SYNC);
      check(Arrays.equals(bytes, Files.readAllBytes(f)), "readback");
    }
    stage = "read";
    byte[] data = Files.readAllBytes(f);
    String digest = hash(data);
    out.append("\nbackup=" + digest);
    JSONArray p = new JSONObject(new String(data, "UTF-8")).getJSONArray("plan");
    out.append("\nplanned=" + p.length());
    boolean undo = "undo".equals(op());
    boolean apply = "link".equals(op()) || undo;
    int index = getIntent().getIntExtra("index", -1);
    if (apply)
      check(index >= 0 && index < p.length(), "choose one pair");
    if (apply)
      check(checkSelfPermission(WRITE) == 0 && digest.equals(getIntent().getStringExtra("digest")),
          "permission/digest");
    if (apply || "check".equals(op())) {
      int ok = 0;
      for (int i = 0; i < p.length(); i++) {
        if (apply && i != index)
          continue;
        stage = "pair" + i;
        JSONObject item = p.getJSONObject(i);
        String w = item.getJSONObject("wa").getString("_id"),
               g = item.getJSONObject("google").getString("_id"), k = item.getString("number");
        if (undo) {
          check(verify(item) && valid(numbers().get(k), w, g), "undo identity");
          for (String side : new String[] {"google", "wa"}) {
            JSONObject old = item.getJSONObject(side), now = raw(old.getString("_id"));
            for (String field :
                new String[] {"account_type", "account_name", "sourceid", "display_name"})
              check(Objects.equals(old.opt(field), now.opt(field)), "undo changed");
          }
          check(set(w, g, AggregationExceptions.TYPE_AUTOMATIC) == 1, "undo");
          check(prior(rules(w, g), w, g) == 0, "undo verification");
          out.append(" rule cleared");
          return;
        }
        if (verify(item)) {
          ok++;
          continue;
        }
        if (!apply) {
          out.append(" unmatched#" + i);
          continue;
        }
        check(valid(numbers().get(k), w, g), "number changed");
        check(state(w, g, k).toString().equals(item.toString()), "record changed");
        check(getIntent().getBooleanExtra("reviewed", false), "review required");
        check(set(w, g, AggregationExceptions.TYPE_KEEP_TOGETHER) == 1, "write");
        Thread.sleep(250);
        if (!verify(item)) {
          Thread.sleep(750);
          if (!verify(item)) {
            out.append(
                " stopped#" + i + " restore=" + set(w, g, AggregationExceptions.TYPE_AUTOMATIC));
            break;
          }
        }
        ok++;
      }
      out.append("\nverified=" + ok);
      plan();
      int total = 0, good = 0;
      JSONArray all =
          rows(AggregationExceptions.CONTENT_URI, "raw_contact_id1,raw_contact_id2,type", "type=1");
      for (int i = 0; i < all.length(); i++) {
        JSONObject rule = all.getJSONObject(i);
        String a = rule.getString("raw_contact_id1"), b = rule.getString("raw_contact_id2");
        if (G.equals(raw(a).optString("account_type"))) {
          String t = a;
          a = b;
          b = t;
        }
        if (!W.equals(raw(a).optString("account_type"))
            || !G.equals(raw(b).optString("account_type")))
          continue;
        total++;
        String id = raw(b).getString("contact_id"), title = raw(b).getString("display_name");
        boolean titleOK = id.equals(raw(a).getString("contact_id"));
        try (Cursor c = q(Contacts.CONTENT_URI, "display_name,name_raw_contact_id", "_id=?", id)) {
          titleOK = titleOK && c.moveToFirst() && title.equals(c.getString(0))
              && b.equals(c.getString(1));
        }
        if (titleOK)
          good++;
      }
      out.append("\nallRules=" + total + " googleOK=" + good);
    }
    out.append("\nEND");
  }
}

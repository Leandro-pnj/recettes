package com.leandro.recettes;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.text.Html;
import android.widget.Toast;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class TikTok {
    static final class Video {
        String link = "";
        String caption = "";
        String creator = "";
        String image = "";
        boolean ok;
        String error = "";
    }

    private static final Pattern LINK = Pattern.compile(
            "(?:https?://)?(?:[a-z0-9\\-]+\\.)*tiktok\\.com/[^\\s\"'<>]*", Pattern.CASE_INSENSITIVE);

    /** Trouve un lien TikTok dans le texte colle. Renvoie null s'il n'y en a pas. */
    static String extractLink(String text) {
        Matcher m = LINK.matcher(text);
        while (m.find()) {
            // "pastiktok.com" ne doit pas passer
            if (m.start() > 0 && (Character.isLetterOrDigit(text.charAt(m.start() - 1))
                    || text.charAt(m.start() - 1) == '.' || text.charAt(m.start() - 1) == '-')) continue;
            String link = m.group();
            if (link.toLowerCase().startsWith("http://")) link = link.substring(7);
            else if (link.toLowerCase().startsWith("https://")) link = link.substring(8);
            return "https://" + link;
        }
        return null;
    }

    private static boolean isTikTok(String url) {
        String host = Uri.parse(url).getHost();
        return host != null && (host.equals("tiktok.com") || host.endsWith(".tiktok.com"));
    }

    private static String withoutQuery(String url) {
        int q = url.indexOf('?');
        return q > 0 ? url.substring(0, q) : url;
    }

    /** Suit les liens courts (vm.tiktok.com) jusqu'a l'adresse complete. */
    private static String resolve(Context c, String link) {
        String current = link;
        for (int i = 0; i < 6; i++) {
            if (current.contains("/video/") || current.contains("/photo/")) break;
            try {
                HttpURLConnection h = Net.open(c, current, false);
                int code = h.getResponseCode();
                String next = h.getHeaderField("Location");
                h.disconnect();
                if (code < 300 || code >= 400 || next == null) break;
                next = new URL(new URL(current), next).toString();
                if (!isTikTok(next) || next.contains("/login")) break;
                current = next;
            } catch (Exception e) {
                break;
            }
        }
        return current.contains("/video/") || current.contains("/photo/") ? withoutQuery(current) : current;
    }

    /** A appeler hors de l'ecran principal (connexion Internet). */
    static Video fetch(Context c, String link) {
        Video v = new Video();
        v.link = resolve(c, link);
        // 1) methode officielle oEmbed
        try {
            String url = v.link.replace("/photo/", "/video/");
            JSONObject o = new JSONObject(Net.text(c, "https://www.tiktok.com/oembed?url="
                    + URLEncoder.encode(url, "UTF-8")));
            v.caption = o.optString("title", "");
            v.creator = o.optString("author_unique_id", o.optString("author_name", ""));
            v.image = o.optString("thumbnail_url", "");
            v.ok = v.caption.length() > 0 || v.image.length() > 0;
        } catch (Exception e) {
            v.error = String.valueOf(e.getMessage());
        }
        // 2) secours : lire la page de la video
        if (!v.ok) {
            try {
                String page = Net.text(c, v.link);
                v.caption = jsonString(page, "desc");
                if (v.caption.length() == 0) v.caption = meta(page, "og:description");
                if (v.caption.length() == 0) v.caption = meta(page, "og:title");
                v.image = meta(page, "og:image");
                v.ok = v.caption.length() > 0 || v.image.length() > 0;
            } catch (Exception e) {
                v.error = String.valueOf(e.getMessage());
            }
        }
        if (v.creator.length() == 0) {
            Matcher m = Pattern.compile("/@([^/?]+)").matcher(v.link);
            if (m.find()) v.creator = m.group(1);
        }
        return v;
    }

    private static String meta(String page, String name) {
        Matcher tag = Pattern.compile("<meta[^>]*(?:property|name)=\"" + name + "\"[^>]*>",
                Pattern.CASE_INSENSITIVE).matcher(page);
        if (!tag.find()) return "";
        Matcher value = Pattern.compile("content=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE).matcher(tag.group());
        if (!value.find()) return "";
        return Html.fromHtml(value.group(1).replace("\n", "<br>")).toString().trim();
    }

    private static String jsonString(String page, String key) {
        Matcher m = Pattern.compile("\"" + key + "\":(\"(?:[^\"\\\\]++|\\\\.)*+\")").matcher(page);
        if (!m.find()) return "";
        try {
            return String.valueOf(new JSONTokener(m.group(1)).nextValue());
        } catch (Throwable e) {
            return "";
        }
    }

    /** Garde une copie de la photo (les miniatures TikTok expirent). */
    static String downloadImage(Context c, String url) {
        if (url == null || !url.startsWith("http")) return "";
        File tmp = new File(c.getCacheDir(), "telechargement");
        try {
            HttpURLConnection h = Net.open(c, url, true);
            h.setRequestProperty("Accept", "image/jpeg,image/png,image/webp");
            try {
                if (h.getResponseCode() != 200) return "";
                InputStream in = h.getInputStream();
                OutputStream out = new FileOutputStream(tmp);
                try {
                    Io.copy(in, out, 8 * 1024 * 1024);
                } finally {
                    out.close();
                    in.close();
                }
            } finally {
                h.disconnect();
            }
            String name = Images.importFile(c, tmp);
            return name == null ? "" : name;
        } catch (Exception e) {
            return "";
        } finally {
            tmp.delete();
        }
    }

    /** Ouvre la video : appli TikTok si presente, sinon navigateur. */
    static void open(final Activity a, final String link) {
        Uri uri = Uri.parse(link);
        String[] apps = {"com.zhiliaoapp.musically", "com.zhiliaoapp.musically.go", "com.ss.android.ugc.trill"};
        for (String app : apps) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, uri);
                i.setPackage(app);
                a.startActivity(i);
                return;
            } catch (Exception e) {
                // appli absente
            }
        }
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            new AlertDialog.Builder(a)
                    .setTitle("Impossible d'ouvrir la vidéo")
                    .setMessage("Aucune application de la tablette ne peut ouvrir ce lien.\n\n" + link)
                    .setPositiveButton("Copier le lien", new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface d, int which) {
                            Ui.copy(a, link);
                            Toast.makeText(a, "Lien copié", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Fermer", null)
                    .show();
        }
    }
}

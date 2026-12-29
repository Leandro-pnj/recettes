package com.leandro.recettes;

import android.content.Context;
import android.graphics.Path;
import android.util.Xml;

import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Charge les illustrations de cuisine rangees dans les fichiers JSON du dossier
 * assets/icones. Les bibliotheques utilisees sont Tabler Icons, Phosphor Icons,
 * Material Symbols et Game Icons (voir LICENSE-icones.txt).
 */
final class IconStore {
    static final class Layer {
        final Path path;
        final boolean fill;
        final float strokeWidth;
        final int alpha;

        Layer(Path path, boolean fill, float strokeWidth, int alpha) {
            this.path = path;
            this.fill = fill;
            this.strokeWidth = strokeWidth;
            this.alpha = alpha;
        }
    }

    static final class Icon {
        final float width;
        final float height;
        final Layer[] layers;

        Icon(float width, float height, List<Layer> layers) {
            this.width = width;
            this.height = height;
            this.layers = layers.toArray(new Layer[layers.size()]);
        }
    }

    private static final class Raw {
        final String body;
        final float width;
        final float height;

        Raw(String body, float width, float height) {
            this.body = body;
            this.width = width;
            this.height = height;
        }
    }

    private static final class Style {
        String fill = "currentColor";
        String stroke = "none";
        String fillRule = "";
        float strokeWidth = 1f;
        float opacity = 1f;

        Style copy() {
            Style s = new Style();
            s.fill = fill;
            s.stroke = stroke;
            s.fillRule = fillRule;
            s.strokeWidth = strokeWidth;
            s.opacity = opacity;
            return s;
        }
    }

    private static final Map<String, Map<String, Raw>> LIBS = new HashMap<String, Map<String, Raw>>();
    private static final Map<String, Icon> CACHE = new HashMap<String, Icon>();

    private IconStore() {
    }

    static Icon get(Context context, String id) {
        if (context == null || id == null) return null;
        Icon cached = CACHE.get(id);
        if (cached != null) return cached;
        int sep = id.indexOf(':');
        if (sep <= 0 || sep >= id.length() - 1) return null;
        String prefix = id.substring(0, sep);
        String name = id.substring(sep + 1);
        Map<String, Raw> lib = library(context, prefix);
        Raw raw = lib == null ? null : lib.get(name);
        if (raw == null) return null;
        Icon icon = parseIcon(raw);
        CACHE.put(id, icon);
        return icon;
    }

    private static Map<String, Raw> library(Context context, String prefix) {
        if (LIBS.containsKey(prefix)) return LIBS.get(prefix);
        Map<String, Raw> map = new HashMap<String, Raw>();
        LIBS.put(prefix, map);
        InputStream in = null;
        try {
            in = context.getApplicationContext().getAssets().open("icones/" + prefix + ".json");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            String text = new String(out.toByteArray(), Charset.forName("UTF-8"));
            JSONObject root = new JSONObject(text);
            float defaultW = (float) root.optDouble("width", 24);
            float defaultH = (float) root.optDouble("height", 24);
            JSONObject icons = root.optJSONObject("icons");
            if (icons == null) return map;
            Iterator<String> keys = icons.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                JSONObject item = icons.optJSONObject(name);
                if (item == null) continue;
                String body = item.optString("body", "");
                if (body.length() == 0) continue;
                float w = (float) item.optDouble("width", defaultW);
                float h = (float) item.optDouble("height", defaultH);
                map.put(name, new Raw(body, w, h));
            }
        } catch (Exception e) {
            // Un fichier absent ou illisible laisse simplement la liste vide.
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) {
                }
            }
        }
        return map;
    }

    private static Icon parseIcon(Raw raw) {
        List<Layer> layers = new ArrayList<Layer>();
        ArrayList<Style> saved = new ArrayList<Style>();
        Style current = new Style();
        try {
            XmlPullParser xp = Xml.newPullParser();
            xp.setInput(new StringReader("<svg>" + raw.body + "</svg>"));
            int event = xp.getEventType();
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG) {
                    String tag = xp.getName();
                    Style style = current.copy();
                    apply(style, "fill", xp.getAttributeValue(null, "fill"));
                    apply(style, "stroke", xp.getAttributeValue(null, "stroke"));
                    apply(style, "fill-rule", xp.getAttributeValue(null, "fill-rule"));
                    apply(style, "stroke-width", xp.getAttributeValue(null, "stroke-width"));
                    apply(style, "opacity", xp.getAttributeValue(null, "opacity"));
                    if ("g".equals(tag)) {
                        saved.add(current);
                        current = style;
                    } else if ("path".equals(tag)) {
                        String d = xp.getAttributeValue(null, "d");
                        if (d != null && d.length() > 0) {
                            Path path = new Path();
                            SvgPath.parse(d, path);
                            if ("evenodd".equals(style.fillRule)) path.setFillType(Path.FillType.EVEN_ODD);
                            boolean fill = style.fill != null && !"none".equals(style.fill);
                            boolean stroke = style.stroke != null && !"none".equals(style.stroke);
                            int alpha = Math.max(0, Math.min(255, Math.round(style.opacity * 255f)));
                            if (fill) layers.add(new Layer(path, true, style.strokeWidth, alpha));
                            if (stroke) layers.add(new Layer(path, false, style.strokeWidth, alpha));
                        }
                    }
                } else if (event == XmlPullParser.END_TAG) {
                    if ("g".equals(xp.getName()) && !saved.isEmpty()) {
                        current = saved.remove(saved.size() - 1);
                    }
                }
                event = xp.next();
            }
        } catch (Exception e) {
            // On garde les traces deja lues.
        }
        return new Icon(raw.width, raw.height, layers);
    }

    private static void apply(Style style, String name, String value) {
        if (value == null || value.length() == 0) return;
        if ("fill".equals(name)) style.fill = value;
        else if ("stroke".equals(name)) style.stroke = value;
        else if ("fill-rule".equals(name)) style.fillRule = value;
        else if ("stroke-width".equals(name)) {
            try {
                style.strokeWidth = Float.parseFloat(value);
            } catch (Exception ignored) {
            }
        } else if ("opacity".equals(name)) {
            try {
                style.opacity *= Float.parseFloat(value);
            } catch (Exception ignored) {
            }
        }
    }
}

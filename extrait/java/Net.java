package com.leandro.recettes;

import android.content.Context;

import org.conscrypt.Conscrypt;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyStore;
import java.security.Provider;
import java.security.Security;
import java.security.cert.CertificateFactory;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

/**
 * Android 4.4 ne sait plus parler aux sites recents : on ajoute le TLS moderne
 * (Conscrypt) et une liste a jour des certificats (assets/cacert.pem).
 */
final class Net {
    static final String AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/130.0 Safari/537.36";
    private static SSLSocketFactory factory;

    private static synchronized SSLSocketFactory factory(Context c) throws Exception {
        if (factory == null) {
            Provider provider = Conscrypt.newProvider();
            Security.insertProviderAt(provider, 1);

            KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
            store.load(null, null);
            CertificateFactory certificates = CertificateFactory.getInstance("X.509");
            InputStream in = c.getAssets().open("cacert.pem");
            String pem;
            try {
                pem = new String(Io.bytes(in, 2 * 1024 * 1024), "US-ASCII");
            } finally {
                in.close();
            }
            int count = 0;
            for (String block : pem.split("-----END CERTIFICATE-----")) {
                int start = block.indexOf("-----BEGIN CERTIFICATE-----");
                if (start < 0) continue;
                String one = block.substring(start) + "-----END CERTIFICATE-----\n";
                try {
                    store.setCertificateEntry("ca" + count++,
                            certificates.generateCertificate(new ByteArrayInputStream(one.getBytes("US-ASCII"))));
                } catch (Exception e) {
                    // certificat non reconnu par cette vieille tablette : on passe
                }
            }
            TrustManagerFactory trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trust.init(store);
            SSLContext context = SSLContext.getInstance("TLS", provider);
            context.init(null, trust.getTrustManagers(), null);
            factory = context.getSocketFactory();
        }
        return factory;
    }

    static HttpURLConnection open(Context c, String url, boolean follow) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        if (h instanceof HttpsURLConnection) ((HttpsURLConnection) h).setSSLSocketFactory(factory(c));
        h.setConnectTimeout(15000);
        h.setReadTimeout(20000);
        h.setInstanceFollowRedirects(follow);
        h.setRequestProperty("User-Agent", AGENT);
        h.setRequestProperty("Accept-Language", "fr-FR,fr;q=0.9");
        return h;
    }

    static String text(Context c, String url) throws Exception {
        HttpURLConnection h = open(c, url, true);
        try {
            if (h.getResponseCode() != 200) throw new IOException("Réponse " + h.getResponseCode());
            InputStream in = h.getInputStream();
            try {
                return new String(Io.bytes(in, 3 * 1024 * 1024), "UTF-8");
            } finally {
                in.close();
            }
        } finally {
            h.disconnect();
        }
    }
}

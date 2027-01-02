package dev.local.jarvis;

import java.net.*;
import java.io.*;
import javax.net.ssl.HttpsURLConnection;
import java.security.cert.Certificate;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Offline transport test. The URL handler is installed only in this test JVM. */
public final class ChatTest {
    private static Fake transport;
    static final class Fake extends HttpsURLConnection {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        Fake(URL url) { super(url); }
        public String getCipherSuite() { return null; }
        public Certificate[] getServerCertificates() { return null; }
        public Certificate[] getLocalCertificates() { return null; }
        public void disconnect() {}
        public void connect() {}
        public boolean usingProxy() { return false; }
        public OutputStream getOutputStream() { return body; }
        public int getResponseCode() { return 200; }
        public InputStream getInputStream() {
            JSONObject response = new JSONObject().put("choices",new JSONArray().put(new JSONObject()
                .put("message",new JSONObject().put("content","नमस्ते"))));
            return new ByteArrayInputStream(response.toString().getBytes(StandardCharsets.UTF_8));
        }
    }
    public static void main(String[] args) throws Exception {
        URL.setURLStreamHandlerFactory(protocol -> new URLStreamHandler() {
            protected URLConnection openConnection(URL url) {
                return transport = new Fake(url);
            }
        });
        Chat chat = new Chat(Chat.Provider.OPENAI,"sk-test-only-secret");
        for (int n=0;n<7;n++) {
            if (!"नमस्ते".equals(chat.ask("Question "+n,true))) throw new AssertionError("response");
            String raw = transport.body.toString("UTF-8");
            JSONArray messages = new JSONObject(raw).getJSONArray("messages");
            if (messages.length()!=2+Math.min(8,n*2) || raw.contains("test-only-secret")
                    || !transport.getURL().toString().equals("https://api.openai.com/v1/chat/completions")
                    || transport.getInstanceFollowRedirects()
                    || !transport.getRequestProperty("Authorization").equals("Bearer sk-test-only-secret"))
                throw new AssertionError("request");
        }
        chat.close();
        try { chat.ask("should not send",false); throw new AssertionError("closed session"); }
        catch (IOException expected) { if (transport.body.size()!=0) throw new AssertionError("sent after closing"); }
        System.out.println("PASS chat transport, history limit, key separation and session close");
    }
}

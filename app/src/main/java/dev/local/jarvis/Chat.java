package dev.local.jarvis;

import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/** A foreground-only text conversation. No tools, contacts, audio or credentials in prompts. */
final class Chat {
    private final String key;
    private final List<JSONObject> history = new ArrayList<>();
    private volatile boolean closed;
    private volatile HttpsURLConnection active;
    boolean busy;
    Chat(String key) { this.key = key; }
    void close() {
        closed = true;
        HttpsURLConnection c = active;
        if (c != null) new Thread(c::disconnect).start();
    }
    private JSONObject message(String role,String text) throws JSONException {
        return new JSONObject().put("role",role).put("content",text);
    }
    String ask(String question, boolean hi) throws Exception {
        JSONArray messages = new JSONArray().put(message("system",
            "You are Jarvis, a warm, composed personal voice assistant with dry wit. Give concise spoken answers in "
            + (hi ? "natural conversational Hinglish. Mix Hindi and English within sentences like a bilingual friend in India. Use Devanagari for Hindi and Latin letters for English. Understand English loanwords transcribed phonetically in Devanagari" : "English") + ". You cannot perform device actions. Never claim to have performed any. Avoid markdown."));
        for (JSONObject item : history) messages.put(item);
        JSONObject q = message("user",question);
        messages.put(q);
        JSONObject body = new JSONObject().put("model","gpt-4.1-mini").put("messages",messages).put("max_completion_tokens",240);
        HttpsURLConnection c = (HttpsURLConnection)new URL("https://api.openai.com/v1/chat/completions").openConnection();
        active = c;
        try {
            if (closed) throw new IOException();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(10000);
            c.setReadTimeout(25000);
            c.setDoOutput(true);
            c.setRequestMethod("POST");
            c.setRequestProperty("Authorization","Bearer "+key);
            c.setRequestProperty("Content-Type","application/json");
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (c.getResponseCode()!=200) throw new IOException();
            StringBuilder reply = new StringBuilder();
            try (BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
                String line;
                while ((line=reader.readLine())!=null) reply.append(line);
            }
            String answer = new JSONObject(reply.toString()).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim();
            if (answer.isEmpty()) throw new IOException();
            history.add(q);
            history.add(message("assistant",answer));
            while (history.size()>8) history.remove(0);
            return answer;
        } finally { active=null; c.disconnect(); }
    }
}

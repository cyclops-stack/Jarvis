package dev.local.jarvis;

import org.json.*;
import java.util.Objects;

/** Choose one turn from the same local audio. Never interpret a dictated message as a command. */
final class Bilingual {
    final String text;
    final double score;
    final Command command;

    Bilingual(JSONObject result,boolean stripWake) {
        String spoken=result.optString("text","").trim();
        text=stripWake ? spoken.replaceFirst("^(?:(?:hey|hi|hello|okay|ok|हे|हेलो) )?(?:jarvis|जार्विस|जारविस|जर्विस|जार्वीस)(?: |$)","") : spoken;
        JSONArray words=result.optJSONArray("result");
        double sum=0;
        int n=words==null?0:words.length();
        for (int i=0;i<n;i++) {
            JSONObject word=words.optJSONObject(i);
            if (word!=null) sum+=word.optDouble("conf",0);
        }
        score=n==0 ? 0 : sum/n;
        command=text.isEmpty()?null:Command.fromRequest(text);
    }

    boolean action() {
        return command!=null && command.kind!=Command.Kind.UNKNOWN && command.kind!=Command.Kind.TALK;
    }

    static boolean mixed(String s) {
        return Conversation.hindi(s) || s.matches(".*\\b(karo|kholo|batao|kitni|hai|paanch|chalao|lagao|kaise|chalu|kar do)\\b.*");
    }

    static String choose(Bilingual en,Bilingual hi,boolean plain) {
        if (en.text.isEmpty()) return hi.text;
        if (hi.text.isEmpty()) return en.text;
        if (!plain) {
            boolean a=en.action(), b=hi.action();
            if (a && b && (en.command.kind!=hi.command.kind || !Objects.equals(en.command.target,hi.command.target)
                    || en.command.seconds!=hi.command.seconds)) {
                // Don't choose between contradictory switches, recipients or lock actions.
                return "[unk]";
            }
            if (a || b) {
                if (en.text.matches(".*\\b(don't|not|never|cancel that)\\b.*") || hi.text.matches(".*(नहीं|नही|मत ).*"))
                    return "[unk]";
                if (b && !a) return hi.text;
                return en.text;
            }
            if (Conversation.local(hi.text,true)!=null) return hi.text;
            if (Conversation.local(en.text,false)!=null) return en.text;
        }
        String norm=Hinglish.normalize(hi.text);
        boolean markers=norm.matches(".*\\b(karo|batao|kholo|hai|kitni|kaise|mujhe|bata|ka|ki|aap|ko|kya|ho|chalao)\\b.*");
        double hindiScore=hi.score+(markers?0.12:0);
        double englishScore=en.score+(en.text.matches("^(who|why|how|where|when|what|can you|please|tell me) .*")?0.10:0);
        return hindiScore>englishScore?hi.text:en.text;
    }
}

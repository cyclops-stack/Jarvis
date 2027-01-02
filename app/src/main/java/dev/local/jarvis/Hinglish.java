package dev.local.jarvis;

import java.util.*;
import java.util.regex.*;

/** Normalize common Hindi ASR spellings and Roman Hindi without changing the chat transcript. */
final class Hinglish {
    static final String[] HINTS = {
        "[unk]",
        "वाई फाई ऑन करो",
        "वाईफाई बंद करो",
        "ब्लूटूथ ऑन करो",
        "ब्लूटूथ ऑफ करो",
        "टाइम बताओ",
        "अभी टाइम क्या है",
        "टाइम बता दो",
        "बैटरी कितनी है",
        "बैटरी का लेवल बताओ",
        "फ्लैश लाइट ऑन कर दो",
        "फ्लैश लाइट ऑफ कर दो",
        "लाइट ऑन करो",
        "लाइट ऑफ करो",
        "टॉर्च ऑन करो",
        "टॉर्च ऑफ करो",
        "फोन लॉक करो",
        "फोन अनलॉक करो",
        "म्यूजिक चलाओ",
        "म्यूजिक बंद करो",
        "वॉल्यूम कम करो",
        "वॉल्यूम बढ़ाओ",
        "कैमरा खोलो",
        "कैसे हो",
        "समय बताओ",
        "नमस्ते",
        "आप कैसे हैं",
        "मत करो",
        "नहीं"
    };
    private static final Map<String,String> words = new HashMap<>();
    static {
        String[] vocabulary = {
            "wifi वाईफाई वाइफाइ वाईफ़ाई वाईफाइ", "bluetooth ब्लूटूथ ब्लूटुथ", "hotspot हॉटस्पॉट",
            "data डेटा डाटा", "mobile मोबाइल", "location लोकेशन", "mode मोड", "airplane एयरप्लेन",
            "charging चार्जिंग", "status स्टेटस", "check चेक", "alarm अलार्म", "alarms अलार्म्स",
            "mute म्यूट", "unmute अनम्यूट", "call कॉल", "chat चैट", "message मैसेज मेसेज",
            "ko को", "pe पे पर par", "mom मॉम मम्मी", "dad डैड पापा", "alex एलेक्स", "bhai भाई",
            "gmail जीमेल", "chrome क्रोम", "instagram इंस्टाग्राम", "calculator कैलकुलेटर", "contacts कॉन्टैक्ट्स",
            "calendar कैलेंडर", "gallery गैलरी", "photos फोटोज", "files फाइल्स", "browser ब्राउज़र",
            "time टाइम टाईम", "abhi अभी", "kya क्या", "hai है हैं hain", "batao बताओ", "bata बता",
            "do दो", "kar कर kr", "karo करो kro", "khol खोल", "kholo खोलो", "chala चला", "chalao चलाओ",
            "light लाइट लाईट", "flash फ्लैश फ्लेश फ़्लैश", "flashlight फ्लैशलाइट", "torch टॉर्च टार्च",
            "on ऑन", "off ऑफ ऑफ़", "band बंद बन्द bandh", "chalu चालू चालु", "battery बैटरी", "level लेवल",
            "kitni कितनी", "bache बचे", "bachi बची", "ka का", "ki की", "mera मेरा", "mere मेरे", "mujhe मुझे",
            "phone फोन फ़ोन", "screen स्क्रीन", "lock लॉक", "unlock अनलॉक", "camera कैमरा", "open ओपन",
            "settings सेटिंग सेटिंग्स", "youtube यूट्यूब", "whatsapp व्हाट्सएप व्हाट्सऐप वाट्सएप व्हाट्सअप वाट्सऐप", "maps मैप्स",
            "volume वॉल्यूम वाल्यूम", "kam कम", "badhao बढ़ाओ बढाओ badhaao", "badha बढ़ा बढा",
            "music म्यूजिक म्यूज़िक", "play प्ले", "pause पॉज पॉज़", "song सॉन्ग", "next नेक्स्ट",
            "previous प्रीवियस", "timer टाइमर", "minute मिनट minutes", "second सेकंड सेकेंड seconds",
            "lagao लगाओ", "laga लगा", "set सेट", "cancel कैंसल", "please प्लीज प्लीज़", "zara जरा ज़रा",
            "ek एक one", "teen तीन three", "chaar चार char four", "paanch पांच पाँच paanch panch five",
            "das दस ten", "kaise कैसे", "ho हो", "aap आप", "tum तुम", "joke जोक", "sunao सुनाओ",
            "hello हेलो हैलो", "thanks थैंक्स", "naam नाम", "tumhara तुम्हारा", "aaj आज", "date डेट"
        };
        for (String row : vocabulary) {
            String[] aliases=row.split(" ");
            for (String alias : aliases) words.put(alias,aliases[0]);
        }
    }

    static String normalize(String raw) {
        String[] parts=raw.toLowerCase(Locale.ROOT).replaceAll("[।?!,.]+"," ").trim().split("\\s+");
        for (int i=0;i<parts.length;i++) parts[i]=words.getOrDefault(parts[i],parts[i]);
        return String.join(" ",parts).replaceFirst("^(please |zara |mujhe )","").replaceFirst(" please$","")
            .replaceFirst("^mera ","").replace("flash light","flashlight").replace("kar do","karo")
            .replace("khol do","kholo").replace("bata do","batao").replace("laga do","lagao")
            .replace("वाई फाई","wifi").replace("वाई फ़ाई","wifi").replace("wi fi","wifi")
            .replace("ब्लू टूथ","bluetooth").replace("blue tooth","bluetooth")
            .replace("व्हाट्स एप","whatsapp").replace("व्हाट्स ऐप","whatsapp")
            .replace("chala do","chalao").replace("badha do","badhao");
    }

    static String action(String text) {
        String s=normalize(text);
        Matcher radio=Pattern.compile("(wifi|bluetooth|hotspot|mobile data|location|airplane mode) (on|chalu|off|band)(?: karo)?").matcher(s);
        if (radio.matches()) return radio.group(1)+(radio.group(2).matches("on|chalu")?" on":" off");
        if (s.matches("(wifi|bluetooth|hotspot|location|mobile data|airplane mode) (settings )?(kholo|open karo)"))
            return s.replaceFirst(" (settings )?(kholo|open karo)$","");
        if (s.matches("(calculator|contacts|calendar|gallery|photos|files|browser|gmail|chrome|instagram|alarms|alarm) (kholo|open karo)"))
            return "open "+s.split(" ")[0].replaceFirst("^alarm$","alarms");
        if (s.matches("(phone )?charging (status batao|check karo|hai)")) return "charging status";
        if (s.matches("(volume |music )?(mute|unmute) karo")) return s.contains("unmute")?"unmute":"mute";
        if (s.matches("(phone |screen )?unlock (karo|karna)")) return "unlock phone";
        if (s.matches("(phone |screen )?lock karo")) return "lock phone";
        Matcher person=Pattern.compile("([a-z]{1,16}(?: [a-z]{1,16})?) ko (whatsapp|call)(?: pe message)? karo").matcher(s);
        if (person.matches()) return person.group(2)+" "+person.group(1);
        Matcher wa=Pattern.compile("whatsapp (?:pe )?([a-z]{1,16}(?: [a-z]{1,16})?) ko (?:message|chat) karo").matcher(s);
        if (wa.matches()) return "whatsapp "+wa.group(1);
        if (s.matches("whatsapp (pe )?message (karo|likho|लिखो)")) return "type a whatsapp message";
        if (s.matches("(abhi )?(time (batao|kya hai)|kya time hai)")) return "time";
        if (s.matches("battery (kitni (bachi )?hai|(ka )?level( batao)?|batao)")) return "battery level";
        if (s.matches("(light|flashlight|torch) (on|chalu) karo")) return "flashlight on";
        if (s.matches("(light|flashlight|torch) (off|band) karo")) return "flashlight off";
        if (s.matches("(camera|settings|youtube|whatsapp|maps) (kholo|open karo)")) return "open "+s.split(" ")[0];
        if (s.matches("volume (kam|down) karo")) return "volume down";
        if (s.matches("volume (badhao|up karo)")) return "volume up";
        if (s.matches("(music|song) (chalao|play karo)")) return "play music";
        if (s.matches("(music|song) (band|pause) karo")) return "pause music";
        if (s.matches("(next|previous) song( chalao)?")) return s.split(" ")[0]+" track";
        if (s.matches("timer (cancel|band) karo")) return "cancel timer";
        Matcher timer=Pattern.compile("(ek|do|two|teen|chaar|paanch|das|[1-9][0-9]?) (minute|second) (ka )?timer (lagao|set karo)").matcher(s);
        if (timer.matches()) {
            String n=timer.group(1);
            int i=Arrays.asList("","ek","do","teen","chaar","paanch").indexOf(n);
            return "timer for "+(i>0?i:n.equals("das")?10:n.equals("two")?2:n)+" "+timer.group(2)+"s";
        }
        return null;
    }

    // A second decode can recover English loanwords. Never infer a private action or lock.
    static String recover(String heard,String candidate) {
        if (heard.isEmpty() || candidate.contains("[unk]") || heard.matches(".*(नहीं|मत|नही|न करें).*")) return heard;
        String command=action(candidate);
        if (command == null) return heard;
        String s=normalize(heard);
        if (command.equals("time") && s.matches("(time|टाइप) batao")) return candidate;
        if (command.equals("battery level") && s.startsWith("battery ")) return candidate;
        if (command.startsWith("flashlight ") && s.matches("(light|flashlight|torch) (on|off)( .*)?")
                && command.endsWith(" "+s.split(" ")[1])) return candidate;
        if (command.startsWith("volume ") && s.startsWith("volume ")) return candidate;
        if (command.equals("play music") && s.endsWith(" chalao")) return candidate;
        if (command.equals("pause music") && s.startsWith("music ")) return candidate;
        return heard;
    }
}

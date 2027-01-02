package dev.local.jarvis;

import java.util.*;
import java.text.*;

final class Conversation {
    static boolean hindi(String s) {
        return s.matches("(?s).*[ऀ-ॿ].*");
    }

    static String action(String raw) {
        String mixed = Hinglish.action(raw);
        if (mixed != null) return mixed;
        String s = raw.trim().replaceAll("[।?!,.]+$","").replaceFirst("^(कृपया |जरा |ज़रा )","").trim();
        switch (s) {
            case "समय": case "समय बताओ": case "टाइम बताओ": case "कितने बजे हैं": case "अभी कितने बजे हैं": case "क्या समय है": case "क्या टाइम है": return "time";
            case "बैटरी": case "बैटरी कितनी है": case "बैटरी बताओ": case "बैटरी कितनी बची है": return "battery level";
            case "लाइट जला": case "लाइट जलाओ": case "टॉर्च जलाओ": case "टॉर्च चालू करो": case "लाइट चालू करो": return "flashlight on";
            case "लाइट बंद करो": case "टॉर्च बंद करो": case "लाइट बुझाओ": return "flashlight off";
            case "फोन लॉक करो": case "फ़ोन लॉक करो": case "स्क्रीन लॉक करो": return "lock phone";
            case "फोन अनलॉक करो": case "फोन खोलो": case "फ़ोन खोलो": return "unlock phone";
            case "कैमरा खोलो": return "open camera";
            case "सेटिंग खोलो": case "सेटिंग्स खोलो": return "open settings";
            case "आवाज बढ़ाओ": case "आवाज़ बढ़ाओ": return "volume up";
            case "आवाज कम करो": case "आवाज़ कम करो": return "volume down";
            case "गाना चलाओ": case "संगीत चलाओ": return "play music";
            case "गाना रोको": case "गाना बंद करो": return "pause music";
            case "अगला गाना": return "next track";
            case "पिछला गाना": return "previous track";
            case "सुनना बंद करो": return "stop listening";
            case "टाइमर बंद करो": return "cancel timer";
            case "कितना समय बचा है": return "check timer";
            case "मदद": return "help";
        }
        if (hindi(s)) {
            String[] nums="शून्य एक दो तीन चार पांच छह सात आठ नौ दस".split(" ");
            String clean=s.replace("पाँच","पांच");
            for (int n=1;n<nums.length;n++) {
                if (clean.matches(nums[n]+" मिनट (का )?टाइमर लगाओ")) return "timer for "+n+" minutes";
            }
            return "";
        }
        return Command.normalize(s).replaceFirst("^(could you |can you |would you |will you )(please )?","");
    }

    static String local(String raw, boolean hi) {
        if (hi) {
            String mixed=Hinglish.normalize(raw);
            if (mixed.matches("(hello |hey )?(aap |tum )?kaise (ho|hai)")) return "मैं बढ़िया हूँ। आपका day कैसा रहा?";
            if (mixed.matches("(ek )?joke sunao")) return "Phone ने छुट्टी क्यों ली? उसे भी अपनी battery charge करनी थी।";
            if (mixed.matches("(tumhara |aap ka )?naam kya hai")) return "मैं Jarvis हूँ, आपका voice assistant.";
            if (mixed.matches("(aaj (ki )?)?date (kya hai|batao)")) return "आज "+new SimpleDateFormat("d MMMM",Locale.UK).format(new Date())+" है।";
            if (mixed.matches("thanks|thank you")) return "Anytime! और कुछ चाहिए?";
            if (mixed.matches("hello|hi|hey|नमस्ते")) return "Hello! आज क्या plan है?";
        }
        String s=hindi(raw) ? raw.trim() : Command.normalize(raw);
        if (s.matches("hello|hi|hi there|hey|good morning|good evening|नमस्ते|हेलो|नमस्कार"))
            return hi ? "नमस्ते। आज आप कैसे हैं?" : "Hello. How’s your day going?";
        if (s.matches("how are you( doing)?|कैसे हो|आप कैसे हैं|तुम कैसे हो"))
            return hi ? "All good! आपका दिन कैसा रहा?" : "All systems running smoothly. How are you doing?";
        if (s.matches("i am fine|i'm fine|i am good|great|मैं ठीक हूँ|मैं ठीक हूं"))
            return hi ? "यह सुनकर अच्छा लगा।" : "Glad to hear it. What’s on your mind?";
        if (s.matches("thank you|thanks|धन्यवाद|शुक्रिया"))
            return hi ? "खुशी हुई।" : "My pleasure.";
        if (s.matches("who are you|what is your name|what's your name|तुम कौन हो|आप कौन हैं|तुम्हारा नाम क्या है"))
            return hi ? "मैं Jarvis हूँ, आपका voice assistant." : "I’m Jarvis, your phone assistant. What can I do for you?";
        if (s.matches("tell me a joke|make me laugh|चुटकुला सुनाओ|एक चुटकुला सुनाओ"))
            return hi ? "फोन ने छुट्टी क्यों ली? उसे भी अपनी बैटरी चार्ज करनी थी।" : "Why did the phone wear glasses? It lost all its contacts.";
        if (s.matches("what day is it|what is the date|today's date|आज कौन सा दिन है|आज क्या तारीख है"))
            return new SimpleDateFormat("EEEE, d MMMM yyyy",hi ? Locale.forLanguageTag("hi-IN") : Locale.UK).format(new Date());
        return null;
    }
}

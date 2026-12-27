package ru.wilyfox.client.chat;

import java.util.List;

public final class ServerEmojiRegistry {
    private static final List<EmojiEntry> EMOJIS = List.of(
            new EmojiEntry("Angel", "angel", "\u1000"),
            new EmojiEntry("Angry", "angry", "\u1017"),
            new EmojiEntry("Broken heart", "heart_broken", "\u1027"),
            new EmojiEntry("Worry", "worry", "\u1031"),
            new EmojiEntry("Confused", "confused", "\u1008"),
            new EmojiEntry("Wow", "wow", "\u1004"),
            new EmojiEntry("Ill", "ill", "\u1012"),
            new EmojiEntry("Cry", "cry", "\u1021"),
            new EmojiEntry("Demon", "demon", "\u1029"),
            new EmojiEntry("Dislike", "dislike", "\u1024"),
            new EmojiEntry("Elegant", "elegant", "\u1019"),
            new EmojiEntry("Eyes", "eyes", "\u1030"),
            new EmojiEntry("Love", "love", "\u1010"),
            new EmojiEntry("Cool", "cool", "\u1006"),
            new EmojiEntry("Joy", "joy", "\u1007"),
            new EmojiEntry("Frozen", "frozen", "\u1022"),
            new EmojiEntry("GG", "gg", "\u1001"),
            new EmojiEntry("Red heart", "heart_red", "\u1026"),
            new EmojiEntry("Funny", "funny", "\u1011"),
            new EmojiEntry("Happy", "happy", "\u1003"),
            new EmojiEntry("Like", "like", "\u1025"),
            new EmojiEntry("Nauseous", "puke", "\u1009"),
            new EmojiEntry("Nerd", "nerd", "\u1013"),
            new EmojiEntry("Sad", "sad", "\u1014"),
            new EmojiEntry("Offence", "offence", "\u1016"),
            new EmojiEntry("Scream", "scream", "\u1018"),
            new EmojiEntry("Skull", "skull", "\u1028"),
            new EmojiEntry("Sleep", "sleep", "\u1020"),
            new EmojiEntry("Embarrassed", "embar", "\u1005"),
            new EmojiEntry("Vomit", "vomit", "\u1002"),
            new EmojiEntry("Wink", "wink", "\u1023"),
            new EmojiEntry("Indifferent", "pof", "\u1015"),
            new EmojiEntry("Cute", "cute", "\u1032"),
            new EmojiEntry("Tongue", "tongue", "\u1033"),
            new EmojiEntry("Among Us", "amongus", "\u1034"),
            new EmojiEntry("Purple heart", "heart_purple", "\u1035"),
            new EmojiEntry("Blue heart", "heart_blue", "\u1036"),
            new EmojiEntry("Yellow heart", "heart_yellow", "\u1037"),
            new EmojiEntry("Alien", "alien", "\u1038"),
            new EmojiEntry("Frankenstein", "frank", "\u1039"),
            new EmojiEntry("Vampire", "vampire", "\u1040"),
            new EmojiEntry("Zombie", "zombie", "\u1041"),
            new EmojiEntry("Mummy", "mummy", "\u1042"),
            new EmojiEntry("Pumpkin", "pumpkin", "\u1043"),
            new EmojiEntry("Knife", "knife", "\u1044"),
            new EmojiEntry("Eye", "eye", "\u1045"),
            new EmojiEntry("Ghost", "ghost", "\u1046"),
            new EmojiEntry("Candy", "candy", "\u1047"),
            new EmojiEntry("Christmas tree", "tree", "\u1048"),
            new EmojiEntry("Present", "present", "\u1049"),
            new EmojiEntry("Rudolph", "rudolf", "\u1050"),
            new EmojiEntry("Santa", "santa", "\u1051"),
            new EmojiEntry("Cocoa", "cacao", "\u1052"),
            new EmojiEntry("Snowflake", "snow", "\u1053"),
            new EmojiEntry("Penguin", "penguin", "\u1054")
    );

    private ServerEmojiRegistry() {
    }

    public static List<EmojiEntry> all() {
        return EMOJIS;
    }

    public static String replaceSymbolsWithKeys(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        String result = text;
        for (EmojiEntry emoji : EMOJIS) {
            result = result.replace(emoji.symbol(), emoji.chatKey());
        }
        return result;
    }

    public record EmojiEntry(String name, String id, String symbol) {
        public String chatKey() {
            return ":" + id + ":";
        }
    }
}

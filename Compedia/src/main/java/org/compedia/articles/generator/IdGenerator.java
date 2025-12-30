package org.compedia.articles.generator;


import org.compedia.articles.generator.enums.CHARACTERS;

public class IdGenerator {
    public static String generateId (int length, CHARACTERS charactersSet) {
        String characters = charactersSet.getChars();
        StringBuilder id = new StringBuilder();
        
        for (int i = 0; i < length; i++) {
            int index = (int) (Math.random() * characters.length());
            id.append(characters.charAt(index));
        }
        
        return id.toString();
    }
}

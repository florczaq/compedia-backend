package org.compedia.articles.generator;


import org.compedia.articles.generator.enums.CHARACTERS;

public class IdGenerator {
    /**
     * Generates a random ID string of the specified length using the specified character set.
     *
     * @param length        The desired length of the generated ID.
     * @param charactersSet The character set to use for generating the ID.
     * @return A randomly generated ID string.
     */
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

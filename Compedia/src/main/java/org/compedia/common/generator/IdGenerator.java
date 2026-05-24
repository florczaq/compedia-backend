package org.compedia.common.generator;


import org.compedia.common.generator.enums.CHARACTERS;

import java.util.Random;

public class IdGenerator {

    private IdGenerator() {

    }

    /**
     * Generates a random ID string of the specified length using the specified character set.
     *
     * @param length        The desired length of the generated ID.
     * @param charactersSet The character set to use for generating the ID.
     * @return A randomly generated ID string.
     */
    public static String generateId(int length, CHARACTERS charactersSet) {
        String characters = charactersSet.getChars();
        StringBuilder id = new StringBuilder();
        Random random = new Random();


        for (int i = 0; i < length; i++) {
            int index = (random.nextInt(characters.length()));
            id.append(characters.charAt(index));
        }

        return id.toString();
    }
}

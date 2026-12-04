package dev.marcos.ingestionservice.extraction;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LanguageIdentifierTest {

    private final LanguageIdentifier languages = new LanguageIdentifier();

    @Test
    void identifiesEachTextOnItsOwn() {
        assertEquals("es", languages.identify(
                "La fotosíntesis es el proceso por el que las plantas transforman la luz del sol en energía."));
        assertEquals("en", languages.identify(
                "Photosynthesis is the process by which plants turn the light of the sun into chemical energy."));
    }
}

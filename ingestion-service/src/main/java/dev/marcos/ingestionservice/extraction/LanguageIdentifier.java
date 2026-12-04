package dev.marcos.ingestionservice.extraction;

import org.apache.tika.langdetect.optimaize.OptimaizeLangDetector;
import org.apache.tika.language.detect.LanguageDetector;
import org.springframework.stereotype.Component;

@Component
public class LanguageIdentifier {

    static final String UNDETERMINED = "und";
    private static final int SAMPLE_CHARS = 10_000;

    private final LanguageDetector detector = new OptimaizeLangDetector().loadModels();

    public synchronized String identify(String text) {
        detector.reset();
        detector.addText(text.substring(0, Math.min(text.length(), SAMPLE_CHARS)));
        var result = detector.detect();
        return result.isReasonablyCertain() ? result.getLanguage() : UNDETERMINED;
    }
}

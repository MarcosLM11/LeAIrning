package dev.marcos.ingestionservice.ingestion;

public enum IngestionStage {
    DOWNLOADED(20),
    CHUNKED(70),
    STORED(90);

    private final int percent;

    IngestionStage(int percent) {
        this.percent = percent;
    }

    int percent() {
        return percent;
    }
}

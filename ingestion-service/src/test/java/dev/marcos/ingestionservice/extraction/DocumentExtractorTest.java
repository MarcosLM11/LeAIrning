package dev.marcos.ingestionservice.extraction;

import dev.marcos.ingestionservice.fetch.SourceContent;
import dev.marcos.ingestionservice.ingestion.PermanentIngestionException;
import org.junit.jupiter.api.Test;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentExtractorTest {

    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private final DocumentExtractor extractor = new DocumentExtractor();

    @Test
    void extractsDocxText() throws IOException {
        var extraction = extractor.extract(new SourceContent(docx("Texto del documento"), DOCX, null));

        assertTrue(extraction.documents().getFirst().getText().contains("Texto del documento"));
        assertNull(extraction.pageCount());
    }

    @Test
    void keepsOnlyTheContentOfAWebPageWithItsBlocksSeparated() {
        var html = "<html><body><nav>Menu</nav><p>Primero</p><p>Canción</p><script>alert(1)</script></body></html>";

        var text = extract(html.getBytes(StandardCharsets.ISO_8859_1), "text/html; charset=ISO-8859-1");

        assertTrue(text.matches("(?s)\\s*Primero\\s*\\n\\s*Canción\\s*"), text);
        assertFalse(text.contains("Menu"));
    }

    @Test
    void readsPlainText() {
        assertEquals("canción", extract("canción".getBytes(StandardCharsets.UTF_8), "text/plain"));
    }

    @Test
    void rejectsWhatItCannotRead() {
        assertThrows(PermanentIngestionException.class, () -> extract(new byte[0], "image/png"));
        assertThrows(PermanentIngestionException.class, () -> extract("not a zip".getBytes(), DOCX));
    }

    @Test
    void rejectsContentThatIsNotWhatItDeclares() throws IOException {
        var docx = docx("text");

        assertThrows(PermanentIngestionException.class, () -> extract(docx, "text/plain"));
        assertThrows(PermanentIngestionException.class, () -> extract(docx, "application/pdf"));
        assertThrows(PermanentIngestionException.class, () -> extract("%PDF-1.7".getBytes(), "text/html"));
        assertThrows(PermanentIngestionException.class, () -> extract(new byte[] {1, 0, 2}, "text/plain"));
    }

    @Test
    void keepsTheArticleAndDropsWhatSurroundsIt() {
        var paragraph = "<p>" + "The article explains, with detail, how plants use light. ".repeat(5) + "</p>";
        var html = "<html><head><title>Plants</title></head><body><div class='sidebar'><a href='/a'>Buy now</a></div>"
                + "<div class='content'>" + paragraph.repeat(3) + "</div>"
                + "<div class='comments'><p>First!</p></div></body></html>";

        var text = extract(html.getBytes(StandardCharsets.UTF_8), "text/html");

        assertTrue(text.contains("how plants use light"), text);
        assertFalse(text.contains("Buy now"), text);
        assertFalse(text.contains("First!"), text);
    }

    private String extract(byte[] bytes, String contentType) {
        return extractor.extract(new SourceContent(bytes, contentType, null)).documents().getFirst().getText();
    }

    private static byte[] docx(String text) throws IOException {
        var output = new ByteArrayOutputStream();

        try (var zip = new ZipOutputStream(output)) {
            add(zip, "[Content_Types].xml", """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                      <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                      <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                    </Types>
                    """);
            add(zip, "_rels/.rels", """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                      <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                    </Relationships>
                    """);
            add(zip, "word/document.xml", """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                      <w:body><w:p><w:r><w:t>%s</w:t></w:r></w:p></w:body>
                    </w:document>
                    """.formatted(text));
        }
        return output.toByteArray();
    }

    private static void add(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}

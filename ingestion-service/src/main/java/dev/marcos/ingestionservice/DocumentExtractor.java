package dev.marcos.ingestionservice;

import org.apache.pdfbox.Loader;
import org.jsoup.Jsoup;
import org.jsoup.nodes.TextNode;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

@Component
public class DocumentExtractor {

    private static final String PDF = "application/pdf";
    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Set<String> TEXT = Set.of("text/plain", "text/markdown");
    private static final Set<String> HTML = Set.of("text/html", "application/xhtml+xml");

    public boolean supports(String contentType) {
        var type = essence(contentType);
        return PDF.equals(type) || DOCX.equals(type) || TEXT.contains(type) || HTML.contains(type);
    }

    public Extraction extract(SourceContent content) {
        if (!supports(content.contentType())) {
            throw new PermanentIngestionException("Unsupported content type: " + content.contentType());
        }
        var type = essence(content.contentType());

        try {
            if (PDF.equals(type)) {
                return pdf(content.bytes());
            }

            if (DOCX.equals(type)) {
                return docx(content.bytes());
            }

            if (HTML.contains(type)) {
                return html(content);
            }
            return plainText(content);
        } catch (IOException | RuntimeException e) {
            throw new PermanentIngestionException("The document cannot be read", e);
        }
    }

    private static Extraction pdf(byte[] file) throws IOException {
        try (var document = Loader.loadPDF(file)) {
            var pages = new PagePdfDocumentReader(new ByteArrayResource(file)).get();
            return new Extraction(pages, document.getNumberOfPages());
        }
    }

    private static Extraction docx(byte[] file) {
        if (file.length < 2 || file[0] != 'P' || file[1] != 'K') {
            throw new PermanentIngestionException("The file is not a DOCX document");
        }
        return new Extraction(new TikaDocumentReader(new ByteArrayResource(file)).get(), null);
    }

    private static Extraction html(SourceContent content) throws IOException {
        var charset = charset(content.contentType());
        var page = Jsoup.parse(
                new ByteArrayInputStream(content.bytes()),
                charset == null ? null : charset.name(),
                content.baseUrl() == null ? "" : content.baseUrl()
        );

        page.select("script, style, noscript, template, nav, header, footer, aside, form").remove();
        page.select("p, div, br, li, tr, h1, h2, h3, h4, h5, h6, section, article, pre, blockquote")
                .forEach(element -> element.after(new TextNode("\n")));
        return new Extraction(List.of(new Document(page.body().wholeText())), null);
    }

    private static Extraction plainText(SourceContent content) {
        var charset = charset(content.contentType());
        var text = new String(content.bytes(), charset == null ? StandardCharsets.UTF_8 : charset);
        return new Extraction(List.of(new Document(text)), null);
    }

    private static String essence(String contentType) {
        var mediaType = parse(contentType);
        return mediaType == null ? "" : mediaType.getType() + "/" + mediaType.getSubtype();
    }

    private static Charset charset(String contentType) {
        var mediaType = parse(contentType);
        return mediaType == null ? null : mediaType.getCharset();
    }

    private static MediaType parse(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return null;
        }

        try {
            return MediaType.parseMediaType(contentType.toLowerCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}

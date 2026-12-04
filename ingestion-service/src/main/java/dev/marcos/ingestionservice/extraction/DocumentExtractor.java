package dev.marcos.ingestionservice.extraction;

import dev.marcos.ingestionservice.fetch.SourceContent;
import dev.marcos.ingestionservice.ingestion.PermanentIngestionException;
import net.dankito.readability4j.Readability4J;
import org.apache.pdfbox.Loader;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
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
import java.util.zip.ZipInputStream;

@Component
public class DocumentExtractor {

    private static final String PDF = "application/pdf";
    private static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final Set<String> TEXT = Set.of("text/plain", "text/markdown");
    private static final Set<String> HTML = Set.of("text/html", "application/xhtml+xml");

    private static final int MIN_ARTICLE_CHARS = 200;
    private static final String BLOCKS = "p, div, br, li, tr, h1, h2, h3, h4, h5, h6, section, article, pre, blockquote";

    public boolean isHtml(String contentType) {
        return HTML.contains(essence(contentType));
    }

    public boolean isNearlyEmpty(Extraction extraction) {
        return extraction.documents()
                .stream()
                .mapToInt(document -> document.getText().strip().length())
                .sum() < MIN_ARTICLE_CHARS;
    }

    public boolean supports(String contentType) {
        var type = essence(contentType);
        return PDF.equals(type) || DOCX.equals(type) || TEXT.contains(type) || HTML.contains(type);
    }

    public Extraction extract(SourceContent content) {
        if (!supports(content.contentType())) {
            throw new PermanentIngestionException("Unsupported content type: " + content.contentType());
        }
        var type = essence(content.contentType());
        verifyRealType(type, content);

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
        return new Extraction(new TikaDocumentReader(new ByteArrayResource(file)).get(), null);
    }

    private static Extraction html(SourceContent content) throws IOException {
        var charset = charset(content.contentType());
        var baseUrl = content.baseUrl() == null ? "" : content.baseUrl();
        var page = Jsoup.parse(new ByteArrayInputStream(content.bytes()), charset == null ? null : charset.name(), baseUrl);
        var article = new Readability4J(baseUrl, page.outerHtml()).parse();
        var main = article.getArticleContent();

        if (main != null) {
            var text = text(main);

            if (text.strip().length() >= MIN_ARTICLE_CHARS) {
                var title = article.getTitle() == null || text.contains(article.getTitle()) ? "" : article.getTitle() + "\n\n";
                return new Extraction(List.of(new Document(title + text)), null);
            }
        }
        page.select("script, style, noscript, template, nav, header, footer, aside, form").remove();
        return new Extraction(List.of(new Document(text(page.body()))), null);
    }

    private static String text(Element element) {
        element.select(BLOCKS)
                .stream()
                .filter(block -> block.parent() != null)
                .forEach(block -> block.after(new TextNode("\n")));
        return element.wholeText();
    }

    private static void verifyRealType(String type, SourceContent content) {
        var matches = switch (type) {
            case PDF -> isPdf(content.bytes());
            case DOCX -> isDocx(content.bytes());
            default -> isText(content);
        };

        if (!matches) {
            throw new PermanentIngestionException("The content is not " + type);
        }
    }

    private static boolean isPdf(byte[] file) {
        var head = new String(file, 0, Math.min(file.length, 1024), StandardCharsets.ISO_8859_1);
        return head.contains("%PDF-");
    }

    private static boolean isDocx(byte[] file) {
        try (var zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if ("word/document.xml".equals(entry.getName())) {
                    return true;
                }
            }
            return false;
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean isText(SourceContent content) {
        var head = new String(content.bytes(), 0, Math.min(content.bytes().length, 8192), StandardCharsets.ISO_8859_1);
        var charset = charset(content.contentType());
        var wide = head.startsWith("\u00fe\u00ff") || head.startsWith("\u00ff\u00fe")
                || (charset != null && charset.name().startsWith("UTF-16"));
        return !head.startsWith("%PDF-") && !head.startsWith("PK\u0003\u0004") && (wide || head.indexOf(0) < 0);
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

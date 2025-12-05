package Service;



import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

@Service
public class BookmarkToFootnoteConverterService {

    public byte[] convertBookmarksToFootnotes(byte[] inputContent) throws IOException {
        String content = new String(inputContent, StandardCharsets.UTF_8);

        // Step 1: Extract all bookmarked note contents (Notes1, Notes2, etc.)
        Map<String, String> notesContent = new HashMap<>();
        List<String> footnoteDefinitions = new ArrayList<>();

        Pattern bookmarkPattern = Pattern.compile(
            "<w:bookmarkStart w:id=\"\\d+\" w:name=\"(Notes\\d+)\"/>(.*?)(?=</w:p>)",
            Pattern.DOTALL
        );

        Matcher bookmarkMatcher = bookmarkPattern.matcher(content);
        while (bookmarkMatcher.find()) {
            String noteName = bookmarkMatcher.group(1);
            String noteContent = bookmarkMatcher.group(2);
            noteContent = noteContent.replaceAll("<w:bookmarkEnd[^>]*/>", "").trim();
            notesContent.put(noteName, noteContent);
        }

        // Step 2: Replace hyperlinks with footnote references
        Pattern hyperlinkPattern = Pattern.compile(
            "<w:hyperlink w:anchor=\"(Notes\\d+)\"[^>]*>.*?</w:hyperlink>",
            Pattern.DOTALL
        );

        Matcher hyperlinkMatcher = hyperlinkPattern.matcher(content);
        StringBuffer resultAfterHyperlinks = new StringBuffer();

        while (hyperlinkMatcher.find()) {
            String noteName = hyperlinkMatcher.group(1);
            String noteNumber = noteName.substring(5);

            String replacement =
                "<w:r w:rsidR=\"001D2EA8\">\n" +
                "  <w:rPr>\n" +
                "    <w:rStyle w:val=\"FootnoteReference\"/>\n" +
                "  </w:rPr>\n" +
                "  <w:footnoteReference w:id=\"" + noteNumber + "\"/>\n" +
                "</w:r>";

            hyperlinkMatcher.appendReplacement(resultAfterHyperlinks, Matcher.quoteReplacement(replacement));
        }
        hyperlinkMatcher.appendTail(resultAfterHyperlinks);
        content = resultAfterHyperlinks.toString();

        // Step 3: Build footnote definitions
        List<String> sortedNoteNames = new ArrayList<>(notesContent.keySet());
        sortedNoteNames.sort(Comparator.comparing(s -> Integer.parseInt(s.substring(5))));

        for (String noteName : sortedNoteNames) {
            String noteNumber = noteName.substring(5);
            String footnoteContent = notesContent.get(noteName);
            if (footnoteContent == null || footnoteContent.isEmpty()) {
                footnoteContent = "<w:r><w:t> </w:t></w:r>";
            }

            String footnoteXml =
                "<w:footnote w:id=\"" + noteNumber + "\">\n" +
                "  <w:p w14:paraId=\"" + generateParaId() + "\" w14:textId=\"77777777\" " +
                "w:rsidR=\"001D2EA8\" w:rsidRPr=\"004F55E4\" w:rsidRDefault=\"001D2EA8\" w:rsidP=\"001D2EA8\">\n" +
                "    <w:pPr>\n" +
                "      <w:pStyle w:val=\"FootnoteText\"/>\n" +
                "    </w:pPr>\n" +
                "    <w:r>\n" +
                "      <w:rPr>\n" +
                "        <w:rStyle w:val=\"FootnoteReference\"/>\n" +
                "      </w:rPr>\n" +
                "      <w:footnoteRef/>\n" +
                "    </w:r>\n" +
                "    <w:r w:rsidRPr=\"004F55E4\">\n" +
                "      <w:t xml:space=\"preserve\"> </w:t>\n" +
                "    </w:r>\n" +
                footnoteContent + "\n" +
                "  </w:p>\n" +
                "</w:footnote>";

            footnoteDefinitions.add(footnoteXml);
        }

        // Step 4: Insert footnotes block
        String footnotesBlock = "";
        if (!footnoteDefinitions.isEmpty()) {
            footnotesBlock = "\n<w:footnotes>\n" + String.join("\n", footnoteDefinitions) + "\n</w:footnotes>\n";
        }

        if (content.contains("</w:document>")) {
            content = content.replace("</w:document>", footnotesBlock + "</w:document>");
        } else {
            content += footnotesBlock;
        }

        // Step 5: Clean up bookmarks
        content = content.replaceAll("<w:bookmarkStart[^>]*w:name=\"Notes\\d+\"[^>]*/>", "");
        content = content.replaceAll("<w:bookmarkEnd[^>]*/>", "");

        return content.getBytes(StandardCharsets.UTF_8);
    }

    private static String generateParaId() {
        return String.format("%08X", new Random().nextInt() & 0xFFFFFFF);
    }
}
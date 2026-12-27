package io.stagetrack.ai.parser;

import java.io.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;
import org.springframework.web.util.HtmlUtils;

public final class LetterDocx {
    private LetterDocx(){}
    public static byte[] export(String letter) throws IOException {
        var out=new ByteArrayOutputStream();
        try(var zip=new ZipOutputStream(out)){
            write(zip,"[Content_Types].xml","""
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                </Types>
                """);
            write(zip,"_rels/.rels","""
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                </Relationships>
                """);
            var xml=new StringBuilder("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>");
            for(String line:letter.split("\\R",-1)){
                xml.append("<w:p><w:r><w:t xml:space=\"preserve\">")
                   .append(HtmlUtils.htmlEscape(line.replaceAll("\\p{Cc}"," "),"UTF-8"))
                   .append("</w:t></w:r></w:p>");
            }
            write(zip,"word/document.xml",xml.append("</w:body></w:document>").toString());
        }
        return out.toByteArray();
    }

    private static void write(ZipOutputStream zip,String path,String xml) throws IOException{
        zip.putNextEntry(new ZipEntry(path));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}

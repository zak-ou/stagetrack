package io.stagetrack.ai.parser;

import io.stagetrack.common.domain.Inputs;
import io.stagetrack.document.entity.Document;
import io.stagetrack.document.repository.DocumentRepository;
import io.stagetrack.document.service.DocumentService;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.stream.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

@Component
public class CvText {
    private final DocumentRepository docs;
    private final DocumentService files;

    public CvText(DocumentRepository docs,DocumentService files){
        this.docs=docs;
        this.files=files;
    }

    public String read(UUID user,UUID id,boolean consent){
        var version=docs.version(user,id);
        var doc=docs.get(user,version.documentId());
        if(doc.type()!=Document.Type.CV)throw Inputs.bad("Sélectionnez une version de CV.");
        if(!consent)throw Inputs.bad("Autorisez la transmission de cette version de CV au modèle.");
        return parse(files.read(version),version.mimeType());
    }

    public static String parse(byte[] data,String mime){
        String text;
        try {
            if(mime.equals("application/pdf")){
                try(var pdf=Loader.loadPDF(data)){
                    var stripper=new PDFTextStripper();
                    stripper.setEndPage(30);
                    text=stripper.getText(pdf);
                }
            } else if(mime.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document")){
                text=word(data);
            } else text="";
        } catch(Exception e){throw Inputs.bad("Lecture du CV impossible.");}
        text=redact(text);
        if(text.length()<12 || text.chars().filter(Character::isLetter).count()<6)
            throw Inputs.bad("Aucun texte exploitable. Utilisez un PDF avec texte sélectionnable ou un DOCX.");
        return text;
    }

    public static String redact(String text){
        return text.replaceAll("(?i)[^\\s@]+@[^\\s@]+","[courriel]")
            .replaceAll("(?i)https?://\\S+","[lien]").replaceAll("\\+?(?:[0-9][ .()-]?){9,15}","[téléphone]")
            .replaceAll("[\\p{Cc}&&[^\\n]]"," ").strip();
    }

    private static String word(byte[] bytes) throws Exception {
        try(var zip=new ZipInputStream(new ByteArrayInputStream(bytes))){
            for(ZipEntry e;(e=zip.getNextEntry())!=null;){
                if(!"word/document.xml".equals(e.getName()))continue;
                var factory=XMLInputFactory.newFactory();
                factory.setProperty(XMLInputFactory.SUPPORT_DTD,false);
                factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES,false);
                var reader=factory.createXMLStreamReader(new ByteArrayInputStream(zip.readNBytes(8388608)));
                var out=new StringBuilder();
                while(reader.hasNext()){
                    int event=reader.next();
                    if(event==XMLStreamConstants.START_ELEMENT && reader.getLocalName().equals("t"))out.append(reader.getElementText());
                    if(event==XMLStreamConstants.END_ELEMENT && reader.getLocalName().equals("p"))out.append('\n');
                }
                reader.close();
                return out.toString();
            }
        }
        return "";
    }
}

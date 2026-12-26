package io.stagetrack.document.service;

import io.stagetrack.common.domain.Inputs;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.*;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.apache.pdfbox.Loader;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

record Upload(String name, String mime, byte[] bytes) {
    private static final Map<String,String> TYPES = Map.of("pdf","application/pdf","png","image/png",
        "jpg","image/jpeg","jpeg","image/jpeg","docx","application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    static Upload validate(MultipartFile file, long max) {
        if (file.getSize()>max) throw new MaxUploadSizeExceededException(max);
        String name=file.getOriginalFilename();
        if (name==null || name.length()>255 || name.contains("/") || name.contains("\\") ||
            name.contains("..") || name.chars().anyMatch(Character::isISOControl) || name.lastIndexOf('.')<1)
            throw Inputs.bad("Nom de fichier invalide.");
        String ext=name.substring(name.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
        String mime=TYPES.get(ext);
        if (mime==null || !mime.equals(file.getContentType())) throw Inputs.bad("Format ou type MIME incorrect.");
        try {
            byte[] data=file.getBytes();
            boolean valid=switch(ext) {
                case "pdf" -> {
                    if (!starts(data,"255044462d")) yield false;
                    try (var pdf=Loader.loadPDF(data)) { yield pdf.getNumberOfPages()>0 && !pdf.isEncrypted(); }
                }
                case "docx" -> docx(data);
                default -> {
                    if (!starts(data,ext.equals("png")?"89504e470d0a1a0a":"ffd8ff")) yield false;
                    try (var input=new javax.imageio.stream.MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
                        var reader=ImageIO.getImageReaders(input).next();
                        try {
                            reader.setInput(input);
                            yield (long)reader.getWidth(0)*reader.getHeight(0)<=16000000 && reader.read(0)!=null;
                        } finally { reader.dispose(); }
                    }
                }
            };
            if (valid) return new Upload(name,mime,data);
        } catch (Exception ignored) {
            // Keep parser details private.
        }
        throw Inputs.bad("Fichier illisible ou contenu incompatible avec son extension.");
    }

    private static boolean starts(byte[] data,String hex) {
        return data.length>=hex.length()/2 && HexFormat.of().formatHex(data,0,hex.length()/2).equals(hex);
    }

    private static boolean docx(byte[] data) throws Exception {
        boolean types=false, document=false;
        var factory=DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        factory.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING,true);
        try (var zip=new ZipInputStream(new ByteArrayInputStream(data))) {
            int budget=40*1024*1024, count=0;
            for (ZipEntry e;(e=zip.getNextEntry())!=null;) {
                String path=e.getName();
                if (++count>1024 || path.contains("..") || path.toLowerCase(Locale.ROOT).endsWith(".bin")) return false;
                byte[] part=zip.readNBytes(Math.min(budget,8*1024*1024)+1);
                if ((budget-=part.length)<0 || part.length>8*1024*1024) return false;
                if (path.equals("[Content_Types].xml") || path.equals("word/document.xml")) {
                    var root=factory.newDocumentBuilder().parse(new ByteArrayInputStream(part)).getDocumentElement();
                    if (path.startsWith("word/")) {
                        document="document".equals(root.getLocalName()) &&
                            "http://schemas.openxmlformats.org/wordprocessingml/2006/main".equals(root.getNamespaceURI());
                    } else {
                        var nodes=root.getElementsByTagNameNS("*","Override");
                        for(int i=0;i<nodes.getLength();i++) {
                            var node=(org.w3c.dom.Element)nodes.item(i);
                            if ("/word/document.xml".equals(node.getAttribute("PartName")) &&
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml".equals(node.getAttribute("ContentType"))) types=true;
                        }
                    }
                }
            }
        }
        return types && document;
    }

    static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}

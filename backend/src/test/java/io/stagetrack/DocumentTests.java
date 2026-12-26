package io.stagetrack;

import com.fasterxml.jackson.databind.JsonNode;
import io.stagetrack.document.storage.*;
import java.util.*;
import java.io.*;
import org.apache.pdfbox.pdmodel.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DocumentTests extends DomainFixture {
    @Autowired FileStorageService storage;
    @Autowired JdbcClient db;

    byte[] pdf() throws Exception {
        try(var pdf=new PDDocument(); var bytes=new ByteArrayOutputStream()) {
            pdf.addPage(new PDPage());
            pdf.save(bytes);
            return bytes.toByteArray();
        }
    }

    JsonNode upload(String path,String name,String mime,byte[] data,int code) throws Exception {
        var request=multipart("/api/v1/"+path).file(new MockMultipartFile("file",name,mime,data))
            .param("name","Mon CV").param("type","CV").header("Authorization",bearer);
        var result=mvc.perform(request).andExpect(status().is(code)).andReturn().getResponse();
        return json.readTree(result.getContentAsByteArray());
    }

    void download(String id,String action,byte[] data) throws Exception {
        var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
            .get("/api/v1/document-versions/"+id+"/"+action).header("Authorization",bearer))
            .andExpect(status().isOk()).andReturn().getResponse();
        assertThat(result.getContentAsByteArray()).isEqualTo(data);
        assertThat(result.getHeader("Cache-Control")).contains("no-store");
    }

    @Test void preservesPinnedFilesAndHistory() throws Exception {
        byte[] first=pdf();
        String id=upload("documents","cv.pdf","application/pdf",first,201).get("id").asText();
        String path="documents/"+id;
        assertThat(get("documents?q=mon&type=CV&sort=name").get("total").asInt()).isOne();
        call("PATCH",path,Map.of("name","CV Java"),200);
        var v=get(path+"/versions").get(0);
        assertThat(v.has("storageKey")).isFalse();
        String key=v.get("id").asText();
        String links="applications/"+create("applications",Map.of("companyId",company,"title","Java"))+"/documents";
        var selection=Map.of("documentVersionId",key);
        String link=create(links,selection);
        call("POST",links,selection,400);
        assertThat(upload(path+"/versions","new.pdf","application/pdf",pdf(),201).get("versionNumber").asInt()).isEqualTo(2);
        assertThat(get(path+"/versions").size()).isEqualTo(2);
        assertThat(get(links).get(0).get("documentVersionId").asText()).isEqualTo(key);
        assertThat(get(path).get("applicationCount").asInt()).isOne();
        call("DELETE",path,null,204);
        assertThat(get("documents").get("total").asInt()).isZero();
        download(key,"download",first);
        download(key,"preview",first);
        call("POST",path+"/restore",null,200);
        call("DELETE",links+"/"+link,null,204);
        assertThat(get(links).size()).isZero();
        assertThat(get(path+"/applications?history=true").size()).isOne();
        login();
        for(String url:List.of(path,path+"/versions",links,"document-versions/"+key+"/download","document-versions/"+key+"/preview"))
            call("GET",url,null,404);
        String other=create("companies",Map.of("name","Another"));
        call("POST","applications/"+create("applications",Map.of("companyId",other,"title","Test"))+"/documents",selection,404);
    }

    @Test void refusesInvalidUploads() throws Exception {
        upload("documents","cv.exe","application/pdf",pdf(),400);
        upload("documents","../cv.pdf","application/pdf",pdf(),400);
        upload("documents","cv.pdf","image/png",pdf(),400);
        upload("documents","cv.pdf","application/pdf",new byte[]{1},400);
        upload("documents","cv.pdf","application/pdf",new byte[10485761],413);
        assertThat(get("documents").get("total").asInt()).isZero();
    }

    @Test void refusesMissingOrCorruptContent() throws Exception {
        var doc=upload("documents","cv.pdf","application/pdf",pdf(),201);
        var id=get("documents/"+doc.get("id").asText()+"/versions").get(0).get("id").asText();
        var key=db.sql("SELECT storage_key FROM stagetrack.document_versions WHERE id=?")
            .param(UUID.fromString(id)).query(UUID.class).single();
        storage.delete(key);
        call("GET","document-versions/"+id+"/download",null,503);
        storage.put(key,new byte[]{1,2});
        call("GET","document-versions/"+id+"/download",null,503);
    }

    @Autowired org.springframework.transaction.support.TransactionTemplate transactions;
    @Autowired io.stagetrack.document.service.DocumentService service;

    @Test void databaseRollbackRemovesUncommittedFile() throws Exception {
        var file=new MockMultipartFile("file","new.pdf","application/pdf",pdf());
        var metadata=new io.stagetrack.document.dto.Metadata("Java",io.stagetrack.document.entity.Document.Type.CV,null);
        UUID key=transactions.execute(tx->{
            var doc=service.create(db.sql("SELECT user_id FROM stagetrack.companies WHERE id=?")
                .param(UUID.fromString(company)).query(UUID.class).single(),metadata,file,null);
            tx.setRollbackOnly();
            return db.sql("SELECT storage_key FROM stagetrack.document_versions WHERE document_id=?")
                .param(doc.id()).query(UUID.class).single();
        });
        assertThat(storage.exists(key)).isFalse();
        assertThat(get("documents").get("total").asInt()).isZero();
    }

    @Test void acceptsImagesAndWordButRejectsRenamedZip() throws Exception {
        for(String ext:List.of("png","jpeg")) {
            var out=new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(2,2,1),ext,out);
            upload("documents","test."+ext,"image/"+ext,out.toByteArray(),201);
        }
        String mime="application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        var data=new ByteArrayOutputStream();
        try(var zip=new java.util.zip.ZipOutputStream(data)) {
            zip.putNextEntry(new java.util.zip.ZipEntry("[Content_Types].xml"));
            zip.write(("<Types><Override PartName='/word/document.xml' ContentType='"+mime+".main+xml'/></Types>").getBytes());
            zip.putNextEntry(new java.util.zip.ZipEntry("word/document.xml"));
            zip.write("<w:document xmlns:w='http://schemas.openxmlformats.org/wordprocessingml/2006/main'><w:body/></w:document>".getBytes());
        }
        upload("documents","test.docx",mime,data.toByteArray(),201);
        upload("documents","test.docx",mime,new byte[]{80,75,3,4},400);
    }
}

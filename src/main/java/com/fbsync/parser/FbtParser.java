package com.fbsync.parser;

import com.fbsync.model.FunctionBlock;
import org.w3c.dom.*;
import javax.xml.parsers.*;
import java.io.StringReader;
import javax.xml.transform.stream.StreamSource;

/**
 * Parser for 4diac .fbt (Function Block Type) files
 */
public class FbtParser {
    
    private final DocumentBuilder docBuilder;
    
    public FbtParser() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        this.docBuilder = factory.newDocumentBuilder();
    }
    
    /**
     * Parse FBT file content and extract metadata
     */
    public FunctionBlock parse(String content) throws Exception {
        Document doc = docBuilder.parse(new StreamSource(new StringReader(content)));
        
        Element root = doc.getDocumentElement();
        String name = root.getAttribute("Name");
        String version = root.getAttribute("Version");
        
        FunctionBlock fb = new FunctionBlock();
        fb.setName(name);
        fb.setVersion(version);
        fb.setHash(computeHash(content));
        
        return fb;
    }
    
    /**
     * Compute hash of FB content
     */
    public String computeHash(String content) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return bytesToHex(hash);
        } catch (Exception e) {
            return Integer.toHexString(content.hashCode());
        }
    }
    
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
package com.fbsync.core.impl;

import com.fbsync.core.MergeEngine;
import com.fbsync.model.MergeConflict;
import com.fbsync.model.MergeResult;
import com.fbsync.model.FunctionBlock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.*;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.*;

/**
 * Semantic 3-way merge engine for Function Blocks
 */
public class MergeEngineImpl implements MergeEngine {
    
    private static final Logger logger = LoggerFactory.getLogger(MergeEngineImpl.class);
    
    private final DocumentBuilder docBuilder;
    private final Transformer transformer;
    
    public MergeEngineImpl() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        this.docBuilder = factory.newDocumentBuilder();
        
        TransformerFactory tf = TransformerFactory.newInstance();
        this.transformer = tf.newTransformer();
        this.transformer.setOutputProperty(OutputKeys.INDENT, "yes");
    }
    
    @Override
    public MergeResult merge(FunctionBlock fb, String baseContent, 
                            String localContent, String incomingContent) {
        logger.debug("Merging FB: {}", fb.getName());
        
        try {
            Document baseDoc = parseXml(baseContent);
            Document localDoc = parseXml(localContent);
            Document incomingDoc = parseXml(incomingContent);
            
            List<MergeConflict> conflicts = new ArrayList<>();
            Document resultDoc = (Document) localDoc.cloneNode(true);
            
            // Merge InterfaceList
            mergeInterfaceList(resultDoc, baseDoc, localDoc, incomingDoc, fb.getName(), conflicts);
            
            // Merge ECC
            mergeECC(resultDoc, baseDoc, localDoc, incomingDoc, fb.getName(), conflicts);
            
            // Merge Algorithms
            mergeAlgorithms(resultDoc, baseDoc, localDoc, incomingDoc, fb.getName(), conflicts);
            
            if (conflicts.isEmpty()) {
                String mergedContent = serializeXml(resultDoc);
                return new MergeResult.Builder()
                        .status(MergeResult.MergeStatus.SUCCESS)
                        .fbName(fb.getName())
                        .mergedContent(mergedContent)
                        .message("Merged successfully")
                        .build();
            } else {
                String mergedContent = serializeXml(resultDoc);
                return new MergeResult.Builder()
                        .status(MergeResult.MergeStatus.CONFLICT)
                        .fbName(fb.getName())
                        .mergedContent(mergedContent)
                        .conflict(conflicts.get(0)) // Return first conflict
                        .message(conflicts.size() + " conflict(s) require resolution")
                        .build();
            }
            
        } catch (Exception e) {
            logger.error("Merge failed for {}: {}", fb.getName(), e.getMessage());
            return new MergeResult.Builder()
                    .status(MergeResult.MergeStatus.ERROR)
                    .fbName(fb.getName())
                    .message("Merge failed: " + e.getMessage())
                    .build();
        }
    }
    
    @Override
    public boolean canAutoResolve(String baseContent, String localContent, String incomingContent) {
        try {
            Document baseDoc = parseXml(baseContent);
            Document localDoc = parseXml(localContent);
            Document incomingDoc = parseXml(incomingContent);
            
            // Check if changes are in different elements
            return !hasOverlappingChanges(baseDoc, localDoc, incomingDoc);
        } catch (Exception e) {
            return false;
        }
    }
    
    @Override
    public String autoResolve(String baseContent, String localContent, String incomingContent) {
        // Simple auto-resolve: combine non-overlapping changes
        try {
            Document result = parseXml(localContent);
            // TODO: Implement intelligent auto-resolve
            return serializeXml(result);
        } catch (Exception e) {
            throw new RuntimeException("Auto-resolve failed", e);
        }
    }
    
    private void mergeInterfaceList(Document result, Document base, Document local, 
                                     Document incoming, String fbName, 
                                     List<MergeConflict> conflicts) {
        // Get InterfaceList elements
        NodeList baseList = base.getElementsByTagName("InterfaceList");
        NodeList localList = local.getElementsByTagName("InterfaceList");
        NodeList incomingList = incoming.getElementsByTagName("InterfaceList");
        
        if (baseList.getLength() == 0 || localList.getLength() == 0) return;
        
        Element baseInterface = (Element) baseList.item(0);
        Element localInterface = (Element) localList.item(0);
        Element incomingInterface = (Element) incomingList.item(0);
        
        // Check for additions from incoming
        Map<String, Element> baseVars = getChildElementsMap(baseInterface);
        Map<String, Element> localVars = getChildElementsMap(localInterface);
        Map<String, Element> incomingVars = getChildElementsMap(incomingInterface);
        
        // Add new elements from incoming that are not in base or local
        for (String key : incomingVars.keySet()) {
            if (!baseVars.containsKey(key) && !localVars.containsKey(key)) {
                // New in incoming, add to result
                Element resultInterface = (Element) result.getElementsByTagName("InterfaceList").item(0);
                Element newElement = (Element) result.importNode(incomingVars.get(key), true);
                resultInterface.appendChild(newElement);
                logger.debug("Added new interface element: {}", key);
            } else if (baseVars.containsKey(key) && localVars.containsKey(key)) {
                // Check if both modified
                String baseHash = elementHash(baseVars.get(key));
                String localHash = elementHash(localVars.get(key));
                String incomingHash = elementHash(incomingVars.get(key));
                
                if (!baseHash.equals(localHash) && !baseHash.equals(incomingHash) && !localHash.equals(incomingHash)) {
                    conflicts.add(new MergeConflict(
                        fbName,
                        MergeConflict.ConflictType.INTERFACE_CHANGED,
                        "InterfaceList/" + key,
                        localVars.get(key).getAttribute("Name"),
                        incomingVars.get(key).getAttribute("Name"),
                        baseVars.get(key).getAttribute("Name"),
                        "Interface element modified in both versions"
                    ));
                }
            }
        }
    }
    
    private void mergeECC(Document result, Document base, Document local, 
                         Document incoming, String fbName, 
                         List<MergeConflict> conflicts) {
        // ECC (Execution Control Chart) merge
        NodeList eccList = result.getElementsByTagName("ECC");
        if (eccList.getLength() == 0) return;
        
        Element resultECC = (Element) eccList.item(0);
        
        // For ECC, we generally keep local state machine structure
        // but allow additions from incoming if they don't conflict
        // This is simplified - full implementation would track individual states/transitions
    }
    
    private void mergeAlgorithms(Document result, Document base, Document local, 
                                  Document incoming, String fbName, 
                                  List<MergeConflict> conflicts) {
        NodeList baseAlgs = base.getElementsByTagName("Algorithm");
        NodeList localAlgs = local.getElementsByTagName("Algorithm");
        NodeList incomingAlgs = incoming.getElementsByTagName("Algorithm");
        
        Map<String, String> baseAlgMap = getAlgorithmMap(baseAlgs);
        Map<String, String> localAlgMap = getAlgorithmMap(localAlgs);
        Map<String, String> incomingAlgMap = getAlgorithmMap(incomingAlgs);
        
        for (String algName : incomingAlgMap.keySet()) {
            String baseContent = baseAlgMap.get(algName);
            String localContent = localAlgMap.get(algName);
            String incomingContent = incomingAlgMap.get(algName);
            
            if (baseContent == null) {
                // New algorithm in incoming
                if (localContent == null) {
                    addAlgorithm(result, algName, incomingContent);
                }
            } else if (localContent != null && incomingContent != null) {
                // Both have the algorithm
                if (!baseContent.equals(localContent) && !baseContent.equals(incomingContent) && !localContent.equals(incomingContent)) {
                    // Conflict!
                    conflicts.add(new MergeConflict(
                        fbName,
                        MergeConflict.ConflictType.ALGORITHM_CHANGED,
                        "Algorithm/" + algName,
                        localContent,
                        incomingContent,
                        baseContent,
                        "Algorithm body modified in both versions"
                    ));
                } else if (baseContent.equals(localContent) && !baseContent.equals(incomingContent)) {
                    // Only incoming changed, update result
                    updateAlgorithm(result, algName, incomingContent);
                }
            }
        }
    }
    
    private Map<String, Element> getChildElementsMap(Element parent) {
        Map<String, Element> map = new HashMap<>();
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element) {
                Element elem = (Element) child;
                String key = elem.getTagName() + "/" + elem.getAttribute("Name");
                map.put(key, elem);
            }
        }
        return map;
    }
    
    private Map<String, String> getAlgorithmMap(NodeList algorithms) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < algorithms.getLength(); i++) {
            Element alg = (Element) algorithms.item(i);
            String name = alg.getAttribute("Name");
            String content = getTextContent(alg);
            map.put(name, content);
        }
        return map;
    }
    
    private String getTextContent(Element element) {
        StringBuilder sb = new StringBuilder();
        NodeList children = element.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Text) {
                sb.append(child.getNodeValue());
            }
        }
        return sb.toString().trim();
    }
    
    private String elementHash(Element element) {
        return Integer.toHexString(serializeXml(element).hashCode());
    }
    
    private void addAlgorithm(Document doc, String name, String content) {
        NodeList basicFB = doc.getElementsByTagName("BasicFB");
        if (basicFB.getLength() == 0) return;
        
        Element alg = doc.createElement("Algorithm");
        alg.setAttribute("Name", name);
        alg.setTextContent(content);
        basicFB.item(0).appendChild(alg);
    }
    
    private void updateAlgorithm(Document doc, String name, String content) {
        NodeList algorithms = doc.getElementsByTagName("Algorithm");
        for (int i = 0; i < algorithms.getLength(); i++) {
            Element alg = (Element) algorithms.item(i);
            if (name.equals(alg.getAttribute("Name"))) {
                alg.setTextContent(content);
                return;
            }
        }
    }
    
    private boolean hasOverlappingChanges(Document base, Document local, Document incoming) {
        // Simplified check - full implementation would compare element by element
        String baseStr = serializeXml(base);
        String localStr = serializeXml(local);
        String incomingStr = serializeXml(incoming);
        
        // If local and incoming both differ from base, there might be overlap
        return !baseStr.equals(localStr) && !baseStr.equals(incomingStr);
    }
    
    private Document parseXml(String content) throws Exception {
        return docBuilder.parse(new org.xml.sax.InputSource(new StringReader(content)));
    }
    
    private String serializeXml(Node node) {
        try {
            StringWriter writer = new StringWriter();
            transformer.transform(new DOMSource(node), new StreamResult(writer));
            return writer.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
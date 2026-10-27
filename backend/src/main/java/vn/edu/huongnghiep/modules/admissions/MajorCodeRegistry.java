package vn.edu.huongnghiep.modules.admissions;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.text.Normalizer;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import vn.edu.huongnghiep.infrastructure.persistence.ProgramEntity;

@Component
public class MajorCodeRegistry {
    private final ObjectMapper mapper;
    private final JsonNode data;
    private final Map<String,List<JsonNode>> names=new HashMap<>();
    public MajorCodeRegistry(ObjectMapper mapper)throws java.io.IOException {
        this.mapper=mapper;
        try(var input=new ClassPathResource("reference/official-major-codes-2026-v1.json").getInputStream()){data=mapper.readTree(input);}
        for(var row:data.path("majors"))if(row.path("active").asBoolean())names.computeIfAbsent(key(row.path("name").asText()),k->new ArrayList<>()).add(row);
    }
    public String version(){return data.path("version").asText();}
    public String checksum(){return data.path("sha256").asText();}
    private static String key(String value) {
        String s=Normalizer.normalize(value.toLowerCase(Locale.ROOT).replace('đ','d'),Normalizer.Form.NFD).replaceAll("\\p{M}","").replaceAll("[^a-z0-9]+"," ").strip();
        for(var pair:List.of(new String[]{"quan li","quan ly"},new String[]{"ki thuat","ky thuat"},new String[]{"mi thuat","my thuat"},new String[]{"vat li","vat ly"},new String[]{"dia li","dia ly"}))s=s.replace(pair[0],pair[1]);
        return Arrays.stream(s.split("\\s+")).filter(w->!w.equals("va")).collect(java.util.stream.Collectors.joining(" "));
    }
    public ObjectNode resolve(String school,String name,int year) {
        if(year<data.path("applicableFrom").asInt()||year>data.path("applicableThrough").asInt())return null;
        for(var row:data.path("schoolOverrides"))if(row.path("schoolCode").asText().equalsIgnoreCase(school)&&key(row.path("programName").asText()).equals(key(name)))return reference(row,"SCHOOL_DOCUMENT",name,year);
        String clean=name.replaceFirst("^\\s*\\(\\d+\\)\\s*","").replaceAll("\\*+$","").strip();
        Map<String,String> variants=new LinkedHashMap<>();variants.put(clean,"EXACT_NAME");variants.putIfAbsent(clean.replaceAll("\\([^)]*\\)","").strip(),"BASE_MAJOR");
        for(String variant:new ArrayList<>(variants.keySet()))variants.putIfAbsent(variant.split("(?iu),\\s*chuyên ngành|\\s+-\\s+chuyên ngành",2)[0].strip(),"BASE_MAJOR");
        var parent=java.util.regex.Pattern.compile("(?iu)\\((?:thuộc )?ngành\\s+([^)]*)\\)").matcher(clean);
        while(parent.find())variants.put(parent.group(1).strip(),"EXPLICIT_PARENT");
        for(var entry:new ArrayList<>(variants.entrySet())) {
            if(entry.getKey().startsWith("GD "))variants.put(entry.getKey().replaceFirst("^GD\\s+","Giáo dục "),entry.getValue());
            if(entry.getKey().startsWith("SP "))variants.put(entry.getKey().replaceFirst("^SP\\s+","Sư phạm "),entry.getValue());
        }
        Map<String,JsonNode> matches=new LinkedHashMap<>();Map<String,String> methods=new HashMap<>();
        for(var entry:variants.entrySet())for(var row:names.getOrDefault(key(entry.getKey()),List.of())){String code=row.path("code").asText();matches.put(code,row);methods.putIfAbsent(code,entry.getValue());}
        if(matches.size()!=1)return null; // No fuzzy guessing or first-match selection for ambiguous names.
        var row=matches.values().iterator().next();return reference(row,methods.get(row.path("code").asText()),name,year);
    }
    private ObjectNode reference(JsonNode row,String match,String program,int year) {
        var result=mapper.createObjectNode();result.put("code",row.path("code").asText());result.put("name",row.path("name").asText());
        result.put("sourceUrl",row.path("sourceUrl").asText(data.path("sourceUrl").asText()));result.put("sourceName",row.path("sourceName").asText(data.path("sourceName").asText()));
        result.put("sourceYear",row.path("sourceYear").asInt(data.path("sourceYear").asInt()));result.put("sourcePage",row.path("page").asInt());result.put("retrievedAt",data.path("retrievedAt").asText());
        result.put("matchType",match);result.put("programName",program);result.put("admissionYear",year);result.put("registryVersion",version());return result;
    }
    public boolean enrich(ProgramEntity p) {
        if(p.majorCode==null||!p.majorCode.matches("FILE-\\d+"))return false;
        var reference=resolve(p.shortName,p.major,p.admissionYear);if(reference==null)return false;
        var details=p.admissionDetails instanceof ObjectNode object?object.deepCopy():mapper.createObjectNode();
        if(!details.hasNonNull("originalImportCode"))details.put("originalImportCode",p.majorCode);
        details.set("majorCodeReference",reference);p.majorCode=reference.path("code").asText();p.admissionDetails=details;return true;
    }
}
